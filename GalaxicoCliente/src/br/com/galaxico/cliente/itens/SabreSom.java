package br.com.galaxico.cliente.itens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Sons gravados para o primeiro sabre (Guia de Pulso com o Âmbar). Por enquanto todos usam os mesmos. Entram no lugar dos sons comuns que o servidor manda para quem segura o sabre. */
public final class SabreSom {
    private static boolean aceso;
    private static Zumbido vivo;

    private static Identifier id(String n){return Identifier.fromNamespaceAndPath("galaxico_sabres","guia_ambar."+n);}
    static void tocar(String n,float volume){
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id(n),SoundSource.PLAYERS,volume,1,RandomSource.create(),false,0,SoundInstance.Attenuation.NONE,0,0,0,true));
    }

    private static boolean sabreCom(net.minecraft.world.item.ItemStack p){var par=SabreNovo.par(p);return par!=null&&par.cristal()!=null;}
    /** true quando o som do servidor foi trocado pelo deste sabre. */
    public static boolean trocar(Identifier som,float volume,double x,double y,double z){
        var jogador=Minecraft.getInstance().player;
        if(jogador==null||!som.getNamespace().equals("galaxico")||!som.getPath().startsWith("sabres.")||jogador.distanceToSqr(x,y,z)>9)return false;
        boolean nosso=sabreCom(jogador.getMainHandItem());
        if(!nosso&&!aceso)return false;
        switch(som.getPath()){
            case "sabres.ignite" -> {if(!nosso)return false;aceso=true;tocar("liga",volume);}
            case "sabres.retract" -> {aceso=false;tocar("desliga",volume);}
            case "sabres.swing_miss" -> {if(!nosso)return false;tocar("golpe",volume);}
            case "sabres.hit_impact" -> {
                if(!nosso)return false;
                var inst=Itens3D.naMao(jogador.getId());
                boolean pulso=inst!=null&&inst.corte.sabre.serve&&inst.corte.sabre.acertar();
                tocar("impacto",volume);
                if(pulso)tocar("pulso",1);
            }
            case "sabres.idle_player" -> {return nosso;}
            default -> {return false;}
        }
        return true;
    }

    static void zumbir(SabreNovo dono){
        if(vivo!=null&&!vivo.isStopped()){vivo.dono=dono;return;}  // um só zumbido, sem recomeçar
        vivo=new Zumbido(dono);
        Minecraft.getInstance().getSoundManager().play(vivo);
    }
    private static final class Zumbido extends AbstractTickableSoundInstance{
        SabreNovo dono;private float antes;private int parado;
        Zumbido(SabreNovo dono){
            super(SoundEvent.createVariableRangeEvent(id("vivo")),SoundSource.PLAYERS,RandomSource.create());
            this.dono=dono;looping=true;delay=0;volume=0;relative=true;attenuation=SoundInstance.Attenuation.NONE;
        }
        @Override public boolean canStartSilent(){return true;}
        @Override public void tick(){
            // Toca o tempo todo com a lâmina acesa, por baixo de golpes e impactos.
            // Sem desenho novo (guardou o sabre ou trocou de item), o zumbido some em poucos tiques.
            parado=dono.tempo==antes?parado+1:0;antes=dono.tempo;
            boolean pausa=Minecraft.getInstance().isPaused();
            float alvo=parado>8&&!pausa?0:.5f*dono.forca+.2f*dono.clarao;
            volume+=(alvo-volume)*.35f;pitch=1+.05f*dono.clarao;
            if(volume<.004f&&alvo==0)stop();
        }
    }
}
