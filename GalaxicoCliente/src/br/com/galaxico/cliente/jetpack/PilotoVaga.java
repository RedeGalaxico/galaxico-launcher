package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import static br.com.galaxico.cliente.jetpack.VagaLumeCliente.*;

final class PilotoVaga {
    // Pivô e empunhadura no espaço de cada modelo, espelhados ao longo do eixo X.
    static final float[] COMMANDS={2.73f,14.62f,-25.1f,2.73f,16.91f,-25.81f};
    record Limb(Matrix4f upper,Matrix4f lower,float a,float b){}
    final Vector3f[] grip=new Vector3f[2];
    final Limb[] arms=new Limb[2],legs=new Limb[2];
    final Matrix4f[] handles=new Matrix4f[2];
    final float[] error=new float[2];
    final Matrix4f body,head;
    final float seat;
    static Matrix4f segment(Vector3f from,Vector3f to){
        Vector3f d=new Vector3f(to).sub(from);
        return new Matrix4f().translation(new Vector3f(from).lerp(to,.5f)).rotate(new Quaternionf().rotationTo(0,-1,0,d.x,d.y,d.z));
    }
    static Limb limb(Vector3f a,Vector3f elbow,Vector3f b){
        return new Limb(segment(a,elbow),segment(elbow,b),a.distance(elbow),elbow.distance(b));
    }
    PilotoVaga(Hull h,Matrix4f root,Matrix4f[] bones,boolean passenger){
        var c=COMMANDS;
        float seatY=14.10f;
        var center=new Vector3f(0,seatY,-24f);
        var hips=new Matrix4f().translation(center).scale(.80f).rotateZ(.062f*h.lean).rotateX(.076f-.123f*h.surge-.045f*h.pitch);
        body=new Matrix4f(hips).translate(0,2.79f,0);
        head=new Matrix4f(hips).translate(0,7.42f-h.load*.12f,-.48f).rotateY(-.32f*h.stick).rotateX(.13f*h.pitch-.085f*h.surge-.06f).rotateZ(-.10f*h.lean);
        seat=body.transformPosition(new Vector3f(0,-2.79f,0)).distance(center);
        for(int i=0;i<2;i++){
            int s=i*2-1;
            float speed=(i==0?-.38f*h.throttle:.315f*h.pitch+.058f*h.surge);
            float lateral=i==0?-.045f*h.stick:-.29f*h.stick;
            var lever=new Matrix4f().translation(s*c[0],c[1],c[2]).rotateZ(lateral).rotateX(speed).translate(-s*c[0],-c[1],-c[2]);
            if(!passenger)bones[20+15*i]=root.mul(lever,new Matrix4f());
            var target=grip[i]=lever.transformPosition(new Vector3f(s*c[3],c[4],c[5]));
            handles[i]=new Matrix4f(lever).translate(s*c[3],c[4],c[5]);
            if(passenger)target.set(s*1.55f,seatY+1.05f,-25.72f);
            var shoulder=hips.transformPosition(new Vector3f(s*2.66f,4.57f,0));
            var axis=new Vector3f(target).sub(shoulder);
            float dist=axis.length();axis.normalize();
            var pole=new Vector3f(s*.33f,-1,.52f);
            pole.fma(-pole.dot(axis),axis).normalize();
            float bend=(float)Math.sqrt(Math.max(.23f,2.26f*2.26f-dist*dist*.25f));
            var elbow=new Vector3f(shoulder).lerp(target,.5f).fma(bend,pole);
            arms[i]=limb(shoulder,elbow,target);
            var end=arms[i].lower.transformPosition(new Vector3f(0,-arms[i].b*.5f,0));
            error[i]=root.transformPosition(end).distance(bones[20+15*i].transformPosition(new Vector3f(s*c[3],c[4],c[5])));
            var knee=new Vector3f(s*1.38f,seatY+.42f,-26.5f);
            legs[i]=limb(new Vector3f(s*1.04f,seatY,-24f),knee,new Vector3f(s*1.32f,10.65f,-28.0f-s*h.stick*.32f));
        }
    }
    void submit(LevelRenderContext ctx,Matrix4f root,Hull h,int id){
        var mc=Minecraft.getInstance();
        if(!(mc.level.getEntity(id) instanceof AbstractClientPlayer player))return;
        boolean first=player==mc.player&&mc.options.getCameraType().isFirstPerson();
        int luz=LuzesNaves.ocupante(root,ctx.levelState().cameraRenderState.pos,body.transformPosition(new Vector3f()));
        var skin=player.getSkin();boolean slim=skin.model()==PlayerModelType.SLIM;
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.entityCutout(skin.body().texturePath()),(pose,out)->{
            var draw=new Skin(pose.pose().mul(root,new Matrix4f()),out,luz);
            for(int layer=0;layer<2;layer++){
                float e=.07f*layer;
                if(!first){
                    draw.box(head,3.88f+.29f*layer,3.88f+.29f*layer,3.88f+.29f*layer,32*layer,0,8,8,8,0,8);
                    draw.box(body,3.95f+e,5.66f+e,1.95f+e,16,16+16*layer,8,12,4,0,12);
                }
                for(int i=0;i<2;i++){
                    int u=i==0?32+16*layer:40,v=i==0?48:16+16*layer;
                    var a=arms[i];var leg=legs[i];int w=slim?3:4;
                    float width=(slim?1.42f:1.74f)+e;
                    draw.box(a.upper,width,a.a+.19f+e,1.76f+e,u,v,w,12,4,0,6);
                    draw.box(a.lower,width,a.b+.13f+e,1.74f+e,u,v,w,12,4,6,5);
                    var palm=new Matrix4f(a.lower).translate(0,-a.b*.5f,0);
                    draw.box(palm,width+.04f,1.17f+e,1.76f+e,u,v,w,12,4,9,3);
                    u=i==0?16-16*layer:0;v=i==0?48:16+16*layer;
                    draw.box(leg.upper,1.91f+e,leg.a+.14f+e,1.88f+e,u,v,4,12,4,0,6);
                    draw.box(leg.lower,1.91f+e,leg.b+.21f+e,1.85f+e,u,v,4,12,4,6,6);
                }
            }
        });
    }
    static final class Skin {
        final Matrix4f root,m=new Matrix4f();final VertexConsumer out;
        final Vector3f n=new Vector3f(),p=new Vector3f();
        final int ambiente;
        Skin(Matrix4f root,VertexConsumer out,int luz){this.root=root;this.out=out;this.ambiente=luz;}
        int color=-1;
        void block(Matrix4f frame,float x,float y,float z,float w,float h,float d,int rgb){
            color=rgb;box(new Matrix4f(frame).translate(x,y,z),w,h,d,0,0,8,8,8,0,8);
        }
        void box(Matrix4f part,float w,float h,float d,int u,int v,int W,int H,int D,int off,int span){
            root.mul(part,m);float x=w/2,y=h/2,z=d/2;int t=v+D+off;
            face(x,y,-z,-w,0,0,0,-h,0,u+D,t,W,span);
            face(-x,y,z,w,0,0,0,-h,0,u+2*D+W,t,W,span);
            face(x,y,z,0,0,-d,0,-h,0,u,t,D,span);
            face(-x,y,-z,0,0,d,0,-h,0,u+D+W,t,D,span);
            face(x,y,z,-w,0,0,0,0,-d,u+D,v,W,D);
            face(x,-y,-z,-w,0,0,0,0,d,u+D+W,v,W,D);
        }
        void vertex(float x,float y,float z,float u,float v){
            m.transformPosition(p.set(x,y,z));
            out.addVertex(p.x,p.y,p.z,color,u/64,v/64,OverlayTexture.NO_OVERLAY,ambiente,n.x,n.y,n.z);
        }
        void face(float x,float y,float z,float a,float b,float c,float d,float e,float f,int u,int v,int w,int h){
            m.transformDirection(n.set(d,e,f).cross(a,b,c)).normalize();
            vertex(x,y,z,u,v);vertex(x+d,y+e,z+f,u,v+h);vertex(x+d+a,y+e+b,z+f+c,u+w,v+h);vertex(x+a,y+b,z+c,u+w,v);
        }
    }
}