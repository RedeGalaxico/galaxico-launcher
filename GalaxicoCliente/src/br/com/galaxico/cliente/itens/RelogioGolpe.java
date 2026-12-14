package br.com.galaxico.cliente.itens;

import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.Map;

/**
 * Fase exata do golpe de mineração do GalaxicoEquipamentos (variável `stroke` das expressões).
 *
 * A cada golpe o plugin manda uma recarga de período primo P conforme a duração d do golpe
 * (MiningMotion.STROKE_CLOCKS, d = 4..20 tiques). Lendo o início e o fim da recarga, o mod sabe P, logo d, e devolve
 * tiques decorridos / d. Para recargas que não são relógio de golpe, devolve a fração decorrida da recarga.
 */
final class RelogioGolpe {
    private static final int[] PERIODOS = {23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97};
    private static final int MIN = 4;
    private static final MethodHandle MAPA, TIQUE, INICIO, FIM;

    static {
        MethodHandle m = null, t = null, a = null, b = null;
        try {
            var l = MethodHandles.privateLookupIn(ItemCooldowns.class, MethodHandles.lookup());
            m = l.findGetter(ItemCooldowns.class, "cooldowns", Map.class);
            t = l.findGetter(ItemCooldowns.class, "tickCount", int.class);
            var inst = Class.forName("net.minecraft.world.item.ItemCooldowns$CooldownInstance");
            var li = MethodHandles.privateLookupIn(inst, MethodHandles.lookup());
            a = li.findGetter(inst, "startTime", int.class).asType(java.lang.invoke.MethodType.methodType(int.class, Object.class));
            b = li.findGetter(inst, "endTime", int.class).asType(java.lang.invoke.MethodType.methodType(int.class, Object.class));
        } catch (Throwable e) {
            System.err.println("[Galáxico] relógio de golpe indisponível: " + e);
            m = null;
        }
        MAPA = m;
        TIQUE = t;
        INICIO = a;
        FIM = b;
    }

    private RelogioGolpe() {}

    /** -1 sem recarga; senão a fase do golpe (pode passar de 1 depois do fim do golpe). */
    static float fase(ItemCooldowns c, ItemStack pilha, float parcial) {
        if (MAPA == null) return -1;
        try {
            Object inst = ((Map<?, ?>) MAPA.invoke(c)).get(c.getCooldownGroup(pilha));
            if (inst == null) return -1;
            int inicio = (int) INICIO.invoke(inst);
            int total = (int) FIM.invoke(inst) - inicio;
            float passado = (int) TIQUE.invoke(c) + parcial - inicio;
            for (int i = 0; i < PERIODOS.length; i++)
                if (PERIODOS[i] == total) return Math.max(0, passado / (MIN + i));
            return total > 0 ? Math.max(0, passado / total) : -1;
        } catch (Throwable e) {
            return -1;
        }
    }
}
