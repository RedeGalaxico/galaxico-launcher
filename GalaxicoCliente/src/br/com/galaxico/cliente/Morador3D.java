package br.com.galaxico.cliente;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Moradores de corpo inteiro no /diario, desenhados na hora a partir das malhas de {@link Diario3D}. A leitura do arquivo sai da linha do jogo. */
final class Morador3D {
    private static final int LARGO = 560, ALTO = 420, MINI = 80;
    private static final float TOPO = 50, PES = -141;

    /** Triângulos e texturas de um modelo, sem nada da placa de vídeo. */
    private static final class Malha {
        final float[] v; final byte[] mat; final int[][] tex; final int[] larg; final float giro; float pes = Float.MAX_VALUE, topo = -Float.MAX_VALUE;
        Malha(String id) throws IOException {
            try (var in = new DataInputStream(new BufferedInputStream(Objects.requireNonNull(Morador3D.class.getResourceAsStream("/assets/galaxico/diario3d/" + id + ".mesh")), 1 << 16))) {
                int n = in.readInt(); giro = in.readFloat(); in.readFloat(); int t = in.readInt();
                tex = new int[t][]; larg = new int[t];
                for (int i = 0; i < t; i++) try (var img = NativeImage.read(new ByteArrayInputStream(in.readNBytes(in.readInt())))) {
                    larg[i] = img.getWidth(); tex[i] = new int[img.getWidth() * img.getHeight()];
                    for (int j = 0; j < tex[i].length; j++) tex[i][j] = img.getPixel(j % larg[i], j / larg[i]);
                }
                v = new float[n * 15]; mat = new byte[n];
                for (int j = 0; j < n; j++) { mat[j] = in.readByte(); for (int k = 0; k < 15; k++) v[j * 15 + k] = in.readFloat(); }
                for (int j = 1; j < v.length; j += 5) { pes = Math.min(pes, v[j]); topo = Math.max(topo, v[j]); }
            }
        }
        /** Projeção sem perspectiva. A altura y0 fica no meio do quadro. */
        int[] quadro(int w, int h, float ang, float escala, float y0) {
            var out = new int[w * h]; var z = new float[w * h]; Arrays.fill(z, Float.POSITIVE_INFINITY);
            float c = (float) Math.cos(giro + ang), s = (float) Math.sin(giro + ang); var p = new float[15];
            for (int i = 0; i < mat.length; i++) {
                for (int k = 0; k < 15; k += 5) {
                    int j = i * 15 + k; float a = v[j], d = v[j + 2];
                    p[k] = w * .5f - escala * (c * a + s * d); p[k + 1] = h * .5f - escala * (v[j + 1] - y0); p[k + 2] = escala * (-s * a + c * d);
                    p[k + 3] = v[j + 3]; p[k + 4] = v[j + 4];
                }
                triangulo(out, z, w, h, p, mat[i] & 255);
            }
            return out;
        }
        private void triangulo(int[] out, float[] z, int W, int H, float[] p, int m) {
            float ax = p[5] - p[0], ay = p[6] - p[1], bx = p[10] - p[0], by = p[11] - p[1], det = ax * by - ay * bx;
            if (Math.abs(det) < .001f) return;
            int l = Math.max(0, (int) Math.min(p[0], Math.min(p[5], p[10]))), r = Math.min(W - 1, (int) Math.max(p[0], Math.max(p[5], p[10])));
            int cima = Math.max(0, (int) Math.min(p[1], Math.min(p[6], p[11]))), baixo = Math.min(H - 1, (int) Math.max(p[1], Math.max(p[6], p[11])));
            if (l > r || cima > baixo) return;
            var t = tex[m]; int tw = larg[m], th = t.length / tw;
            float az = p[7] - p[2], bz = p[12] - p[2], nx = ay * bz - az * by, ny = az * bx - ax * bz;
            float luz = .73f + .35f * Math.max(0, (float) ((.42 * nx - .72 * ny + .55 * det) * Math.signum(det) / Math.sqrt(nx * nx + ny * ny + det * det)));
            for (int y = cima; y <= baixo; y++) for (int x = l; x <= r; x++) {
                float dx = x + .5f - p[0], dy = y + .5f - p[1], u = (dx * by - dy * bx) / det, q = (dy * ax - dx * ay) / det, a = 1 - u - q;
                if (a < -.00001f || u < -.00001f || q < -.00001f) continue;
                float d = a * p[2] + u * p[7] + q * p[12]; int j = y * W + x;
                if (d >= z[j]) continue;
                int tx = Math.clamp((int) ((a * p[3] + u * p[8] + q * p[13]) * tw), 0, tw - 1), ty = Math.clamp((int) ((a * p[4] + u * p[9] + q * p[14]) * th), 0, th - 1), cor = t[ty * tw + tx];
                if (cor >>> 24 < 16) continue;
                z[j] = d;
                out[j] = cor & 0xff000000 | Math.min(255, (int) ((cor >> 16 & 255) * luz)) << 16 | Math.min(255, (int) ((cor >> 8 & 255) * luz)) << 8 | Math.min(255, (int) ((cor & 255) * luz));
            }
        }
    }

    // ---- Uma tela aberta por vez ----

    private record Pronto(Malha malha, int[] mini) { }
    private final Map<String, CompletableFuture<Pronto>> lendo = new HashMap<>();
    private final Map<String, Identifier> minis = new HashMap<>();
    private final Identifier grande = Identifier.parse("galaxico:diario/morador");
    private DynamicTexture tela;
    private String atual = "";
    private Malha malha;
    private long entrou, ultimo;
    float arraste, zoom = 1;

    private CompletableFuture<Pronto> ler(String id, boolean mini) {
        return CompletableFuture.supplyAsync(() -> {
            try { var m = new Malha(id); return new Pronto(mini ? null : m, mini ? m.quadro(MINI, MINI, 0, 1.02f, 12) : null); }
            catch (Exception e) { org.slf4j.LoggerFactory.getLogger("Galaxico").warn("Morador sem modelo: " + id, e); return new Pronto(null, null); }
        });
    }
    private static void copiar(int[] px, int w, int h, DynamicTexture t) {
        var img = t.getPixels(); for (int i = 0; i < px.length; i++) img.setPixel(i % w, i / w, px[i]); t.upload();
    }

    /** Rosto pequeno para a lista. Fora do cache, lê um por vez e devolve false enquanto não chega. */
    boolean rosto(GuiGraphicsExtractor g, String id, int x, int y, int lado, int cor) {
        var t = minis.get(id);
        if (t == null) {
            var f = lendo.get("mini/" + id);
            if (f == null) { if (lendo.values().stream().noneMatch(q -> !q.isDone())) lendo.put("mini/" + id, ler(id, true)); return false; }
            if (!f.isDone() || f.join().mini == null) return false;
            t = Identifier.parse("galaxico:diario/rosto/" + id);
            var d = new DynamicTexture("Morador " + id, MINI, MINI, true); copiar(f.join().mini, MINI, MINI, d);
            Minecraft.getInstance().getTextureManager().register(t, d); minis.put(id, t); lendo.put("mini/" + id, CompletableFuture.completedFuture(new Pronto(null, new int[0])));
        }
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0f, 0f, lado, lado, MINI, MINI, MINI, MINI, cor);
        return true;
    }

    /** Corpo inteiro. Entra girando, balança de leve e obedece ao arraste do mouse. */
    boolean corpo(GuiGraphicsExtractor g, String id, int x, int y, int w, int h, int cor) {
        long agora = System.nanoTime();
        if (!id.equals(atual)) { atual = id; malha = null; arraste = 0; zoom = 1; ultimo = 0; lendo.keySet().removeIf(k -> k.startsWith("corpo/")); lendo.put("corpo/" + id, ler(id, false)); }
        if (malha == null) {
            var f = lendo.get("corpo/" + id);
            if (f == null || !f.isDone() || f.join().malha == null) return false;
            malha = f.join().malha; entrou = agora; lendo.remove("corpo/" + id);
        }
        if (tela == null) { tela = new DynamicTexture("Morador do Diário", LARGO, ALTO, true); Minecraft.getInstance().getTextureManager().register(grande, tela); }
        if (agora - ultimo > 33_000_000L) {
            float e = Math.clamp((agora - entrou) / 6.5e8f, 0f, 1f), falta = (1 - e) * (1 - e) * (1 - e);
            float escala = (ALTO - 24) / (TOPO - PES) * zoom, meio = zoom <= 1 ? (TOPO + PES) / 2 : (TOPO + PES) / 2 + (12 - (TOPO + PES) / 2) * Math.min(1, (zoom - 1) / 1.2f);
            copiar(malha.quadro(LARGO, ALTO, arraste + falta * 3.1f + (float) (.12 * Math.sin(agora / 1.55e9)), escala * (1 - falta * .15f), meio), LARGO, ALTO, tela);
            ultimo = agora;
        }
        float k = h / (float) ALTO; int lw = Math.round(LARGO * k), lh = Math.round(ALTO * k);
        g.blit(RenderPipelines.GUI_TEXTURED, grande, x + (w - lw) / 2, y + (h - lh) / 2, 0f, 0f, lw, lh, LARGO, ALTO, LARGO, ALTO, cor);
        return true;
    }

    void soltar() {
        var tm = Minecraft.getInstance().getTextureManager();
        minis.values().forEach(tm::release); minis.clear(); lendo.clear();
        if (tela != null) { tm.release(grande); tela = null; }
        malha = null; atual = "";
    }
}
