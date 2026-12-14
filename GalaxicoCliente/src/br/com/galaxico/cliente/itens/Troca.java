package br.com.galaxico.cliente.itens;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/** Uma trajetória por mão. A seleção, o uso e os pacotes continuam no tempo do jogo. */
public final class Troca {
    public static final Troca principal=new Troca(InteractionHand.MAIN_HAND);
    public static final Troca outra=new Troca(InteractionHand.OFF_HAND);
    private final InteractionHand mao;
    private Troca(InteractionHand mao){this.mao=mao;}
    private ItemStack vista=ItemStack.EMPTY, destino=ItemStack.EMPTY;
    private LivingEntity dono;
    private long ultimo, escolha;
    private float fase;
    private boolean arcoNaTroca,mudaLado;
    public float baixa;
    public boolean saida;

    public static boolean arco(ItemStack s){
        return switch(Itens3D.idModelo(s)){
            case "arco_oficina","arco_de_paralaxe" -> true;
            default -> false;
        };
    }

    public static boolean posePropria(ItemStack item) {
        return switch(Itens3D.idModelo(item)){
            case "arco_de_paralaxe","arco_oficina","besta_inducao","crossbow_oficina","corte_ion","espada_vanilla" -> true;
            default -> false;
        };
    }

    private static boolean igual(ItemStack a, ItemStack b){
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty()==b.isEmpty();
        String id=Itens3D.idModelo(a);
        // Balde cheio, mapa preenchido e modos de ferramenta mantêm a mesma empunhadura.
        if (id.equals("corte_ion")) return Objects.equals(a.get(DataComponents.ITEM_MODEL),b.get(DataComponents.ITEM_MODEL));
        if (!id.isEmpty()) return id.equals(Itens3D.idModelo(b)) &&
            !Vanilla3D.outraVariante(a.get(DataComponents.ITEM_MODEL),b.get(DataComponents.ITEM_MODEL),id);
        return ItemStack.isSameItem(a,b) && !Itens3D.temModelo(b)
            && Objects.equals(a.get(DataComponents.ITEM_MODEL),b.get(DataComponents.ITEM_MODEL))
            && Objects.equals(a.get(DataComponents.CUSTOM_MODEL_DATA),b.get(DataComponents.CUSTOM_MODEL_DATA));
    }

    public ItemStack apresentar(LivingEntity p, ItemStack alvo){
        long agora=System.nanoTime();
        if(p!=dono || agora-ultimo>1_500_000_000L){
            dono=p;
            vista=destino=alvo.copy();
            ultimo=agora;
            fase=alvo.isEmpty()?0:1;
        }
        float dt=Minecraft.getInstance().isPaused()?0:Math.clamp((agora-ultimo)*1e-9f,0,.080f);
        ultimo=agora;
        if(!igual(destino,alvo)){
            destino=alvo.copy();
            escolha=agora;
            arcoNaTroca=arco(vista)||arco(alvo);
            mudaLado=arco(vista)!=arco(alvo);
        }
        boolean emUso=p.isUsingItem() && p.getUsedItemHand()==mao;
        saida=!igual(vista,alvo);
        if(saida){
            // Ao voltar ao item anterior, a subida parte da altura atual. Rolagem
            // contínua mantém a mão baixa até parar em uma escolha estável.
            fase=Math.min(1,fase+dt/(emUso?.082f:arcoNaTroca?.187f:.143f));
            if(fase>=1 && (emUso || agora-escolha>=67_000_000L)){
                vista=alvo.copy();
                saida=false;
            }
        }else{
            fase=Math.max(0,fase-dt/(emUso?.150f:arcoNaTroca?.248f:.206f));
            if(!ItemStack.isSameItemSameComponents(vista,alvo))vista=alvo.copy();
        }
        baixa=fase*fase*(3-2*fase);
        if(this==outra&&principal.mudaLado&&p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT)
            baixa=Math.max(baixa,principal.baixa);
        return saida?vista:alvo;
    }

    public boolean mostraArco(){return arco(vista);}

    public static void pose(PoseStack pilha,boolean direita,float x){
        if(x<.0001f)return;
        float lado=direita?1:-1;
        // O pulso abre para fora no meio do percurso. Os extremos têm velocidade nula.
        float arco=4*x*(1-x);
        pilha.translate(lado*(.051f*x+.036f*arco),-.235f*x,.055f*x-.012f*arco);
        pilha.last().rotate(new Quaternionf().rotationXYZ(-.735f*x,-lado*(.17f*x+.061f*arco),lado*(.15f*x+.043f*arco)));
    }
}

