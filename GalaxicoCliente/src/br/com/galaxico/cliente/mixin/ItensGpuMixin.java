package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.armadura.MalhaPlaca;
import br.com.galaxico.cliente.jetpack.*;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.*;
import net.minecraft.client.renderer.feature.*;
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTypeFeatureRenderer.class)
abstract class ItensGpuMixin {
    @Shadow @Final private List<?> groups;
    @Unique private Map<Integer, ItensGpu.Lote> gxItens;
    @Unique private Map<Integer, MalhaPlaca.Grupo> gxItensPlaca;

    @ModifyVariable(method = "prepareGroup", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<?> gxSepararItens(List<?> lista, FeatureFrameContext ctx, List<?> orig, boolean ordenado) {
        if (!((Object) this instanceof ItemFeatureRenderer)) return lista;
        if (FrotaGpu.comShader()) {
            var restantes = new ArrayList<Object>();
            var grupo = MalhaPlaca.itens(lista, ordenado, restantes);
            if (grupo == null) return lista;
            if (gxItensPlaca == null) gxItensPlaca = new HashMap<>();
            gxItensPlaca.put(groups.size(), grupo);
            return restantes;
        }
        var lote = ItensGpu.preparar(lista, ordenado);
        if (lote == null) return lista;
        if (gxItens == null) gxItens = new HashMap<>();
        gxItens.put(groups.size(), lote);
        return lote.restantes;
    }

    @Inject(method = "executeGroup", at = @At("HEAD"))
    private void gxDesenharItens(FeatureFrameContext ctx, OitStage oit, RenderPass pass, int i, List<?> lista, boolean ordem, CallbackInfo ci) {
        var placa = gxItensPlaca == null || oit != null ? null : gxItensPlaca.get(i);
        if (placa != null) placa.desenhar(pass);
        var lote = gxItens == null || oit != null ? null : gxItens.get(i);
        if (lote == null) return;
        try {
            lote.desenhar(pass);
        } catch (RuntimeException | LinkageError e) {
            ItensGpu.falha("desenho", e);
        }
    }

    @Inject(method = "finishExecute", at = @At("TAIL"))
    private void gxFimItens(FeatureFrameContext ctx, CallbackInfo ci) {
        if (gxItensPlaca != null && !gxItensPlaca.isEmpty()) { gxItensPlaca.clear(); FrotaGpu.devolver(); }
        if (gxItens != null && !gxItens.isEmpty()) { gxItens.clear(); FrotaGpu.devolver(); }
    }
}
