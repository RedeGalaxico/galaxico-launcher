package br.com.galaxico.cliente;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Sons das telas do Galáxico: bancadas e /diario. Tocam no cliente, na hora do clique, sem esperar o servidor. */
public final class Sons {
    static final Set<String> BANCADAS = Set.of("laminas", "ferramentas", "armamentos", "forja", "oficina", "acabamentos", "montagem", "hangar");
    private static Trabalho vivo;
    private static long ultimoFoco;

    private Sons() { }
    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath("galaxico_sons", n); }

    public static void clique() { tocar("toque"); }
    static void tocar(String n) { tocar(n, 1, 1); }
    static void tocar(String n, float volume, float tom) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id(n), SoundSource.UI, volume, tom, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }
    /** Toque bem baixo ao passar o mouse. Em varredura rápida, no máximo um a cada 45 ms. */
    static void foco() {
        long t = System.currentTimeMillis();
        if (t - ultimoFoco < 45) return;
        ultimoFoco = t; tocar("foco");
    }

    /** O som de trabalho segue a carga: sobe de tom e de volume, e some quando a bancada para. */
    static void trabalhar(String bancada, float carga) {
        if (vivo == null || vivo.isStopped() || !vivo.bancada.equals(bancada)) {
            if (carga <= 0) return;
            if (vivo != null) vivo.alvo = 0;
            vivo = new Trabalho(bancada);
            Minecraft.getInstance().getSoundManager().play(vivo);
        }
        vivo.alvo = carga <= 0 ? 0 : .55f + .45f * carga; vivo.carga = carga;
    }
    static void parar() { if (vivo != null) vivo.alvo = 0; }

    private static final class Trabalho extends AbstractTickableSoundInstance {
        final String bancada; float alvo, carga; private int semTela;
        Trabalho(String bancada) {
            super(SoundEvent.createVariableRangeEvent(id(bancada + "_trabalho")), SoundSource.UI, RandomSource.create());
            this.bancada = bancada; looping = true; delay = 0; volume = .01f; relative = true; attenuation = SoundInstance.Attenuation.NONE;
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            semTela = Minecraft.getInstance().gui.screen() instanceof BancadaTela ? 0 : semTela + 1;
            if (semTela > 2) alvo = 0;
            volume += (alvo - volume) * .4f; pitch = .92f + .22f * carga;
            if (alvo == 0 && volume < .01f) stop();
        }
    }

    /** Telas em que o clique do jogo vira o do Galáxico: as nossas e os diálogos do servidor. */
    public static boolean nossaTela() {
        var t = Minecraft.getInstance().gui.screen();
        return t instanceof net.minecraft.client.gui.screens.dialog.DialogScreen || t != null && t.getClass().getName().startsWith("br.com.galaxico.");
    }

    /** Diálogos, terrenos e editor de HUD não têm som próprio de entrada e saída; passar de um para outro não repete a abertura. */
    private static long saiu;
    static void ligar() {
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, tela, w, h) -> {
            if (!(tela instanceof net.minecraft.client.gui.screens.dialog.DialogScreen || tela instanceof TelaTerreno || tela instanceof TelaPainel || tela instanceof EditorHuds)) return;
            if (tela != aberta && System.currentTimeMillis() - saiu > 400) tocar("abre");
            aberta = tela;
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.remove(tela).register(t -> {
                if (aberta != t) return;
                aberta = null; saiu = System.currentTimeMillis();
                mc.schedule(() -> { if (!nossaTela()) tocar("fecha"); });
            });
        });
    }
    private static net.minecraft.client.gui.screens.Screen aberta;

    /** Som contínuo da broca. O servidor avisa a cada dois segundos de trabalho; sem aviso, a máquina parou ou ficou longe. */
    private static final java.util.Map<net.minecraft.core.BlockPos, Broca> BROCAS = new java.util.HashMap<>();
    public static boolean broca(Identifier som, double x, double y, double z) {
        if (!som.getNamespace().equals("galaxico_sons") || !som.getPath().startsWith("broca_")) return false;
        var onde = net.minecraft.core.BlockPos.containing(x, y, z);
        var b = BROCAS.get(onde);
        if (b == null || b.isStopped() || !b.nome.equals(som.getPath())) {
            if (b != null) b.prazo = 0;
            BROCAS.values().removeIf(Broca::isStopped);
            BROCAS.put(onde, b = new Broca(som.getPath(), onde));
            Minecraft.getInstance().getSoundManager().play(b);
        }
        b.prazo = 60;
        return true;
    }
    private static final class Broca extends AbstractTickableSoundInstance {
        final String nome; int prazo = 60;
        Broca(String nome, net.minecraft.core.BlockPos p) {
            super(SoundEvent.createVariableRangeEvent(id(nome)), SoundSource.BLOCKS, RandomSource.create());
            this.nome = nome; looping = true; delay = 0; volume = .01f; x = p.getX() + .5; y = p.getY() + 1.2; z = p.getZ() + .5;
            // Duas máquinas iguais lado a lado não soam como uma só.
            pitch = .97f + Math.floorMod(p.hashCode(), 7) * .01f;
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            var nivel = Minecraft.getInstance().level;
            if (nivel == null) { stop(); return; }
            prazo--;
            volume += ((prazo > 0 ? .5f : 0) - volume) * .12f;
            if (prazo <= 0 && volume < .01f) stop();
        }
    }

    /** true quando a tela já tocou o som dela e o do servidor deve calar. */
    public static boolean trocar(Identifier som, boolean interfaceDoServidor) {
        // Clique pedido pelo servidor: relógio do jetpack, painel de terrenos, rotas e menus.
        if (som.getNamespace().equals("minecraft") && som.getPath().equals("ui.button.click")) { tocar("toque"); return true; }
        if (!som.getNamespace().startsWith("galaxico_") || !som.getNamespace().endsWith("_66") || !interfaceDoServidor) return false;
        String n = som.getPath();
        n = n.substring(n.lastIndexOf('.') + 1);
        if (Minecraft.getInstance().gui.screen() instanceof BancadaTela b) {
            // A tela já toca abertura, cliques, trabalho e conclusão; daqui só interessam a recusa e a troca de visual.
            if (n.equals("ui_negado")) b.negar();
            else if (n.endsWith("_aparencia") || n.endsWith("_ensaio")) tocar("diario_no");
        } else if (n.equals("ui_clique") || n.equals("clique")) tocar("toque");
        else if (n.equals("ui_aba")) tocar("aba");
        else if (n.equals("ui_negado")) tocar("negado");
        return true;
    }
}
