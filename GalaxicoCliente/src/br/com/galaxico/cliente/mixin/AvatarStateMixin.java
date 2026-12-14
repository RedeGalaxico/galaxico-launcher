package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.Jato;
import br.com.galaxico.cliente.jetpack.JetpackClient;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
abstract class AvatarStateMixin implements JetpackClient.State,br.com.galaxico.cliente.itens.Luneta.Dados,br.com.galaxico.cliente.itens.Folha.Dados {
    @Unique private final br.com.galaxico.cliente.itens.Folha galaxico$papel=new br.com.galaxico.cliente.itens.Folha();
    @Override public br.com.galaxico.cliente.itens.Folha galaxico$folha(){return galaxico$papel;}
    @Unique private final br.com.galaxico.cliente.itens.Luneta galaxico$tubo=new br.com.galaxico.cliente.itens.Luneta();
    @Override public br.com.galaxico.cliente.itens.Luneta galaxico$luneta(){return galaxico$tubo;}
    @Unique private Jato galaxico$jato;
    @Unique private float[] galaxico$medida;

    @Override public Jato galaxico$jato() { return galaxico$jato; }
    @Override public void galaxico$jato(Jato jato) { galaxico$jato = jato; }
    @Override public float[] galaxico$medida() { return galaxico$medida; }
    @Override public void galaxico$medida(float[] medida) { galaxico$medida = medida; }
}