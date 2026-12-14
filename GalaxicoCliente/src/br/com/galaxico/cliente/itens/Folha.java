package br.com.galaxico.cliente.itens;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;

/** Mapa de Oficina. O relevo e os marcadores vêm do MapId da pilha real. */
public final class Folha {
    public interface Dados { Folha galaxico$folha(); }
    public final Matrix4f centro = new Matrix4f();
    public final Vector3f palma=new Vector3f(),apoio=new Vector3f();
    public boolean ativa, instrumentoSecundario, mapaSecundario, arco;
    public final ArcoVisual postura=new ArcoVisual();
    public final Matrix4f centroSecundario=new Matrix4f();
    public final Vector3f palmaSecundaria=new Vector3f();
    public float segunda;
    public static boolean propria(ItemStack item){
        return "mapa".equals(Itens3D.idModelo(item));
    }
    public static boolean instrumento(ItemStack item){
        return switch(Itens3D.idModelo(item)){case "bussola","recuperacao","relogio" -> true;default -> false;};
    }
    // Normal da face de leitura orientada para os olhos. A caixa da bússola abre no plano XZ.
    private static float baixar(AvatarRenderState s,boolean outra){
        var local=Minecraft.getInstance().player;
        return local!=null&&s.id==local.getId()?(outra?Troca.outra:Troca.principal).baixa:0;
    }
    private void mostrador(HumanoidModel<?> m,AvatarRenderState s,ItemStack item,boolean outra){
        String id=Itens3D.idModelo(item);
        int lado=(s.mainArm==HumanoidArm.RIGHT?1:-1)*(outra?-1:1);
        float consulta=Itens3D.consulta(s.id,outra);
        var matriz=outra?centroSecundario:centro;
        var rot=new Quaternionf().rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot);
        var centroMao=rot.transform(new Vector3f(lado*(-4.92f+1.47f*consulta),6.43f-5.29f*consulta,-7.88f-1.68f*consulta));
        float t=baixar(s,outra);
        centroMao.add(-lado*.55f*t,4.1f*t,4.5f*t);
        centroMao.add(m.body.x,m.body.y,m.body.z);
        var olhar=new Quaternionf().rotationZYX(m.head.zRot,m.head.yRot,m.head.xRot);
        var olhos=olhar.transform(new Vector3f(0,-3.7f,-3.7f)).add(m.head.x,m.head.y,m.head.z);
        var normal=olhos.sub(centroMao).normalize();
        var direita=new Vector3f(0,-1,0).cross(normal);
        if(direita.lengthSquared()<.01f)direita.set(-1,0,0);
        direita.normalize();
        var cima=new Vector3f(normal).cross(direita).normalize();
        var ang=new Quaternionf().setFromNormalized(new org.joml.Matrix3f(direita,cima,normal));
        boolean caixa=id.equals("bussola");
        if(caixa)ang.rotateX((float)Math.PI/2);
        float escala=caixa?.5733f:id.equals("relogio")?.576f:.5952f;
        matriz.translationRotateScale(centroMao,ang,new Vector3f(escala));
        var pega=Itens3D.palmaLeitura(s.id,outra?palmaSecundaria:palma,outra);
        pega.x*=lado;
        matriz.transformPosition(pega);
    }
    public static void extrair(Quadro q,ItemStack item,Level mundo){
        q.cartografia=false;
        if(!q.g.id.equals("mapa")||mundo==null||(!q.primeira&&!q.terceira))return;
        var id=item.get(DataComponents.MAP_ID);
        if(id==null)return;
        var data=MapItem.getSavedData(id,mundo);
        if(data==null)return;
        if(q.mapa==null)q.mapa=new MapRenderState();
        Minecraft.getInstance().getMapRenderer().extractRenderState(id,data,q.mapa);
        q.cartografia=true;
    }
    public static void desenhar(Quadro q,com.mojang.blaze3d.vertex.PoseStack pilha,net.minecraft.client.renderer.SubmitNodeCollector fila,int luz){
        if(!q.cartografia)return;
        pilha.pushPose();
        // Frente do pergaminho. O mapa do jogo mede 128 por 128, com Y para baixo.
        pilha.translate(3.53f,12.45f,8.48f);
        float px=8.90f/128;
        pilha.scale(px,-px,-px);
        Minecraft.getInstance().getMapRenderer().render(q.mapa,pilha,fila,false,luz);
        pilha.popPose();
    }
    public void calcular(HumanoidModel<?> m,AvatarRenderState s){
        var item=s.getMainHandItemStack();
        segunda=0;
        var outro=s.mainArm==HumanoidArm.RIGHT?s.leftHandItemStack:s.rightHandItemStack;
        arco=Troca.arco(item)&&Itens3D.temModelo(item)&&postura.calcular(m,s,item);
        mapaSecundario=propria(outro);
        instrumentoSecundario=instrumento(outro);
        if(mapaSecundario){
            int lado=arco||s.mainArm==HumanoidArm.LEFT?1:-1;
            var corpo=new Quaternionf().rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot);
            var pos=corpo.transform(new Vector3f(-2.3f*lado,5.6f,-7.85f)).add(m.body.x,m.body.y,m.body.z);
            float t=baixar(s,true);
            pos.add(-lado*t,4.1f*t,4.5f*t);
            var giro=corpo.rotateY(-.15f*lado).rotateX(.68f).rotateZ((float)Math.PI-.08f*lado);
            centroSecundario.translationRotateScale(pos,giro,new Vector3f(.746f));
            centroSecundario.transformPosition(palmaSecundaria.set(lado<0?-6.46f:5.54f,-3.29f,.04f));
        }
        if(instrumentoSecundario)mostrador(m,s,outro,true);
        if(instrumento(item)){ativa=true;mostrador(m,s,item,false);return;}
        ativa=propria(item);
        if(!ativa)return;
        int sinal=s.mainArm==HumanoidArm.RIGHT?1:-1;
        var ombro=sinal==1?m.rightArm:m.leftArm;
        var tronco=m.body;
        float leitura=Itens3D.aberturaMapa(s.id);
        segunda=leitura;
        var giro=new Quaternionf().rotationZYX(tronco.zRot,tronco.yRot,tronco.xRot);
        var ponto=new Vector3f(-1.75f*sinal*(1-leitura),6.4f-2.2f*leitura,-7.3f-2.1f*leitura);
        giro.transform(ponto).add(tronco.x,tronco.y,tronco.z);
        float t=baixar(s,false);
        ponto.add(-sinal*t,4.1f*t,4.5f*t);
        var q=giro.rotateY(-.19f*sinal*(1-leitura)).rotateX(.78f-.14f*leitura).rotateZ((float)Math.PI-.08f*sinal*(1-leitura));
        float escala=.75f+.14f*leitura;
        centro.translationRotateScale(ponto,q,new Vector3f(escala));
        centro.transformPosition(palma.set(5.38f*sinal,-2.68f,.04f));
        centro.transformPosition(apoio.set(-5.64f*sinal,-2.68f,.04f));
    }
}
