package br.com.galaxico.cliente.itens;

import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Último golpe bloqueado por entidade (tique do relógio do nível). */
public final class Bloqueios {
    private static final Map<Integer, Long> ULTIMO = new HashMap<>();

    private Bloqueios() {}

    public static void registrar(LivingEntity e) {
        if (ULTIMO.size() > 512) ULTIMO.clear();
        ULTIMO.put(e.getId(), e.level().getGameTime());
    }

    /** Tiques desde o último bloqueio; muito grande se nunca bloqueou. */
    static float desde(LivingEntity e, float parcial) {
        Long t = ULTIMO.get(e.getId());
        return t == null ? 1e6f : e.level().getGameTime() - t + parcial;
    }
}
