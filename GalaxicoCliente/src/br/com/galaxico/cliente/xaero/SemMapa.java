package br.com.galaxico.cliente.xaero;

import br.com.galaxico.atmosferas.Orbita;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** No Espaço só o mapa das naves funciona: o minimapa e o mapa-múndi do Xaero ficam desligados lá. */
public final class SemMapa {
    private SemMapa() {}
    public static boolean agora() {
        var mc = Minecraft.getInstance();
        return mc.level != null && Orbita.espaco(mc.level.dimension().identifier());
    }
    /** Joga fora os toques das teclas do Xaero, para nada abrir na volta ao planeta. */
    public static void esquecer() {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) if (k.getName().contains("xaero")) while (k.consumeClick()) { }
    }
}
