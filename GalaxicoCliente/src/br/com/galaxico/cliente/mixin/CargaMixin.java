package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Compartilhamento;
import br.com.galaxico.cliente.CacheGeometria;
import br.com.galaxico.cliente.IndicePacotes;
import net.minecraft.client.resources.model.cuboid.*;
import net.minecraft.client.resources.model.geometry.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(net.minecraft.client.resources.model.ModelManager.class)
abstract class CargaMixin {
    @Inject(method="reload", at=@At("HEAD"))
    private void gxAbrir(CallbackInfoReturnable<?> ci){Compartilhamento.iniciar();CacheGeometria.iniciar();IndicePacotes.iniciar();}
    @Inject(method="apply", at=@At("HEAD"))
    private void gxFechar(CallbackInfo ci){Compartilhamento.concluir();CacheGeometria.concluir();IndicePacotes.concluir();}
}
