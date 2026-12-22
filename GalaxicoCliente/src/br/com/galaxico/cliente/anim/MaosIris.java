package br.com.galaxico.cliente.anim;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.item.ItemStack;

/** A mão só recebe uma pose de repouso na mesma passada em que o Iris desenha o item. */
final class MaosIris {
    private static final Iris IRIS = ligar();

    private record Iris(MethodHandle ativo, MethodHandle solidos, MethodHandle translucido) {}

    private MaosIris() {}

    private static Iris ligar() {
        try {
            var tipo = Class.forName("net.irisshaders.iris.pathways.HandRenderer");
            var instancia = tipo.getField("INSTANCE").get(null);
            var lookup = MethodHandles.publicLookup();
            var semArgumento = MethodType.methodType(boolean.class);
            return new Iris(
                lookup.findVirtual(tipo, "isActive", semArgumento).bindTo(instancia),
                lookup.findVirtual(tipo, "isRenderingSolid", semArgumento).bindTo(instancia),
                lookup.findVirtual(tipo, "isHandTranslucent", MethodType.methodType(boolean.class, ItemStack.class)).bindTo(instancia));
        } catch (ReflectiveOperationException | LinkageError ignorado) {
            return null;
        }
    }

    static int visiveis(ItemStack principal, ItemStack secundaria, int bitPrincipal) {
        if (IRIS == null) return 3;
        try {
            if (!(boolean) IRIS.ativo.invokeExact()) return 3;
            boolean solidos = (boolean) IRIS.solidos.invokeExact();
            int mascara = 0;
            if (solidos != (boolean) IRIS.translucido.invokeExact(principal)) mascara |= bitPrincipal;
            if (solidos != (boolean) IRIS.translucido.invokeExact(secundaria)) mascara |= 3 ^ bitPrincipal;
            return mascara;
        } catch (Throwable ignorado) {
            return 3;
        }
    }
}
