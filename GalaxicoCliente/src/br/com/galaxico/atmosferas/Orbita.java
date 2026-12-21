package br.com.galaxico.atmosferas;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class Orbita implements ClientModInitializer {
    private static final Identifier ESPACO=Identifier.fromNamespaceAndPath("minecraft","galaxico_espaco");
    private static final Trajetoria voo=new Trajetoria();
    private static volatile Carta atual;
    private static boolean inscrito;
    record Corpo(Planeta mundo,int x,int y,int z,int raio){}
    record Carta(Corpo[] corpos){
        int escalaHorizontal(){return corpos[0].raio()*400/2000;}
    }
    public record Vista(Planeta mundo,float x,float y,float z,float raio,float distancia,float profundidade,Vista seguinte){}
    private static final Vista VAZIA=new Vista(null,0,0,0,0,Float.MAX_VALUE,1,null);
    public static boolean espaco(Identifier id){return ESPACO.equals(id);}
    static int espessuraAtmosfera(){
        var carta=atual;
        return carta!=null&&carta.corpos()[0].raio()==4000?carta.corpos()[0].raio()/20:0;
    }
    public static double velocidadeCruzeiro(){return voo.velocidade();}
    public static Vista extrair(Identifier id,Vec3 pos,float t){
        if(!espaco(id))return null;
        var carta=atual;
        if(carta==null)return VAZIA;
        var delta=voo.interpolar(t);
        pos=pos.add(delta.x(),delta.y(),delta.z());
        int alcance=net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance();
        Vista[] visiveis=new Vista[carta.corpos.length];
        int n=0;
        for(Corpo c:carta.corpos){
            double x=c.x+.5-pos.x,y=c.y+.5-pos.y,z=c.z+.5-pos.z;
            double d=Math.sqrt(x*x+y*y+z*z),dist=d-c.raio;
            if(d<.001)continue;
            double escala=90/d;
            float profundidade=(float)(Math.min(d,Math.max(90,alcance*38))/90);
            // Mesma escala para o centro e o raio. Preserva asin(R/d) em todo o voo.
            double raio=c.raio*escala;
            int i=n++;
            while(i>0&&visiveis[i-1].distancia>dist){visiveis[i]=visiveis[i-1];i--;}
            visiveis[i]=new Vista(c.mundo,(float)(x*escala),(float)(y*escala),(float)(z*escala),
                (float)Math.min(89.7,raio),(float)dist,profundidade,null);
        }
        Vista vista=null;
        for(int i=n-1;i>=0;i--){
            var v=visiveis[i];
            vista=new Vista(v.mundo,v.x,v.y,v.z,v.raio,v.distancia,v.profundidade,vista);
        }
        return vista==null?VAZIA:vista;
    }
    public static void receber(byte[] msg){
        if(msg.length<2||msg.length>258)return;
        var b=ByteBuffer.wrap(msg);
        int modo=b.get()&255,total=b.get()&255;
        if(modo!=1||total!=8)return;
        var corpos=new Corpo[total];
        var vistos=java.util.EnumSet.noneOf(Planeta.class);
        int raioCarta=0;
        for(int i=0;i<total;i++){
            if(!b.hasRemaining())return;
            int n=b.get()&255;
            if(n<1||n>15||b.remaining()<16+n)return;
            String nome=new String(msg,b.position(),n,StandardCharsets.US_ASCII);
            b.position(b.position()+n);
            int x=b.getInt(),y=b.getInt(),z=b.getInt(),raio=b.getInt();
            if((raio!=2000&&raio!=4000)||(raioCarta!=0&&raio!=raioCarta))return;
            raioCarta=raio;
            for(Planeta p:Planeta.values())if(p.nome.equals(nome)&&vistos.add(p)){
                corpos[i]=new Corpo(p,x,y,z,raio);
                break;
            }
            if(corpos[i]==null)return;
        }
        if(!b.hasRemaining())atual=new Carta(corpos);
    }
    record Ola(boolean novaCarta) implements CustomPacketPayload {
        static final Type<Ola> ANTERIOR=new Type<>(Identifier.fromNamespaceAndPath("galaxico","orbita_ola1"));
        static final Type<Ola> ATUAL=new Type<>(Identifier.fromNamespaceAndPath("galaxico","orbita_ola2"));
        static StreamCodec<FriendlyByteBuf,Ola> codec(boolean novaCarta){
            return new StreamCodec<>(){
                public Ola decode(FriendlyByteBuf b){b.readByte();return new Ola(novaCarta);}
                public void encode(FriendlyByteBuf b,Ola p){b.writeByte(novaCarta?5:4);}
            };
        }
        public Type<Ola> type(){return novaCarta?ATUAL:ANTERIOR;}
    }
    record Pacote(byte[] bytes) implements CustomPacketPayload {
        static final Type<Pacote> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxico","orbita_v2"));
        static final StreamCodec<FriendlyByteBuf,Pacote> CODEC=new StreamCodec<>(){
            public Pacote decode(FriendlyByteBuf b){
                int n=b.readableBytes();
                if(n>258){b.skipBytes(n);return new Pacote(new byte[0]);}
                byte[] v=new byte[n];b.readBytes(v);return new Pacote(v);
            }
            public void encode(FriendlyByteBuf b,Pacote p){b.writeBytes(p.bytes);}
        };
        public Type<Pacote> type(){return TYPE;}
    }
    record Cruzeiro(byte[] bytes) implements CustomPacketPayload {
        static final Type<Cruzeiro> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxico","cruzeiro"));
        static final StreamCodec<FriendlyByteBuf,Cruzeiro> CODEC=new StreamCodec<>(){
            public Cruzeiro decode(FriendlyByteBuf b){
                int n=b.readableBytes();
                if(n!=40){b.skipBytes(n);return new Cruzeiro(new byte[0]);}
                byte[] v=new byte[n];b.readBytes(v);return new Cruzeiro(v);
            }
            public void encode(FriendlyByteBuf b,Cruzeiro p){b.writeBytes(p.bytes);}
        };
        public Type<Cruzeiro> type(){return TYPE;}
    }
    @Override public void onInitializeClient(){
        Globo.inicializar();
        Navegacao.iniciar();
        br.com.galaxico.cliente.jetpack.RastrosOrbitais.iniciar();
        PayloadTypeRegistry.serverboundPlay().register(Ola.ATUAL,Ola.codec(true));
        PayloadTypeRegistry.serverboundPlay().register(Ola.ANTERIOR,Ola.codec(false));
        PayloadTypeRegistry.clientboundPlay().register(Pacote.TYPE,Pacote.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Pacote.TYPE,(p,ctx)->receber(p.bytes));
        PayloadTypeRegistry.clientboundPlay().register(Cruzeiro.TYPE,Cruzeiro.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Cruzeiro.TYPE,(p,ctx)->{
            var carta=atual;
            voo.receber(p.bytes,carta==null?400:carta.escalaHorizontal());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{atual=null;inscrito=false;voo.limpar();});
        ClientTickEvents.START_CLIENT_TICK.register(mc->voo.avancar());
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(inscrito||mc.player==null)return;
            boolean novaCarta=ClientPlayNetworking.canSend(Ola.ATUAL);
            if(!novaCarta&&!ClientPlayNetworking.canSend(Ola.ANTERIOR))return;
            ClientPlayNetworking.send(new Ola(novaCarta));
            inscrito=true;
        });
    }
}
