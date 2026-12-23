package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Pose;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.Vestido;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
abstract class HumanoidStateMixin implements Vestido {
    @Unique private final Modelo[] galaxico$pecas = new Modelo[4];
    @Unique private final boolean[] galaxico$encantadas = new boolean[4];
    @Unique private final float[][] galaxico$panos = new float[4][];
    @Unique private final br.com.galaxico.cliente.armadura.movel.Movel[] galaxico$moveis = new br.com.galaxico.cliente.armadura.movel.Movel[4];
    @Unique private Pose galaxico$pose;
    @Unique private final float[] galaxico$bracos = new float[11];
    @Unique private final br.com.galaxico.cliente.itens.Quadro[] galaxico$itens = new br.com.galaxico.cliente.itens.Quadro[4];

    @Override public Modelo[] galaxico$pecas() { return galaxico$pecas; }
    @Override public boolean[] galaxico$encantadas() { return galaxico$encantadas; }
    @Override public float[][] galaxico$panos() { return galaxico$panos; }
    @Override public br.com.galaxico.cliente.armadura.movel.Movel[] galaxico$moveis() { return galaxico$moveis; }
    @Override public Pose galaxico$pose() { return galaxico$pose; }
    @Override public void galaxico$pose(Pose pose) { galaxico$pose = pose; }
    @Override public float[] galaxico$bracos() { return galaxico$bracos; }
    @Override public br.com.galaxico.cliente.itens.Quadro[] galaxico$itens() { return galaxico$itens; }
}
