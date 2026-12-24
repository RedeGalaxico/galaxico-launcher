package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Marcador;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Display.TextDisplay.class)
abstract class TextoMarcadorMixin implements Marcador.Texto {
    @Shadow protected abstract Component getText();
    public Component galaxico$texto(){return getText();}
}

@Mixin(EntityRenderDispatcher.class)
abstract class MarcadorMixin {
    @Inject(method="shouldRender",at=@At("HEAD"),cancellable=true)
    private void galaxico$marcador(Entity e,Frustum frustum,double x,double y,double z,float parcial,CallbackInfoReturnable<Boolean> ci){
        if(e instanceof Display.TextDisplay && (Marcador.receber(e) || Marcador.caminhoOculto(e)))ci.setReturnValue(false);
    }
}
