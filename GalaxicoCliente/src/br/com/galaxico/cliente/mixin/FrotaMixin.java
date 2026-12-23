package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.FrotaGpu;
import br.com.galaxico.cliente.CompatibilidadeGrafica;
import br.com.galaxico.cliente.armadura.MalhaPlaca;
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
    @Unique private Map<Integer,MalhaPlaca.Grupo> gxPlacas;

    // Mantém o índice do grupo e a ordem dos passes do renderer original.
    @ModifyVariable(method="prepareGroup", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private List<?> gxPreparar(List<?> lista,FeatureFrameContext ctx,List<?> orig,boolean ordenado){
        if(!((Object)this instanceof CustomFeatureRenderer))return lista;
        MalhaPlaca.abrir();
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
    // Com shaders, as armaduras deste grupo ficam prontas na placa e saem junto com ele.
    @Inject(method="prepareGroup",at=@At("TAIL"))
    private void gxPlaca(FeatureFrameContext ctx,List<?> lista,boolean ordenado,CallbackInfo ci){
        if(!((Object)this instanceof CustomFeatureRenderer))return;
        var g=MalhaPlaca.fechar();
        if(g==null)return;
        if(gxPlacas==null)gxPlacas=new HashMap<>();
        gxPlacas.put(groups.size()-1,g);
    }
    @Inject(method="executeGroup",at=@At("TAIL"))
    private void gxDesenharPlaca(FeatureFrameContext ctx,OitStage oit,RenderPass pass,int i,List<?> lista,boolean ordem,CallbackInfo ci){
        var g=gxPlacas==null||oit!=null?null:gxPlacas.get(i);
        if(g!=null)g.desenhar(pass);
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
        if(gxPlacas!=null&&!gxPlacas.isEmpty()){gxPlacas.clear();FrotaGpu.devolver();}
    }
}
