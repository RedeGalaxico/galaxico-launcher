package br.com.galaxico.cliente.jetpack;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Malha, animações e partículas de um jetpack em GXJ1. Unidade: 1/16 de bloco, eixos do ModelPart. */
final class JatoModelo {
    static final String[] PLANETAS = {"ignea", "umbra", "aster"};
    static final int APARENCIAS = 10, QUAD = 24;
    static final float[] PELE = {2.3f, 2.3f, 24}, COMUM = {3.1f, 3.1f, 24.4f};
    private static final Map<String, JatoModelo> PRONTOS = new HashMap<>();
    private static Map<String, float[]> medidas;

    static final class Osso { String n; int pai; float[] p; }
    static final class Mov { String t; int o; float[] r, p, eixo; float de, ate = 1, amp0, amp1, hz0, hz1, v0, v1, fase, a; boolean soX; }
    static final class Luz { int o; float hz, min = 1, fase, forca = 1; }
    static final class Bocal { int o, n; float[] p; float w, d, esc = 1; }
    static final class Fogo { int[][] cores; float comp, raio, capa, halo, rasga, vel; int losangos, aneis, helice; boolean prisma; }
    static final class Part { float chama, faisca, brasa, fumaca, cristal, estrela, glifo, poeira; }
    static final class Dados { Osso[] ossos; int[] calor; int alcas; float costas, frente; Mov[] mov; Luz[] luzes; Fogo fogo; Part part; Bocal[] bocais; Unica[] unicas = {}; Emissor[] emissores = {}; }
    /** Partícula exclusiva do Tier 1 e o ponto de onde ela nasce. Medidas em 1/16 de bloco, tempo em ticks. */
    static final class Unica { String nome, de = "bocal"; int quadros = 1; float taxa = .3f, sopro, leque, gravidade, atrito = .92f, gira, balanco, some = 2.2f, alfa = 1, pisca; float[] vida = {16, 26}, tam = {1, .4f}, impulso; float[][] cores = {{255, 255, 255}}; boolean repouso, sorteia, reto, semLuz; Orbita orbita; }
    static final class Orbita { float raio, vel; String eixo = "y"; }
    static final class Emissor { String nome; int o; float[] p, dir = {0, 0, 1}; float raio; }

    final String id;
    final Identifier textura;
    final Dados d;
    final float[][] faces;
    final boolean[] quente;
    final Luz[] luzDoOsso;
    final boolean padrao;

    static JatoModelo de(int planeta, int aparencia) {
        if (planeta < 1 || planeta > PLANETAS.length) return null;
        return PRONTOS.computeIfAbsent(PLANETAS[planeta - 1] + "_" + Math.clamp(aparencia, 1, APARENCIAS), id -> {
            try (var dados = new DataInputStream(new BufferedInputStream(abrir("jetpacks/" + id + ".gxj"), 1 << 16))) {
                return new JatoModelo(id, dados);
            } catch (IOException | RuntimeException erro) {
                throw new IllegalStateException("[Galáxico] jetpack ilegível " + id, erro);
            }
        });
    }

    private static java.io.InputStream abrir(String caminho) throws IOException {
        return Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath("galaxico", caminho));
    }

    /** Costas, peito e ombro da armadura vestida, para a placa encostar e a alça contornar o peito. */
    static float[] medida(String armadura) {
        if (medidas == null) {
            medidas = new HashMap<>();
            try (var texto = new InputStreamReader(abrir("jetpacks/medidas.json"), StandardCharsets.UTF_8)) {
                for (var e : JsonParser.parseReader(texto).getAsJsonObject().entrySet()) {
                    var a = e.getValue().getAsJsonArray();
                    medidas.put(e.getKey(), new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()});
                }
            } catch (IOException erro) { System.err.println("[Galáxico] medidas das armaduras: " + erro); }
        }
        return medidas.getOrDefault(armadura, COMUM);
    }

    static void esquecer() { PRONTOS.clear(); medidas = null; }

    private JatoModelo(String id, DataInputStream e) throws IOException {
        if (!"GXJ1".equals(new String(e.readNBytes(4), StandardCharsets.US_ASCII))) throw new IOException("formato");
        d = new Gson().fromJson(new String(e.readNBytes(e.readInt()), StandardCharsets.UTF_8), Dados.class);
        this.id = id;
        textura = Identifier.fromNamespaceAndPath("galaxico", "textures/jetpacks/" + id + ".png");
        padrao = id.endsWith("_1");
        faces = new float[d.ossos.length][];
        for (int i = 0; i < faces.length; i++) {
            faces[i] = new float[e.readInt() * QUAD];
            for (int k = 0; k < faces[i].length; k++) faces[i][k] = e.readFloat();
        }
        quente = new boolean[faces.length];
        for (int q : d.calor) quente[q] = true;
        luzDoOsso = new Luz[faces.length];
        for (var l : d.luzes) luzDoOsso[l.o] = l;
    }
}
