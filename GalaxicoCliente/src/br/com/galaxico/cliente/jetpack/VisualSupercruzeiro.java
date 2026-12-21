package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.atmosferas.Fluxo;
import br.com.galaxico.atmosferas.Orbita;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;

/** Efeitos de câmera alimentados pela velocidade virtual medida nos pacotes de voo. */
public final class VisualSupercruzeiro {
    private static final double COMECO=800;
    private static final double ASTER_REF=24000;
    private static final double NS_POR_SEGUNDO=1_000_000_000.0;
    private static long quadro;
    private static double intensidade;

    private VisualSupercruzeiro(){}

    static double normalizar(double velocidade){
        if(!Double.isFinite(velocidade))return 0;
        return Math.clamp((velocidade-COMECO)/(ASTER_REF-COMECO),0,1);
    }

    static double suavizar(double atual,double alvo,double dt){
        double tau=alvo>atual?.17:.26;
        return atual+(alvo-atual)*-Math.expm1(-dt/tau);
    }

    static double abertura(double k){return 24.0*Math.pow(k,.73);}
    static double amplitude(double k){return Math.toRadians(.72)*Math.pow(k,1.20);}

    private static boolean aBordo(Camera camera){
        var mc=Minecraft.getInstance();
        return mc.player!=null&&mc.level!=null&&camera==mc.gameRenderer.mainCamera()
            &&camera.entity()==mc.player&&mc.player.isPassenger()&&!mc.player.isSpectator()
            &&Orbita.espaco(mc.level.dimension().identifier());
    }

    public static void atualizar(Camera camera){
        if(!aBordo(camera)){
            quadro=0;
            intensidade=0;
            return;
        }
        if(Minecraft.getInstance().isPaused())return;
        long agora=System.nanoTime();
        double dt=quadro==0?0:Math.clamp((agora-quadro)/NS_POR_SEGUNDO,0,.1);
        quadro=agora;
        intensidade=suavizar(intensidade,normalizar(Fluxo.velocidadeRecente(agora)),dt);
    }

    public static float fov(Camera camera,float normal){
        if(!aBordo(camera)||intensidade<.0001)return normal;
        double preferencia=Minecraft.getInstance().options.fovEffectScale().get();
        return (float)Math.min(Math.max(normal,120),normal+abertura(intensidade)*preferencia);
    }

    public static boolean vibra(Camera camera){
        return intensidade>=.0001&&aBordo(camera)&&Minecraft.getInstance().options.screenEffectScale().get()>0;
    }

    public static boolean vibrar(Camera camera,Quaternionf rotacao){
        if(!vibra(camera))return false;
        double a=amplitude(intensidade)*Minecraft.getInstance().options.screenEffectScale().get();
        double t=(quadro%1_000_000_000_000L)/NS_POR_SEGUNDO;
        rotacao.rotateXYZ((float)(a*.58*Math.sin(2*Math.PI*5.3*t)),
                         (float)(a*.34*Math.sin(2*Math.PI*6.1*t+.70)),
                         (float)(a*(.68*Math.sin(2*Math.PI*4.7*t)+.22*Math.sin(2*Math.PI*7.9*t+1.2))));
        return true;
    }
}
