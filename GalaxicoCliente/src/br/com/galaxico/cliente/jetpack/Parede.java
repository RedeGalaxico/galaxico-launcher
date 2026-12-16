package br.com.galaxico.cliente.jetpack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Uma seção de parede entre a câmera e toda a caixa pode ocultar o casco.
 * Não basta o bloco da mira. Todos os raios extremos precisam passar pelo
 * interior da região sólida já desenhada. A iluminação continua ativa. */
final class Parede {
    private static final double R=22;
    private static final boolean desligado=Boolean.getBoolean("galaxico.otimizacao.semOclusao");
    static boolean cobre(Vec3 cam,double x,double y,double z){
        if(desligado||!FrotaGpu.permiteOclusao())return false;
        double dx=x-cam.x,dy=y-cam.y,dz=z-cam.z;
        double ax=Math.abs(dx),ay=Math.abs(dy),az=Math.abs(dz);
        if(Math.max(ax,Math.max(ay,az))<R+18)return false;
        if(ax>=ay&&ax>=az)return testar(0,cam.x,cam.y,cam.z,dx,dy,dz);
        if(ay>=az)return testar(1,cam.y,cam.z,cam.x,dy,dz,dx);
        return testar(2,cam.z,cam.x,cam.y,dz,dx,dy);
    }
    private static boolean testar(int eixo,double cam,double u,double v,double dx,double du,double dv){
        int plano=(int)Math.floor(cam+Math.copySign(2.5,dx));
        double d=Math.abs(plano+.5-cam);
        double perto=d/(Math.abs(dx)-R),longe=d/(Math.abs(dx)+R);
        int a=(int)Math.floor(u+Math.min((du-R)*perto,(du-R)*longe)-.15);
        int b=(int)Math.floor(u+Math.max((du+R)*perto,(du+R)*longe)+.15);
        int c=(int)Math.floor(v+Math.min((dv-R)*perto,(dv-R)*longe)-.15);
        int f=(int)Math.floor(v+Math.max((dv+R)*perto,(dv+R)*longe)+.15);
        if((b-a+1)*(f-c+1)>64)return false;
        var mc=Minecraft.getInstance();var mundo=mc.level;
        if(mundo==null||mc.wireframe)return false;
        var p=new BlockPos.MutableBlockPos();
        for(int i=a;i<=b;i++)for(int j=c;j<=f;j++){
            if(eixo==0)p.set(plano,i,j);
            else if(eixo==1)p.set(j,plano,i);
            else p.set(i,j,plano);
            if(!mundo.hasChunkAt(p))return false;
            var s=mundo.getBlockState(p);
            if(!s.isSolidRender()||!s.canOcclude()||!s.isCollisionShapeFullBlock(mundo,p)
                ||!mc.levelRenderer.isSectionCompiledAndVisible(p,0L))return false;
        }
        return true;
    }
}
