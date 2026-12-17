package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.FrotaGpu;
import br.com.galaxico.cliente.CompatibilidadeGrafica;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.*;
import net.minecraft.client.renderer.feature.*;
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTypeFeatureRenderer.class)
abstract class FrotaMixin {
    @Shadow @Final private List<?> groups;
    @Unique private Map<Integer,FrotaGpu.Lote> gxLotes;

    // Mantém o índice do grupo e a ordem dos passes do renderer original.
    @ModifyVariable(method="prepareGroup", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private List<?> gxPreparar(List<?> lista,FeatureFrameContext ctx,List<?> orig,boolean ordenado){
        if(!((Object)this instanceof CustomFeatureRenderer))return lista;
        FrotaGpu.Lote lote;
        try {
            lote = FrotaGpu.preparar(ctx, lista);
        } catch (RuntimeException | LinkageError falha) {
            CompatibilidadeGrafica.falha("preparo da geometria", falha);
            return lista;
        }
        if(lote==null)return lista;
        if(gxLotes==null)gxLotes=new HashMap<>();
        gxLotes.put(groups.size(),lote);
        return List.of();
    }
    @Inject(method="executeGroup",at=@At("HEAD"),cancellable=true)
    private void gxExecutar(FeatureFrameContext ctx,OitStage oit,RenderPass pass,int i,List<?> lista,boolean ordem,CallbackInfo ci){
        if(gxLotes==null)return;
        var lote=gxLotes.get(i);
        if (lote != null) {
            // O grupo original entrou vazio neste quadro. O emissor padrão volta no próximo.
            if (!CompatibilidadeGrafica.ativa()) {
                try {
                    lote.desenhar(ctx, oit, pass);
                } catch (RuntimeException | LinkageError falha) {
                    CompatibilidadeGrafica.falha("desenho da geometria", falha);
                }
            }
            ci.cancel();
        }
    }
    @Inject(method="finishExecute",at=@At("TAIL"))
    private void gxFim(FeatureFrameContext ctx,CallbackInfo ci){
        if(gxLotes!=null){gxLotes.clear();FrotaGpu.devolver();}
    }
}
