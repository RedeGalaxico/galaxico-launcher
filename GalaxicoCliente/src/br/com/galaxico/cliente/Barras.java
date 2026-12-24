package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.HudCabine;
import java.util.*;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Reconhece o dono de cada barra pelo título que os plugins do Galáxico enviam. */
public final class Barras {
    private static final EnumSet<Huds> MOVIDOS = EnumSet.noneOf(Huds.class);
    private static Huds atual;
    private static boolean filtrando;

    private Barras() {}

    static Huds dono(Component titulo) {
        var h = chave(titulo);
        return h != null ? h : fonte(titulo) ? Huds.MISSAO : Huds.CHEFES;
    }
    private static Huds chave(Component c) {
        if (c.getContents() instanceof TranslatableContents t) {
            String k = t.getKey();
            if (k.startsWith("galaxico.cockpit.")) return Huds.NAVE;
            if (k.startsWith("galaxico.motor.")) return Huds.JETPACK;
            if (k.startsWith("galaxico.hud.leitura.") || k.startsWith("galaxico.hud.cartao.")) return Huds.AMBIENTE;
        }
        for (var s : c.getSiblings()) { var h = chave(s); if (h != null) return h; }
        return null;
    }
    private static boolean fonte(Component c) {
        if (c.getStyle().getFont() instanceof FontDescription.Resource f && "galaxico_interface".equals(f.id().getNamespace())) return true;
        for (var s : c.getSiblings()) if (fonte(s)) return true;
        return false;
    }

    /** Passadas de desenho: null leva tudo que está no lugar original, na ordem do jogo. */
    public static List<Huds> separar(Collection<LerpingBossEvent> barras) {
        MOVIDOS.clear();
        var passadas = new ArrayList<Huds>(); passadas.add(null);
        var conta = new EnumMap<Huds, Integer>(Huds.class);
        for (var b : barras) conta.merge(dono(b.getName()), 1, Integer::sum);
        float y = conta.containsKey(Huds.NAVE) && Huds.NAVE.intacto() ? 4 + HudCabine.desenhada() : previaDaNave() ? 4 + HudCabine.altura() : 1;
        for (var b : barras) {
            var h = dono(b.getName());
            if (!h.visivel()) h.topo = -1;
            h.barras = conta.get(h);
            if (h.intacto()) {
                if (h != Huds.NAVE) { if (!Huds.novo(h)) h.topo = y; y += 19; } else h.topo = 2;
            } else if (MOVIDOS.add(h)) passadas.add(h);
            Huds.marcar(h);
        }
        Huds.fimDaMedida();
        return passadas;
    }
    /** A prévia da nave ocupa o topo: as outras barras descem, como em um voo de verdade. */
    private static boolean previaDaNave() { return Huds.COM_PREVIA.contains(Huds.NAVE) && Huds.NAVE.padrao() && !Huds.NAVE.some(); }
    public static int margem(int original) { return filtrando && atual == null && previaDaNave() ? original + HudCabine.altura() + 3 : original; }
    public static void atual(Huds h) { atual = h; filtrando = true; }
    public static void fim() { filtrando = false; atual = null; }
    public static Collection<LerpingBossEvent> filtrar(Collection<LerpingBossEvent> barras) {
        if (!filtrando || MOVIDOS.isEmpty()) return barras;
        return barras.stream().filter(b -> { var h = dono(b.getName()); return atual == null ? !MOVIDOS.contains(h) : h == atual; }).toList();
    }
}
