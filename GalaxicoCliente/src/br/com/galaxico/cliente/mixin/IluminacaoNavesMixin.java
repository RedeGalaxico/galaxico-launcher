package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.LuzesNaves;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockLightEngine.class)
abstract class IluminacaoNavesMixin {
    // Conserva o teste de seção habilitada e a propagação normal com oclusão do Minecraft.
    @ModifyVariable(method="getEmission",at=@At("STORE"),ordinal=0)
    private int galaxico$luzLocal(int original,long local,BlockState estado){
        return LuzesNaves.emissao(this,local,original);
    }
}
