package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.jetpack.Piloto.Limb;
import static br.com.galaxico.cliente.jetpack.Piloto.limb;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static br.com.galaxico.cliente.jetpack.VagaLumeCliente.*;

final class PilotoVaga {
    // Pivô e empunhadura no espaço de cada modelo, espelhados ao longo do eixo X.
    static final float[] COMMANDS={2.73f,14.62f,-25.1f,2.73f,16.91f,-25.81f};
    final Vector3f[] grip=new Vector3f[2];
    final Limb[] arms=new Limb[2],legs=new Limb[2];
    final Matrix4f[] handles=new Matrix4f[2];
    final float[] error=new float[2];
    final Matrix4f body,head;
    final float seat;
    private final boolean first;
    PilotoVaga(Hull h,Matrix4f root,Matrix4f[] bones,boolean passenger,int id){
        var mc = Minecraft.getInstance();
        first = mc.player != null && mc.player.getId() == id && mc.options.getCameraType().isFirstPerson();
        var c=COMMANDS;
        // Na Vaga-Lume os olhos ficam sobre o banco. Recuar a postura local
        // deixa a gola abaixo do painel sem deslocar os punhos ou o observador.
        float recuo=first?1.82f:0;
        float seatY=first?13.82f:14.10f, seatZ=-24f+recuo;
        if(first){
            // Encosto do piloto ou de um dos dois passageiros, no espaço da nave.
            int banco=!passenger?15:id==h.pass1?18:33;
            bones[banco]=new Matrix4f(bones[banco]).translate(0,0,recuo);
        }
        var center=new Vector3f(0,seatY,seatZ);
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
            var end=arms[i].lower().transformPosition(new Vector3f(0,-arms[i].b()*.5f,0));
            error[i]=root.transformPosition(end).distance(bones[20+15*i].transformPosition(new Vector3f(s*c[3],c[4],c[5])));
            var knee=new Vector3f(s*1.38f,seatY+.42f,-26.5f);
            legs[i]=limb(new Vector3f(s*1.04f,seatY,seatZ),knee,new Vector3f(s*1.32f,10.65f,-28.0f-s*h.stick*.32f));
        }
    }
    void submit(LevelRenderContext ctx,Matrix4f root,Hull h,int id){
        var mc=Minecraft.getInstance();
        if(!(mc.level.getEntity(id) instanceof AbstractClientPlayer player))return;
        int luz=LuzesNaves.ocupante(root,ctx.levelState().cameraRenderState.pos,body.transformPosition(new Vector3f()));
        Ocupante.desenhar(ctx,root,player,first,luz,body,head,arms,legs);
    }
}
