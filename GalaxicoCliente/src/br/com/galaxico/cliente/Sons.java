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

    /** true quando a tela já tocou o som dela e o do servidor deve calar. */
    public static boolean trocar(Identifier som) {
        if (!som.getNamespace().startsWith("galaxico_") || !som.getNamespace().endsWith("_66") || !(Minecraft.getInstance().gui.screen() instanceof BancadaTela b)) return false;
        String n = som.getPath();
        if (n.equals("ui_negado")) { b.negar(); return true; }
        return n.equals("ui_aba") || n.equals("ui_clique") || n.endsWith("_concluido") || n.endsWith("_abre") && b.recente();
    }
}
