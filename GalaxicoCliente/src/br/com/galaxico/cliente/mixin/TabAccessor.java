package br.com.galaxico.cliente.mixin;
import java.util.List;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(PlayerTabOverlay.class)
public interface TabAccessor {
    @Invoker("getPlayerInfos") List<PlayerInfo> galaxico$jogadores();
}
