package br.com.galaxico.atmosferas.mixin;
import br.com.galaxico.atmosferas.*;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SkyRenderState.class)
abstract class EstadoMixin implements Estado {
    @Unique private Nuvens.Clima galaxico$nuvens;
    public Nuvens.Clima galaxico$clima(){return galaxico$nuvens;}
    public void galaxico$clima(Nuvens.Clima clima){galaxico$nuvens=clima;}
    @Unique private float galaxico$segundos;
    public float galaxico$tempo(){return galaxico$segundos;}
    public void galaxico$tempo(float tempo){galaxico$segundos=tempo;}
    @Unique private Orbita.Vista galaxico$vista;
    public Orbita.Vista galaxico$orbita(){return galaxico$vista;}
    public void galaxico$orbita(Orbita.Vista value){galaxico$vista=value;}
    @Unique private Planeta galaxico$mundo;
    public Planeta galaxico$planeta(){return galaxico$mundo;}
    public void galaxico$planeta(Planeta value){galaxico$mundo=value;}
}
