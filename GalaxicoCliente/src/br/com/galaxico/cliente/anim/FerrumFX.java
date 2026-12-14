package br.com.galaxico.cliente.anim;
import com.mojang.blaze3d.vertex.VertexConsumer;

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

import java.util.*;

import net.minecraft.world.phys.Vec3;
import java.nio.ByteBuffer;
public final class FerrumFX {
 static final Identifier WHITE=Identifier.fromNamespaceAndPath("galaxico","textures/jetpacks/branco.png");
    static record Packet(byte[] data) implements CustomPacketPayload {
        static final Type<Packet> TYPE=new Type<>(Identifier.fromNamespaceAndPath("ferrum","fx"));
        static final StreamCodec<FriendlyByteBuf,Packet> CODEC=new StreamCodec<>(){
            public Packet decode(FriendlyByteBuf b){if(b.readableBytes()>54)throw new IllegalArgumentException();byte[] data=new byte[b.readableBytes()];b.readBytes(data);return new Packet(data);}
            public void encode(FriendlyByteBuf b,Packet p){b.writeBytes(p.data);}
        };
        public Type<Packet> type(){return TYPE;}
    }

 static final Vec3 UP=new Vec3(0,1,0), X=new Vec3(1,0,0);
 record Signal(int mode,int grade,Vec3 a,Vec3 b,long birth,long last,Vec3 prev,Vec3 end){}
 record Pull(float weight,float brace,float over,float climb,float light,Vec3 target,
             float tension,float drift,float body,float push){
  Vector3f hand(float side,float offset){
   // Um único arco do pulso governa a luva e o início do cabo em primeira pessoa.
   return new Vector3f((.272f+.112f*over+.054f*tension-.028f*push+.015f*drift)*side+.26f*offset,
     -.176f-.06f*brace-.235f*over-.048f*tension+.059f*push+.018f*drift,
     -1.34f+.165f*brace+.19f*over+.12f*light+.094f*tension-.022f*drift);
  }
 }
 record Motion(float start,float end,long time){
  float sample(long now){return start+(end-start)*Math.clamp((now-time)/65000000f,0,1);}
 }
 static final Map<Long,Motion> phases=new HashMap<>();
 static float smooth(float f){float u=Math.clamp(f,0,1);return u*u*(3-2*u);}
 record Tip(Vec3 position,long at){}
 static final Map<Integer,Tip> tips=new HashMap<>();
 static void wrist(int id,double x,double y,double z){
  if(tips.size()<256||tips.containsKey(id))tips.put(id,new Tip(new Vec3(x,y,z),System.nanoTime()));
 }
 static Pull pull(int id){
  var e=events.get((1L<<32)|Integer.toUnsignedLong(id));if(e==null)return null;
  long now=System.nanoTime();
  float a=(now-e.birth)*1e-9f,b=(now-e.last)*1e-9f;
  float w=smooth(a/.126f)*(1-smooth((b-.067f)/.247f));
  if(w<.001f)return null;
  var track=phases.get((1L<<32)|Integer.toUnsignedLong(id));
  float phase=track==null?e.grade:track.sample(now);
  float h=smooth((phase-3)/5),o=smooth((phase-8)/6);
  float catchLine=smooth((a-.108f)/.126f)*(1-smooth((a-.234f)/.24f));
  float body=smooth((a-.046f)/.21f)*(1-smooth((b-.089f)/.235f));
  float floatTime=Math.max(0,a-.24f);
  float wave=(float)(Math.sin(floatTime*6.1)*.72+Math.sin(floatTime*3.7)*.28);
  float push=4*o*(1-o);
  return new Pull(w,h,o,smooth((phase-3)/10),e.grade==1?1:0,e.b,catchLine*(1-h),
    wave*body*(1-h),body,push);
 }
 static final Map<Long,Signal> events=new LinkedHashMap<>();
 static Vec3 position(ByteBuffer data){return new Vec3(data.getDouble(),data.getDouble(),data.getDouble());}
 static boolean good(Vec3 v){return Math.abs(v.x)<31000000&&Math.abs(v.z)<31000000&&Math.abs(v.y)<3000;}
 public static void init(){
  PayloadTypeRegistry.clientboundPlay().register(Packet.TYPE,Packet.CODEC);
  ClientPlayNetworking.registerGlobalReceiver(Packet.TYPE,(p,ctx)->{
   if(p.data.length!=54)return;
   var data=ByteBuffer.wrap(p.data);int mode=data.get();long id=((long)mode<<32)|Integer.toUnsignedLong(data.getInt());int grade=data.get();
   Vec3 a=position(data),b=position(data);
   if(mode<0||mode>5||!good(a)||!good(b)||a.distanceToSqr(b)>6400)return;
   long now=System.nanoTime();
   if(mode==5){GestoFerrum.receber((int)id,grade,b.subtract(a),now);return;}
   var old=events.get(id);
   if(events.size()>=256&&old==null)return;
   if(old==null||mode==2||now-old.last>450000000L)old=new Signal(mode,grade,a,b,now,now,a,b);
   if(mode==1){
    Motion last=phases.get(id);
    float next=Math.max(2,(int)grade);
    float from=last==null||old.birth==now?2:last.sample(now);
    phases.put(id,new Motion(from,next,now));
   }
   events.put(id,new Signal(mode,grade,a,b,old.birth,now,old.a,old.b));
  });
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->c.execute(()->{GestoFerrum.ativos.clear();events.clear();tips.clear();phases.clear();}));
  LevelRenderEvents.COLLECT_SUBMITS.register(FerrumFX::render);
 }
 static void render(LevelRenderContext ctx){
  long now=System.nanoTime();
  events.values().removeIf(e->now-e.last>switch(e.mode){case 2->4000000000L;case 0->125000000L;case 1->330000000L;default->480000000L;});
  phases.keySet().removeIf(id->!events.containsKey(id));
  if(events.isEmpty())return;
  var cam=ctx.levelState().cameraRenderState.pos;
  tips.values().removeIf(v->now-v.at>180000000L);
  var batch=new ArrayList<Signal>();
  var mc=Minecraft.getInstance();
  for(var entry:events.entrySet()){
   var e=entry.getValue();
   if(e.mode==1){
    int owner=entry.getKey().intValue();Vec3 tip=null;
    if(mc.player!=null&&owner==mc.player.getId()&&mc.options.getCameraType().isFirstPerson()){
     Vec3 forward=mc.player.getViewVector(1f);
     Vec3 right=forward.cross(UP).normalize(),up=right.cross(forward);
     double sign=mc.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1;
     var motion=pull(owner);
     if(motion!=null){
      var delta=e.b.subtract(mc.player.position().add(0,1.45,0));
      float offset=(float)Math.clamp(delta.dot(right)/Math.max(.5,delta.length()),-.8,.8);
      var wrist=motion.hand((float)sign,offset);
      tip=cam.add(forward.scale(-wrist.z*.65)).add(right.scale(wrist.x*.65)).add(up.scale(wrist.y*.65));
     }
    }else if(tips.containsKey(owner))tip=tips.get(owner).position;
    if(tip!=null)e=new Signal(e.mode,e.grade,tip,e.b,e.birth,e.last,tip,e.end);
   }
   batch.add(e);
  }
  ctx.submitNodeCollector().order(4).submitCustomGeometry(ctx.poseStack(),RenderTypes.entityTranslucent(WHITE),(pose,out)->{
   var g=new Mesh(pose.pose(),out);
   for(var e:batch)if(e.mode!=1||now-e.last<112000000L)g.emit(e,cam,now);
  });
 }
 record Mesh(Matrix4f m,VertexConsumer out){
  void vertex(Vec3 p,int c){
   float x=(float)p.x,y=(float)p.y,z=(float)p.z;
   out.addVertex(m.m00()*x+m.m10()*y+m.m20()*z+m.m30(),m.m01()*x+m.m11()*y+m.m21()*z+m.m31(),m.m02()*x+m.m12()*y+m.m22()*z+m.m32(),c,.5f,.5f,OverlayTexture.NO_OVERLAY,15728880,0,1,0);
  }
  void face(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int col){vertex(a,col);vertex(b,col);vertex(c,col);vertex(d,col);}
  Vec3 side(Vec3 v){return v.cross(Math.abs(v.y)>.95?X:UP).normalize();}
  Vec3 point(Vec3 x,Vec3 y,double a){return x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));}
  void rod(Vec3 p,Vec3 q,double r,double s,int col,int n){
   Vec3 axis=q.subtract(p).normalize(),x=side(axis),y=axis.cross(x);
   Vec3 a=x;
   for(int i=1;i<=n;i++){
    Vec3 b=point(x,y,i*2*Math.PI/n);
    face(p.add(a.scale(r)),p.add(b.scale(r)),q.add(b.scale(s)),q.add(a.scale(s)),col);
    a=b;
   }
  }
  void orbit(Vec3 p,Vec3 normal,double r,double width,double angle,int n,int gap,int color){
   var x=side(normal);var y=normal.cross(x);
   Vec3 a=point(x,y,angle);
   for(int i=1;i<=n;i++){
    Vec3 b=point(x,y,angle+2*Math.PI*i/n);
    if(gap==0||i%gap!=0)face(p.add(a.scale(r)),p.add(b.scale(r)),p.add(b.scale(r+width)),p.add(a.scale(r+width)),color);
    a=b;
   }
  }
  void emit(Signal e,Vec3 cam,long now){
   double t=(now-e.birth)*1e-9,blend=Math.clamp((now-e.last)/50000000.,0.,1.);
   Vec3 p=e.prev.lerp(e.a,blend).subtract(cam),q=e.end.lerp(e.b,blend).subtract(cam),d=q.subtract(p).normalize();
   switch(e.mode){
    case 0 -> {
     Vec3 x=side(d),y=d.cross(x);
     rod(p,p.add(d.scale(.39)),.079,.003,0xfffff4b3,6);
     rod(p.subtract(d.scale(.38)),p,.05,.079,0xffff7626,6);
     for(int j=0;j<3;j++){
      Vec3 wing=point(x,y,j*2.094+t*9);
      rod(p.subtract(d.scale(.13)),p.subtract(d.scale(.45)).add(wing.scale(.14)),.046,.008,0xfffed376,4);
     }
     rod(p.subtract(d.scale(1.8)),p.subtract(d.scale(.26)),.003,.072,0xbaff9b21,6);
    }
    case 1 -> {
     Vec3 x=side(d),y=d.cross(x);
     rod(p,q,.021,.021,0xff124152,6);
     Vec3 prev=p;
     int count=Math.min(110,10+(int)(p.distanceTo(q)*5));
     for(int j=1;j<=count;j++){
      Vec3 next=p.lerp(q,j/(double)count).add(point(x,y,j*.95-t*14).scale(.023));
      rod(prev,next,.009,.009,0xff4fffee,4);prev=next;
     }
     Vec3 hub=q.subtract(d.scale(.25));
     rod(hub,q,.075,.025,0xffbdfffd,6);
     for(int j=0;j<3;j++){
      Vec3 claw=point(x,y,j*2.094).scale(.18);
      rod(hub,q.add(claw),.046,.008,0xffffbe65,5);
     }
     orbit(hub,d,.17,.026,t*3,24,6,0xff32f9ff);
    }
    case 2 -> {
     int c=e.grade==0?0xffeba25d:0xffd6a4ff;
     double r=t%1.16;
     orbit(p,d,.14,.027,t*2,24,6,c);
     orbit(p,d,.26,.036,-t*1.8,36,12,c);
     orbit(p,d,.33+r*.92,.029,t,56,0,((int)(210*(1-r/1.16))<<24)|(c&0xffffff));
     rod(p,p.add(d.scale(.15)),.058,.003,0xfff8e7ff,5);
     var u=side(d);var v=d.cross(u);
     for(int i=0;i<4;i++){var off=point(u,v,i*Math.PI/2+t*.65);rod(p.add(off.scale(.34)),p.add(off.scale(.51)),.026,.01,c,4);}
    }
    case 3 -> {
     p=p.add(0,.065,0);
     orbit(p,UP,.58,.038,t,48,12,0xffffb33f);
     orbit(p,UP,.46,.062,-t*.55,48,2,0xfff9e592);
     orbit(p,UP,.29,.03,t,4,0,0xffffdb57);
     for(int j=0;j<4;j++){
      var s=p.add(point(X,new Vec3(0,0,1),j*Math.PI*.5+t).scale(.6));
      rod(s,s.add(0,.34+.1*Math.sin(t*4),0),.042,.002,0xcaffb53a,5);
     }
     rod(p,p.add(0,.68,0),.115,.005,0x77ffda5e,8);
    }
    case 4 -> {
     p=p.add(0,.05*Math.sin(t*4),0);
     rod(p.add(0,-.27,0),p,.001,.152,0xff6efc9d,5);
     rod(p,p.add(0,.27,0),.152,.001,0xffdeffed,5);
     rod(p.add(0,-.39,0),p,.001,.24,0x4461ff82,6);
     rod(p,p.add(0,.39,0),.24,.001,0x4461ff82,6);
     for(int k:new int[]{1,-1}){
      var n=new Vec3(Math.cos(t)*.75,k,Math.sin(t)*.75).normalize();
      orbit(p,n,.32,.031,t*k,24,8,0xff72ffab);
     }
     double r=t%1.6;
     orbit(p,UP,.15+r*(.28+e.grade*.10),.03,t,36,4,((int)(188*(1-r/1.6))<<24)|0x9bffad);
    }
   }
  }
 }
}
