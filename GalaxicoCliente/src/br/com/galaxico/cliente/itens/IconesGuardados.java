package br.com.galaxico.cliente.itens;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * O jogo guarda o ícone de cada item numa folha da interface e só o desenha de novo quando o item é animado. Nesse caso ele
 * refaz o ícone em todo quadro, mesmo a 300 FPS, embora as texturas animadas só mudem 20 vezes por segundo. Aqui um ícone
 * animado é refeito até 30 vezes por segundo. O visor das bancadas não passa por esta folha e continua ao vivo.
 */
public final class IconesGuardados {
    private static final long INTERVALO = 33_000_000L, ESQUECER = 5_000_000_000L;
    private static final Map<Object, Long> FEITOS = new HashMap<>();
    private static long faxina;

    private IconesGuardados() {}

    /** Verdadeiro libera o espaço do ícone no fim deste quadro, e o próximo quadro o desenha de novo. */
    public static boolean refazer(Object chave, boolean animado) {
        if (!animado || Boolean.getBoolean("galaxico.otimizacao.iconesOriginais")) return animado;
        if (chave instanceof List<?> partes) for (int i = partes.size() - 1; i >= 0; i--) if (partes.get(i) instanceof Vitrine.Peca) return true;
        long agora = System.nanoTime();
        if (agora - faxina > ESQUECER) {
            faxina = agora;
            FEITOS.values().removeIf(t -> agora - t > ESQUECER);
        }
        var feito = FEITOS.get(chave);
        if (feito == null) {
            // Cada ícone começa num ponto diferente do intervalo, para não caírem todos no mesmo quadro.
            FEITOS.put(chave, agora - Math.floorMod(chave.hashCode() * 0x9E3779B97F4A7C15L, INTERVALO));
            return false;
        }
        if (agora - feito < INTERVALO) return false;
        FEITOS.put(chave, agora);
        return true;
    }

    public static void limpar() { FEITOS.clear(); }
}
