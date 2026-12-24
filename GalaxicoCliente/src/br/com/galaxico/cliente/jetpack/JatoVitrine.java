package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Jetpack fora do corpo, no visor da Oficina. O motor acelera e desacelera como no jogo quando o estado muda. */
public final class JatoVitrine {
    /** Um motor por jetpack: trocar o estado no visor continua a mesma aceleração. */
    private static final Map<String, Jato> MOTORES = new HashMap<>();
    private final String id;
    private final int planeta, aparencia, estado;

    private JatoVitrine(String id, int planeta, int aparencia, int estado) {
        this.id = id; this.planeta = planeta; this.aparencia = aparencia; this.estado = estado;
    }

    public static JatoVitrine de(String planeta, int aparencia, int estado) {
        return new JatoVitrine(planeta + "_" + aparencia, List.of(JatoModelo.PLANETAS).indexOf(planeta) + 1, aparencia, estado);
    }

    static void esquecer() { MOTORES.clear(); }

    private Jato motor() {
        var jato = MOTORES.computeIfAbsent(id, k -> new Jato());
        boolean partida = jato.modelo != null && jato.estado == 0 && estado > 0;
        jato.usar(JatoModelo.de(planeta, aparencia), estado);
        if (partida) jato.ligou();
        return jato;
    }

    /** Caixa da peça parada, vista por {@code vista}. */
    public void medir(Matrix4f vista, Vector3f a, Vector3f b) {
        var jato = motor();
        var ossos = jato.matrizes(new Matrix4f(vista), JatoModelo.COMUM);
        var v = new Vector3f();
        for (int i = 0; i < ossos.length; i++) {
            var d = jato.modelo.faces[i];
            for (int q = 0; q < d.length; q += JatoModelo.QUAD) for (int k = q + 4; k < q + JatoModelo.QUAD; k += 5) {
                ossos[i].transformPosition(d[k], d[k + 1], d[k + 2], v);
                a.min(v);
                b.max(v);
            }
        }
    }

    public void desenhar(PoseStack pilha, SubmitNodeCollector fila, int luz, int camada) {
        var jato = motor();
        jato.avancarParado();
        JetpackLayer.desenhar(jato, jato.matrizes(new Matrix4f(), JatoModelo.COMUM), pilha, fila, luz, camada, null);
    }
}
