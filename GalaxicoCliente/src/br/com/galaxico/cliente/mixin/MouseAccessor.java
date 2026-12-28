package br.com.galaxico.cliente.mixin;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(MouseHandler.class)
public interface MouseAccessor {
    @Accessor("xpos") double galaxico$x();
    @Accessor("ypos") double galaxico$y();
    @Accessor("xpos") void galaxico$x(double x);
    @Accessor("ypos") void galaxico$y(double y);
}
