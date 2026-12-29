package br.com.galaxico.cliente.jetpack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import java.io.*;
import java.util.*;

public final class VagaLumeCliente {
    static final Identifier WHITE=id("textures/jetpacks/branco.png");
    static Identifier id(String s){return Identifier.fromNamespaceAndPath("galaxico",s);}
    static final int N=60;
    static final Vector3f[] ORIGIN=new Vector3f[N];
    static final Model[] models=new Model[8];
    static final Map<UUID,Hull> fleet=new LinkedHashMap<>();
    static final int BYTES=16+10*17+90+9;
    static Object world;
    static boolean sent,ready;
    static long last,start;
    static record Hello() implements CustomPacketPayload {
        static final Type<Hello> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxiconaves","vaga_ola1"));
        static final StreamCodec<FriendlyByteBuf,Hello> CODEC=new StreamCodec<>(){
            public Hello decode(FriendlyByteBuf b){b.readByte();return new Hello();}
            public void encode(FriendlyByteBuf b,Hello h){b.writeByte(5);}
        };
        public Type<Hello> type(){return TYPE;}
    }
    static record Packet(byte[] data) implements CustomPacketPayload {
        static final Type<Packet> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxiconaves","vaga_v1"));
        static final StreamCodec<FriendlyByteBuf,Packet> CODEC=new StreamCodec<>(){
            public Packet decode(FriendlyByteBuf b){if(b.readableBytes()>8+BYTES*128)throw new IllegalArgumentException();byte[] data=new byte[b.readableBytes()];b.readBytes(data);return new Packet(data);}
            public void encode(FriendlyByteBuf b,Packet p){b.writeBytes(p.data);}
        };
        public Type<Packet> type(){return TYPE;}
    }
    static DataInputStream input(String file){
        return new DataInputStream(new BufferedInputStream(Objects.requireNonNull(VagaLumeCliente.class.getResourceAsStream("/assets/galaxico/"+file)),65536));
    }
    static void load(){
        if(ready)return;
        try(var d=input("vagalume-rig.bin")){
            for(int j=0;j<N;j++)ORIGIN[j]=new Vector3f(d.readFloat(),d.readFloat(),d.readFloat());
            for(int i=0;i<8;i++)models[i]=new Model(i);
            ready=true;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    public static void register(){
        PayloadTypeRegistry.serverboundPlay().register(Hello.TYPE,Hello.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Packet.TYPE,Packet.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Packet.TYPE,(p,ctx)->receive(p.data));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->c.execute(()->{
            sent=false;last=0;epoch=0;cursor=0;
            fleet.clear();world=null;
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(world!=mc.level){fleet.clear();world=mc.level;last=0;}
            if(!sent&&mc.player!=null&&ClientPlayNetworking.canSend(Hello.TYPE)){
                load();sent=true;start=System.nanoTime();ClientPlayNetworking.send(new Hello());
            }
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(VagaLumeCliente::render);
    }

    static final float RAD=(float)Math.PI/180;
    static long epoch;
    static double cursor;
    record Pose(long tick,double x,double y,double z,Quaternionf q,int phase,float time,float speed,float tilt,boolean turbo,int pilot,float velocity,float turn,float climb,float lift,float gas,float brake,float reverse,float suspension){
        Pose mix(Pose b,float a){
            return new Pose(tick,x+(b.x-x)*a,y+(b.y-y)*a,z+(b.z-z)*a,new Quaternionf(q).slerp(b.q,a).normalize(),
                b.phase,phase==b.phase?lerp(time,b.time,a):b.time,lerp(speed,b.speed,a),lerp(tilt,b.tilt,a),b.turbo,b.pilot,
                lerp(velocity,b.velocity,a),lerp(turn,b.turn,a),lerp(climb,b.climb,a),lerp(lift,b.lift,a),lerp(gas,b.gas,a),lerp(brake,b.brake,a),lerp(reverse,b.reverse,a),lerp(suspension,b.suspension,a));
        }
    }
    static float lerp(float a,float b,float t){return a+(b-a)*t;}
    static float sat(float x){return Math.clamp(x,-1,1);}
    static void receive(byte[] data){
        if(!sent||data.length<8||(data.length-8)%BYTES!=0)return;
        try(var d=new DataInputStream(new ByteArrayInputStream(data))){
            long now=System.nanoTime(),tick=d.readLong();
            long origin=now-tick*50000000L;
            if(last==0||now-last>400000000L||Math.abs(origin-epoch)>180000000L){epoch=origin;cursor=tick-2;}
            // Absorve atrasos de entrega sem reiniciar o movimento a cada pacote.
            else epoch+=Math.clamp((origin-epoch)/52,-165000L,165000L);
            while(d.available()>0){
                UUID key=new UUID(d.readLong(),d.readLong());
                Hull ship=fleet.computeIfAbsent(key,k->new Hull());
                for(int i=0;i<10;i++){
                    int v=d.readUnsignedByte();if(v>=8){fleet.clear();return;}
                    ship.parts[i]=v;
                    for(int k=0;k<4;k++)ship.paint[i][k]=d.readInt();
                }
                ship.id=ship.parts[0];
                Pose pose=new Pose(tick,d.readDouble(),d.readDouble(),d.readDouble(),new Quaternionf(d.readFloat(),d.readFloat(),d.readFloat(),d.readFloat()).normalize(),
                    d.readUnsignedByte(),d.readFloat(),d.readFloat(),d.readFloat(),d.readBoolean(),d.readInt(),
                    d.readFloat(),d.readFloat(),d.readFloat(),d.readFloat(),d.readFloat(),d.readFloat(),d.readFloat(),d.readFloat());
                ship.flags=d.readUnsignedByte();ship.pass1=d.readInt();ship.pass2=d.readInt();ship.accept(pose);
            }
            fleet.values().removeIf(h->h.latest==null||h.latest.tick!=tick);
            if(last==0)System.out.println("Vaga-Lume • modelos visíveis="+fleet.size());
            last=now;
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static boolean live(){return sent&&last!=0&&System.nanoTime()-last<5000000000L;}
    static Hull find(int id){
        if(live()&&id>=0)for(Hull h:fleet.values())if(h.latest!=null&&(h.latest.pilot==id||h.pass1==id||h.pass2==id))return h;
        return null;
    }
    public static boolean pilotando(int id){return find(id)!=null;}
    public static boolean local(){var p=Minecraft.getInstance().player;return p!=null&&p.isPassenger()&&pilotando(p.getId());}
    static void render(LevelRenderContext ctx){
        LuzesNaves.Malha.novoQuadro();
        if(!live())return;
        long now=System.nanoTime();
        cursor=Math.max(cursor,(now-epoch)/50000000.0-2.15);
        var mc=Minecraft.getInstance();
        Hull localHull=local()?find(mc.player.getId()):null;
        for(Hull h:fleet.values())if(h.latest!=null){
            // Mesmo instante da câmera para quem pilota, histórico mais longo à distância.
            boolean own=h==localHull;
            var quadro=own?Cabine.quadro(h):null;
            double time=quadro!=null?quadro.tempo():own?Cabine.tempo(h.latest.tick,last,now):cursor;
            h.sample(time,now);
            h.draw(ctx,now,own,time);
            if(own && h.latest.phase==2){
                var a=h.hist[(int)(h.latest.tick-1)&7];
                if(a!=null && a.tick+1==h.latest.tick)
                    PoeiraOrbital.desenhar(ctx,h.latest.x-a.x,h.latest.y-a.y,h.latest.z-a.z);
            }
        }
    }
    static final class Model {
        final int id;final Identifier texture,gray;
        // Índices em ordem de desenho. A malha é imutável depois da montagem.
        final int[][] ativos=new int[3][];
        final float[][][] skin=new float[3][N+4][];
        final LuzesNaves.Malha malha;
        final JatoModelo.Fogo flame=new JatoModelo.Fogo();
        Model(int i)throws IOException{
            id=i;gray=id("textures/vagalumes/paint"+i+".png");texture=id("textures/vagalumes/"+i+".png");
            try(var data=Qualidade.malha("vagalume",id)){
                for(float[][] side:skin)for(int b=0;b<N+4;b++){
                    int size=data.readInt();float[] buf=side[b]=new float[size];
                    for(int k=0;k<size;k++)buf[k]=data.readFloat();
                }
            }
            Instrumentos.encaixarVaga(skin);
            for(int side=0;side<skin.length;side++){
                int[] indices=new int[skin[side].length];
                int usados=0;
                for(int b=0;b<indices.length;b++)if(skin[side][b].length!=0)indices[usados++]=b;
                ativos[side]=java.util.Arrays.copyOf(indices,usados);
            }
            malha=new LuzesNaves.Malha(id,skin,Hull::slot,true);
            if(id!=3&&id!=7)return;
            int[] palette=id==3?new int[]{0xffffcf,0xffb522,0xff4b0b,0xae1203}:new int[]{0xf3ffff,0x60d9ff,0x106cff,0x2021ca};
            flame.cores=new int[4][3];
            for(int j=0;j<4;j++){int c=palette[j];flame.cores[j]=new int[]{c>>16,c>>8&255,c&255};}
            flame.raio=id==3?1.06f:.92f;
            flame.capa=id==3?.93f:.62f;flame.halo=.54f;
            flame.comp=id==3?33:39;flame.vel=id==3?1.32f:1.54f;
            flame.rasga=id==3?.88f:.21f;flame.losangos=id==7?4:0;
            flame.aneis=0;flame.helice=0;
        }
    }
    static final class Hull {
        static final int[] SLOT={0,2,0,1,3,4,5,6,8,7,9,2,1,1,0,0,0,7,0,0,0,9,9,9,5,5,5,3,3,3,3,3,3,0,0,0,9,9,9,5,5,5,4,4,4,4,4,4,6,6,6,6,6,6,6,6,6,6,6,6,3,3,4,4};
        static int slot(int b){return SLOT[b];}
        int id;
        final int[] parts=new int[10];
        // Camadas: 0 e 1 chapas e detalhes, 2 emissiva, 3 terciária.
        final int[][] paint=new int[10][4];
        final LuzesNaves luzes=new LuzesNaves();
        Instrumentos.Leitura instrumentos;
        Pose latest,cur;final Pose[] hist=new Pose[8];long clock,frame;
        float prevSpeed,prevLift,boost,surge,load,lean,stick,pitch,throttle,flap;
        float gear;
        final ImpulsoVisual impulso=new ImpulsoVisual();boolean planted;
        void accept(Pose p){
            if(latest==null||System.nanoTime()-last>400000000L||p.tick-latest.tick>7||p.tick<=latest.tick||Math.abs(p.x-latest.x)+Math.abs(p.y-latest.y)+Math.abs(p.z-latest.z)>12){
                Arrays.fill(hist,null);cur=p;prevSpeed=p.velocity;prevLift=p.lift;
                gear=p.phase==2?1:0;planted=p.phase==0;clock=0;
            }
            hist[(int)p.tick&7]=latest=p;
        }
        Pose pose(double at){
            double t=Math.min(at,latest.tick);
            long index=(long)Math.floor(t);
            var a=hist[(int)index&7];var b=hist[(int)(index+1)&7];
            return a!=null&&a.tick==index&&b!=null&&b.tick==index+1?a.mix(b,(float)(t-index)):latest;
        }
        void sample(double at,long now){
            cur=pose(at);
            float dt=clock==0?.05f:Math.clamp((now-clock)*1e-9f,.0001f,.1f);clock=now;
            float response=1-(float)Math.exp(-dt*10);
            float acc=sat((cur.velocity-prevSpeed)/(dt*10));prevSpeed=cur.velocity;
            float vert=sat((cur.lift-prevLift)/(dt*28));prevLift=cur.lift;
            boost+=((cur.turbo?1:0)-boost)*response;
            surge+=(-acc-surge)*response;load+=(vert-load)*response;
            lean+=(sat(cur.turn/60)*Math.clamp(Math.abs(cur.velocity)/17,.2f,1)-lean)*response;
            stick+=(sat(cur.turn/64)-stick)*response;
            pitch+=(sat(cur.climb/53+cur.lift*.055f)-pitch)*response;
            throttle+=(sat(cur.gas*.78f+boost*.22f-cur.brake*.84f-.16f*cur.reverse)-throttle)*response;
            float braking=Math.max(cur.brake,cur.reverse*.48f);
            flap+=(Math.max(braking*(cur.velocity>1?1:.38f),surge*.68f)-flap)*response;
            impulso.amostra(dt,cur.phase,cur.time,cur.speed>=0,cur.velocity,cur.lift,cur.gas,boost,cur.brake,cur.reverse);
        }
        int flags,pass1=-1,pass2=-1;
        float ramp,lid1,lid2;
        static void suspension(Matrix4f root,Matrix4f[] bones,float travel,float gear){
            for(int b=48;b<60;b+=3){
                var top=ORIGIN[b];
                float sign=Math.signum(top.x),run=sign*(4.54f+.46f*gear),drop=6.62f-5.81f*gear+travel;
                bones[b]=new Matrix4f(root).translate(top).rotateZ((float)Math.atan2(run,drop)).translate(-top.x,-top.y,-top.z);
                bones[b+1]=new Matrix4f(bones[b]).translate(0,(float)(Math.hypot(4.54,6.62)-Math.hypot(run,drop)),0);
                bones[b+2]=new Matrix4f(root).translate(sign*.46f*gear,5.81f*gear-travel,0);
            }
        }
        static Matrix4f joint(Matrix4f root,int b,float x,float y,float z){
            var o=ORIGIN[b];return new Matrix4f(root).translate(o).rotateXYZ(x,y,z).translate(-o.x,-o.y,-o.z);
        }
        float move(float t,int bit,float delta){return Math.clamp(t+((flags&bit)!=0?delta:-delta),0,1);}
        float smooth(float v){return v*v*(3-2*v);}
        void draw(LevelRenderContext ctx,long now,boolean own,double sampledTick){
            var cam=ctx.levelState().cameraRenderState.pos;
            float x=(float)(cur.x-cam.x),y=(float)(cur.y-cam.y),z=(float)(cur.z-cam.z);
            if(own){
                // Inverso de Rig.riderSeat no mesmo instante da câmera.
                var mc=Minecraft.getInstance();
                var quadro=Cabine.quadro(this);
                var p=quadro!=null?quadro.pes():mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                final float scale=2.55f,center=Cabine.CENTRO,hip=(1.501f-.75f)*.9375f;
                float side=mc.player.getId()==pass1?-1:mc.player.getId()==pass2?1:0;
                var seat=cur.q.transform(new Vector3f(.24375f*scale*side,(.8375f-1.0625f)*scale+center-hip,(side==0?-1.5f:-.9375f)*scale));
                x=(float)(p.x-cam.x)-seat.x;
                y=(float)(p.y-cam.y)-seat.y-scale*17/16+center;
                z=(float)(p.z-cam.z)-seat.z;
            }
            float dist=x*x+y*y+z*z;if(dist>208*208)return;
            if(dist>12*12){
                var axis=Minecraft.getInstance().gameRenderer.mainCamera().forwardVector();
                if(axis.x()*x+axis.y()*y+axis.z()*z < .36f*(float)Math.sqrt(dist)-10f)return;
            }
            float dt=frame==0?.05f:Math.clamp((now-frame)*1e-9f,0,.1f);frame=now;
            float time=(now-start)*1e-9f;
            float power=impulso.cauda;
            float goal=cur.phase==2||cur.phase==1&&cur.time>1.35f?1:0;
            gear+=Math.clamp(goal-gear,-dt*.95f,dt*.95f);
            boolean onFloor=latest.phase==0;
            if(onFloor)gear=0;else planted=false;
            var q=onFloor?latest.q:cur.q;
            var root=new Matrix4f().translation(x,y+2.55f*17/16,z).rotate(q).scale(2.55f/16).translate(0,-17,0);
            Matrix4f[] bones=new Matrix4f[N+4];Arrays.fill(bones,root);
            double floor=latest.y-latest.suspension-.015;
            double delta=onFloor?cam.y+y-floor-.002:cur.phase==1?.013*Math.clamp(1-4*cur.time,0,1):0;
            if(onFloor&&!planted){
                if(delta<=.015)planted=true;else delta=.013;
            }
            suspension(root,bones,(float)(Math.clamp(delta,-.26,.19)*16/2.55),smooth(gear));
            ramp=move(ramp,1,dt*.93f);lid1=move(lid1,2,dt*1.6f);lid2=move(lid2,4,dt*1.6f);
            bones[11]=joint(root,11,132*RAD*smooth(ramp),0,0);
            bones[17]=joint(root,17,0,time*.82f,0);
            bones[22]=joint(root,22,0,0,-76*RAD*smooth(lid1));
            bones[37]=joint(root,37,0,0,76*RAD*smooth(lid2));
            float tilt=cur.tilt*RAD;
            for(int b:new int[]{27,42}){
                int s=b==27?-1:1;
                var v=bones[b]=joint(root,b,tilt,0,0);
                bones[b+3]=bones[b+4]=v;
                float opening=Math.clamp(flap+.22f*Math.max(0,s*stick),0,1);
                bones[b+5]=joint(v,b+5,-.48f*opening,0,0);
                bones[b+2]=joint(v,b+2,-.18f*power-.12f*boost,0,0);
                int motorId=parts[slot(b)];
                float giro=impulso.giro(motorId);
                bones[b+1]=joint(v,b+1,0,0,giro*s);
                if(motorId==7){
                    int offset=b==27?60:62;
                    for(int k=0;k<2;k++){
                        int sign=k*2-1;
                        float cx=ORIGIN[b].x+4.521f*sign,cy=ORIGIN[b].y;
                        bones[offset+k]=new Matrix4f(v).translate(cx,cy,0).rotateZ(sign*giro).translate(-cx,-cy,0);
                    }
                }
                bones[b-2]=joint(root,b-2,tilt,0,0);
                bones[b-1]=joint(bones[b-2],b-1,.21f*pitch+.32f*stick*s-.32f*opening,0,0);
            }
            if(latest.pilot>=0)new PilotoVaga(this,root,bones,false,latest.pilot).submit(ctx,root,this,latest.pilot);
            for(int i=0;i<2;i++){
                int id=i==0?pass1:pass2;
                if(id<0)continue;
                var seatRoot=new Matrix4f(root).translate(i==0?-3.9f:3.9f,0,9);
                new PilotoVaga(this,seatRoot,bones,true,id).submit(ctx,seatRoot,this,id);
            }
            var queue=ctx.submitNodeCollector();var stack=ctx.poseStack();
            int sources=0,dyed=0;
            for(int i=0;i<10;i++){
                int bit=1<<parts[i];sources|=bit;
                for(int rgb:paint[i])if(rgb!=-1)dyed|=bit;
            }
            // Só o casco estacionado. Preserva piloto, propulsores e emissores fora do campo.
            var frustum=ctx.levelState().cameraRenderState.cullFrustum;
            boolean oculto=!own&&latest.pilot<0&&latest.phase==0&&dist>16*16&&frustum!=null
                && !frustum.isVisible(new net.minecraft.world.phys.AABB(cur.x-16,cur.y-16,cur.z-16,cur.x+16,cur.y+16,cur.z+16));
            if(!oculto&&!own&&latest.pilot<0&&latest.phase==0)
                oculto=Parede.cobre(cam,cur.x,cur.y,cur.z);
            luzes.iniciar(bones,cam,paint,dist,now);
            for(Model model:models){
                int bit=1<<model.id;
                if((sources&bit)==0)continue;
                luzes.incluir(model.malha,parts);
                if(oculto)continue;
                var ambiente=model.malha.amostrar(bones,cam,parts,dist>64*64);
                submit(ctx,bones,model,false,ambiente);
                if((dyed&bit)!=0)submit(ctx,bones,model,true,ambiente);
            }
            if(own){
                // Um tick da simulação dura 50 ms. A velocidade vertical já vem sem
                // a oscilação decorativa e a suspensão não entra na leitura.
                var a=hist[(int)(latest.tick-1)&7];
                double v=a!=null&&a.tick==latest.tick-1
                        ?Math.hypot(latest.x-a.x,latest.z-a.z)*20
                        :Math.abs(latest.velocity)*Math.hypot(q.transform(new Vector3f(0,0,-1)).x,q.transform(new Vector3f(0,0,-1)).z);
                instrumentos=Instrumentos.ler(q,latest.phase,v,latest.lift,latest.velocity,instrumentos==null?0:instrumentos.rumo());
                int user=Minecraft.getInstance().player.getId();
                Instrumentos.desenhar(ctx,root,instrumentos,true,id,user==pass1?-1:user==pass2?1:0);
            }
            final float drive=impulso.cauda,reverse=impulso.frente;
            if(Math.max(drive,reverse)<.003f)return;
            final float steer=stick,deflect=pitch,turbo=boost;
            final int lod=dist<38*38?1:dist<72*72?2:3;
            for(int b:new int[]{27,42}){
                final int id=parts[slot(b)],lado=b==27?-1:1;
                if(id==3||id==7){
                    queue.order(3).submitCustomGeometry(stack,RenderTypes.eyes(WHITE),(pose,out)->{
                        var m=pose.pose().mul(bones[b],new Matrix4f());
                        if(reverse>.003f){
                            var pivot=ORIGIN[b];
                            if(id==7){
                                // Em cada entrada da Aster há um rotor e um emissor concêntrico.
                                for(int k=-1;k<=1;k+=2)
                                    fogo(out,m,id,pivot.x+4.521f*k,pivot.y,RastroPlanetario.boca(id),
                                         .028f*k,0,-1,reverse,4.18f,.355f,time,lod,b*10+k);
                            }else{
                                // Quatro saídas térmicas curtas distribuídas pela câmara de Ígnea.
                                for(int k=0;k<4;k++){
                                    double a=(k+.5)*Math.PI/2;
                                    float ux=(float)Math.cos(a),uy=(float)Math.sin(a);
                                    fogo(out,m,id,pivot.x+3.12f*ux,pivot.y+3.12f*uy,-.62f,.19f*ux,.19f*uy,-1,
                                        reverse,2.43f,.30f,time,lod,b*10+k);
                                }
                            }
                        }else if(drive>.003f){
                            var at=ORIGIN[b+3];
                            fogo(out,m,id,at.x,at.y,at.z,-steer*.075f,-deflect*.06f,1,drive,id==3?8.4f:7,
                                (1+lado*steer*.12f)*(1+.15f*turbo),time,lod,b*10);
                        }
                    });
                }
                if(reverse>.003f&&id!=7){
                    queue.order(4).submitCustomGeometry(stack,RenderTypes.entityTranslucent(WHITE),(pose,out)->{
                        var o=ORIGIN[b];
                        var base=pose.pose().mul(bones[b],new Matrix4f()).translate(o.x,o.y,RastroPlanetario.boca(id));
                        new RastroPlanetario(out,base,id,lado,time,reverse,0,0,0,lod).reverso(id,lado);
                    });
                }else if(drive>.003f){
                    queue.order(4).submitCustomGeometry(stack,RenderTypes.entityTranslucent(WHITE),(pose,out)->{
                        var base=pose.pose().mul(bones[b],new Matrix4f()).translate(ORIGIN[b+3]);
                        new RastroPlanetario(out,base,id,lado,time,drive,turbo,steer,deflect,lod).desenhar(id);
                    });
                }
            }
        }
        static void fogo(VertexConsumer out,Matrix4f m,int id,float x,float y,float z,float dx,float dy,int dz,
                         float strength,float diam,float comp,float time,int lod,int seed){
            if(strength<=.003f)return;
            // Desfazer apenas o comprimento mínimo embutido no efeito dos jetpacks.
            // A curva da nave governa a extensão, inclusive nos primeiros quadros.
            float luz=.09f+.91f*strength;
            float jetpack=.13f+.87f*(float)Math.pow(luz,.85);
            float largura=diam*ImpulsoVisual.largura(strength);
            var jets=new FogoJato(out,models[id].flame,luz,0,time,lod,false);
            var centre=m.transformPosition(new Vector3f(x,y,z));
            var right=m.transformDirection(new Vector3f(dz,0,0));
            var aft=m.transformDirection(new Vector3f(dx,dy,dz));
            var up=m.transformDirection(new Vector3f(0,1,0));
            jets.desenhar(new FogoJato.Bico(centre,right,aft,up,new Vector3f(),largura,largura,id==3?10:12,comp*strength/jetpack,seed));
        }
        void submit(LevelRenderContext ctx,Matrix4f[] bones,Model model,boolean painted,LuzesNaves.Quadro ambiente){
            var queue=ctx.submitNodeCollector();var stack=ctx.poseStack();
            var texture=painted?model.gray:model.texture;
            var opaco=RenderTypes.entityCutout(texture);
            if(latest.phase==0&&latest.pilot<0){
                queue.submitCustomGeometry(stack,opaco,new FrotaGpu(this,model,painted,model.ativos[0],parts,paint,bones,ambiente,true,
                    (pose,out,ini,fim)->geometry(pose,out,bones,0,model,painted,ambiente,ini,fim)));
            }else queue.submitCustomGeometry(stack,opaco,(pose,out)->geometry(pose.pose(),out,bones,0,model,painted,ambiente));
            queue.order(1).submitCustomGeometry(stack,RenderTypes.eyes(texture),(pose,out)->geometry(pose.pose(),out,bones,1,model,painted,ambiente));
            queue.order(2).submitCustomGeometry(stack,RenderTypes.entityTranslucent(texture),(pose,out)->geometry(pose.pose(),out,bones,2,model,painted,ambiente));
        }
        void geometry(Matrix4f pose,VertexConsumer out,Matrix4f[] bones,int side,Model model,boolean painted,LuzesNaves.Quadro ambiente){
            geometry(pose,out,bones,side,model,painted,ambiente,0,model.ativos[side].length);
        }
        void geometry(Matrix4f pose,VertexConsumer out,Matrix4f[] bones,int side,Model model,boolean painted,LuzesNaves.Quadro ambiente,int ini,int fim){
            var m=new Matrix4f();
            for(int kOsso=ini;kOsso<fim;kOsso++){
                int b=model.ativos[side][kOsso];
                int slot=slot(b);if(parts[slot]!=model.id)continue;
                var data=model.skin[side][b];
                var bone=bones[b];
                pose.mul(bone,m);
                float ex=0,ey=0,ez=0;
                if(side==0){
                    float inv=1/(bone.m00()*bone.m00()+bone.m01()*bone.m01()+bone.m02()*bone.m02());
                    ex=-inv*(bone.m00()*bone.m30()+bone.m01()*bone.m31()+bone.m02()*bone.m32());
                    ey=-inv*(bone.m10()*bone.m30()+bone.m11()*bone.m31()+bone.m12()*bone.m32());
                    ez=-inv*(bone.m20()*bone.m30()+bone.m21()*bone.m31()+bone.m22()*bone.m32());
                }
                for(int j=0;j<data.length;j+=24){
                    if(side==0 && data[j]*(ex-data[j+4])+data[j+1]*(ey-data[j+5])+data[j+2]*(ez-data[j+6])<-.01f)continue;
                    int ch=(int)data[j+3];
                    int rgb=ch<0?-1:paint[slot][ch];
                    if(painted!=(rgb!=-1))continue;
                    float nx=data[j],ny=data[j+1],nz=data[j+2];
                    float ax=m.m00()*nx+m.m10()*ny+m.m20()*nz,ay=m.m01()*nx+m.m11()*ny+m.m21()*nz,az=m.m02()*nx+m.m12()*ny+m.m22()*nz;
                    float len=1f/(float)Math.sqrt(ax*ax+ay*ay+az*az+1e-12f);
                    ax*=len;ay*=len;az*=len;
                    int color=(side==2?0xbd000000:0xff000000)|(rgb&0xffffff);
                    int luz=ambiente.face(side,b,j/24);
                    for(int v=j+4;v<j+24;v+=5){
                        float px=data[v],py=data[v+1],pz=data[v+2];
                        out.addVertex(m.m00()*px+m.m10()*py+m.m20()*pz+m.m30(),m.m01()*px+m.m11()*py+m.m21()*pz+m.m31(),m.m02()*px+m.m12()*py+m.m22()*pz+m.m32(),color,data[v+3],data[v+4],OverlayTexture.NO_OVERLAY,luz,ax,ay,az);
                    }
                }
            }
        }
    }
}