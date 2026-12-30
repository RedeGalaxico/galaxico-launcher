package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.AgulhaCliente;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.InflaterInputStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

/**
 * O limite de voo sobre os spawns, visto só por quem está na nave: uma malha azul na altura mínima, que acende quando a
 * nave chega perto, e a pista de pouso como um poço verde aberto. Os berços livres e ocupados aparecem marcados em qualquer lugar.
 * A área de boss usa a mesma malha, sem pista: o servidor manda a pista fora da grade, e aqui entram as paredes da borda.
 */
public final class LimiteVoo {
    private static final int AZUL = 0x48dbf1, VERDE = 0x5dffa6, OURO = 0xffbe53, CORAL = 0xff6d5c;
    private static final float ALCANCE = 72;

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "voo"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    private record Berco(int x, int y, int z, int giro, boolean ocupado) {}
    private static final class Zona {
        int piso, x, z, celula, largura, fundo; final int[] pista = new int[5]; byte[] h;
        float altura(int i, int j) { return i < 0 || j < 0 || i >= largura || j >= fundo ? 0 : h[j * largura + i] & 255; }
        float borda(double px, double pz) {
            double r = pista[4], a = Math.abs(px - pista[0] - .5) - pista[2] + r, b = Math.abs(pz - pista[1] - .5) - pista[3] + r;
            return (float) (Math.hypot(Math.max(a, 0), Math.max(b, 0)) + Math.min(Math.max(a, b), 0) - r);
        }
        float limite(double px, double pz) {
            double u = (px - x) / celula, v = (pz - z) / celula; if (u < 0 || v < 0 || u > largura - 1 || v > fundo - 1) return 0;
            int i = (int) u, j = (int) v; float a = (float) (u - i), b = (float) (v - j); int i2 = Math.min(i + 1, largura - 1), j2 = Math.min(j + 1, fundo - 1);
            return (altura(i, j) * (1 - a) + altura(i2, j) * a) * (1 - b) + (altura(i, j2) * (1 - a) + altura(i2, j2) * a) * b;
        }
        /** Zona sem pista: o centro dela vem fora da grade. */
        boolean fechada() { return pista[0] < x || pista[0] > x + (largura - 1) * celula || pista[1] < z || pista[1] > z + (fundo - 1) * celula; }
        boolean vale(float y) { return y >= piso - 25 && y > 0; }
    }
    private static Zona zona;
    private static List<Berco> bercos = List.of();
    private static float mostra, mostraB;
    private static long antes;

    private LimiteVoo() {}

    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> receber(d.bruto));
        ClientPlayConnectionEvents.DISCONNECT.register((a, b) -> { zona = null; bercos = List.of(); mostra = mostraB = 0; });
        LevelRenderEvents.COLLECT_SUBMITS.register(LimiteVoo::desenhar);
    }
    private static void receber(byte[] b) {
        try {
            if (b.length == 0 || b[0] == 0) { zona = null; bercos = List.of(); mostra = 0; return; }
            if (b[0] == 1) try (var d = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(b, 1, b.length - 1)))) {
                var z = new Zona(); z.piso = d.readShort(); z.x = d.readInt(); z.z = d.readInt(); z.celula = d.readByte(); z.largura = d.readShort(); z.fundo = d.readShort();
                for (int i = 0; i < 5; i++) z.pista[i] = d.readInt();
                if (z.celula < 1 || z.largura < 2 || z.fundo < 2 || (long) z.largura * z.fundo > 1 << 18) throw new IllegalArgumentException("zona");
                z.h = d.readNBytes(z.largura * z.fundo); if (z.h.length != z.largura * z.fundo) throw new IllegalArgumentException("alturas");
                zona = z; bercos = List.of(); return;
            }
            var d = new DataInputStream(new ByteArrayInputStream(b, 1, b.length - 1)); int n = d.readByte(); var l = new ArrayList<Berco>();
            for (int i = 0; i < n; i++) l.add(new Berco(d.readInt(), d.readShort(), d.readInt(), d.readByte(), d.readBoolean()));
            bercos = l;
        } catch (Exception e) { zona = null; LoggerFactory.getLogger("Galaxico").warn("O limite de voo não pôde ser lido", e); }
    }

    // ---- Desenho -------------------------------------------------------------

    private static float suave(float x) { x = Math.clamp(x, 0f, 1f); return x * x * (3 - 2 * x); }

    private static void desenhar(LevelRenderContext ctx) {
        var mc = Minecraft.getInstance(); var z = zona; long agora = System.nanoTime(); float dt = Math.min(.1f, (agora - antes) / 1e9f); antes = agora;
        if (bercos.isEmpty()) mostraB = 0;
        if (z == null && bercos.isEmpty() || mc.player == null || mc.level == null) return;
        var nave = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)); var olho = ctx.levelState().cameraRenderState.pos;
        // Só aparece no espaço aéreo do spawn e some aos poucos ao se afastar dele.
        float quer = 0;
        if (z != null) {
        double fx = Math.max(Math.max(z.x - nave.x, nave.x - z.x - (z.largura - 1) * z.celula), 0), fz = Math.max(Math.max(z.z - nave.z, nave.z - z.z - (z.fundo - 1) * z.celula), 0);
        quer = Math.hypot(fx, fz) < 40 && nave.y < z.piso + 210 ? 1 : 0;
        }
        mostra += (quer - mostra) * Math.min(1, dt * 3); mostraB += ((bercos.isEmpty() ? 0 : 1) - mostraB) * Math.min(1, dt * 3);
        if (mostra < .01f && mostraB < .01f) return;
        float t = System.currentTimeMillis() % 3600000 / 1000f;
        // De dentro da cabine, desenhar antes do vidro (ordem 2): ele grava a profundidade e esconderia tudo o que está lá fora.
        int ordem = mc.options.getCameraType().isFirstPerson() ? 1 : 2;
        ctx.submitNodeCollector().order(ordem).submitCustomGeometry(ctx.poseStack(), RenderTypes.entityTranslucent(AgulhaCliente.WHITE), (pose, out) -> {
            var p = new Pena(out, pose.pose(), olho.x, olho.y, olho.z);
            if (z != null && mostra >= .01f) { malha(p, z, nave.x, nave.y, nave.z, t); if (z.fechada()) cortina(p, z, nave.x, nave.z, t); else pista(p, z, nave.y, t); } for (var b : bercos) berco(p, b, t);
        });
    }

    /** Linhas de uma célula entre os nós; a altura é a mesma conta que o servidor faz. */
    private static void malha(Pena p, Zona z, double nx, double ny, double nz, float t) {
        int c = z.celula, n = (int) (ALCANCE / c) + 1, ci = (int) Math.round((nx - z.x) / c), cj = (int) Math.round((nz - z.z) / c);
        float perto = z.vale(z.limite(nx, nz)) && z.borda(nx, nz) > 0 ? (float) (ny - z.limite(nx, nz)) : 60;
        float forte = .30f + .70f * suave(1 - (perto - 3) / 45);
        int cor = MapaMissoes.misturar(AZUL, OURO, suave(1 - (perto - 1) / 9)) & 0xffffff;
        for (int j = Math.max(0, cj - n); j <= Math.min(z.fundo - 1, cj + n); j++) for (int i = Math.max(0, ci - n); i <= Math.min(z.largura - 1, ci + n); i++) {
            double x = z.x + i * c, w = z.z + j * c; float y = z.altura(i, j);
            float d = (float) Math.hypot(x - nx, w - nz); if (!z.vale(y) || d > ALCANCE || z.borda(x, w) < 0) continue;
            float a = mostra * forte * suave((ALCANCE - d) / 34);
            // Uma onda sai de baixo da nave e percorre a malha.
            float onda = Math.max(0, 1 - Math.abs(d - t * 26 % 90) / 7) * .6f;
            boolean grossa = (i & 3) == 0, grossaJ = (j & 3) == 0;
            float y1 = z.altura(i + 1, j), y2 = z.altura(i, j + 1);
            boolean dir = z.vale(y1) && z.borda(x + c, w) >= 0, baixo = z.vale(y2) && z.borda(x, w + c) >= 0;
            if (dir) p.linha(x, y, w, x + c, y1, w, grossaJ ? .09f : .045f, cor, a * ((grossaJ ? .62f : .26f) + onda));
            if (baixo) p.linha(x, y, w, x, y2, w + c, grossa ? .09f : .045f, cor, a * ((grossa ? .62f : .26f) + onda));
            // Vidro tênue: dá corpo ao limite sem esconder a cidade.
            float y3 = z.altura(i + 1, j + 1);
            if (dir && baixo && z.vale(y3) && z.borda(x + c, w + c) >= 0) p.quadro(x, y, w, x + c, y1, w, x + c, y3, w + c, x, y2, w + c, cor, a * (.055f + onda * .12f), a * (.055f + onda * .12f));
        }
    }

    /** Paredes da área de boss, do limite até o chão, visíveis só no trecho perto da nave. */
    private static void cortina(Pena p, Zona z, double nx, double nz, float t) {
        double x1 = z.x, z1 = z.z, x2 = z.x + (z.largura - 1) * z.celula, z2 = z.z + (z.fundo - 1) * z.celula;
        parede(p, z, x1, z1, x2, z1, nx, nz, t); parede(p, z, x2, z1, x2, z2, nx, nz, t); parede(p, z, x2, z2, x1, z2, nx, nz, t); parede(p, z, x1, z2, x1, z1, nx, nz, t);
    }
    private static void parede(Pena p, Zona z, double ax, double az, double bx, double bz, double nx, double nz, float t) {
        double lado = Math.hypot(bx - ax, bz - az), ux = (bx - ax) / lado, uz = (bz - az) / lado; int n = (int) (lado / 8); float chao = z.piso - 8;
        for (int i = 0; i < n; i++) {
            double sx = ax + ux * i * 8, sz = az + uz * i * 8, ex = sx + ux * 8, ez = sz + uz * 8;
            float d = (float) Math.hypot((sx + ex) / 2 - nx, (sz + ez) / 2 - nz); if (d > ALCANCE) continue;
            float a = mostra * suave((ALCANCE - d) / 40), topo = z.limite(sx, sz); if (!z.vale(topo)) continue;
            int cor = MapaMissoes.misturar(AZUL, OURO, suave(1 - (d - 8) / 20)) & 0xffffff;
            p.linha(sx, topo, sz, ex, topo, ez, .16f, cor, a * .9f); p.linha(sx, topo, sz, sx, chao, sz, .07f, cor, a * .4f);
            p.quadro(sx, topo, sz, ex, topo, ez, ex, chao, ez, sx, chao, sz, cor, a * .16f, a * .05f);
            for (int k = 0; k < 2; k++) { float q = (t * .12f + k * .5f) % 1, y = chao + q * (topo - chao); p.linha(sx, y, sz, ex, y, ez, .07f, cor, a * .45f * suave(q * 5) * suave((1 - q) * 5)); }
        }
    }

    /** Ponto do contorno da pista (retângulo arredondado), com k de 0 a 1. */
    private static double[] contorno(Zona z, double k) {
        double r = z.pista[4], a = z.pista[2] - r, b = z.pista[3] - r, q = Math.PI * r / 2, total = 4 * (a + b + q), s = (k % 1 + 1) % 1 * total, cx = z.pista[0] + .5, cz = z.pista[1] + .5;
        double[] lados = {2 * b, 2 * a, 2 * b, 2 * a};
        for (int i = 0; i < 4; i++) {
            double sx = i == 0 || i == 3 ? 1 : -1, sz = i < 2 ? 1 : -1;
            if (s < lados[i]) return switch (i) { case 0 -> new double[] {cx + a + r, cz - b + s}; case 1 -> new double[] {cx + a - s, cz + b + r}; case 2 -> new double[] {cx - a - r, cz + b - s}; default -> new double[] {cx - a + s, cz - b - r}; };
            s -= lados[i];
            if (s < q) { double g = s / r + i * Math.PI / 2; return new double[] {cx + sx * a + Math.cos(g) * r, cz + sz * b + Math.sin(g) * r}; }
            s -= q;
        }
        return new double[] {cx + a + r, cz - b};
    }

    /** O poço verde: parede aberta do limite até o chão, com setas descendo. */
    private static void pista(Pena p, Zona z, double ny, float t) {
        int n = 96; float chao = z.piso + 1.2f; double[] a = contorno(z, 0); float ya = topo(z, a);
        for (int i = 0; i < n; i++) {
            double[] b = contorno(z, (i + 1) / (double) n); float yb = topo(z, b);
            p.linha(a[0], ya, a[1], b[0], yb, b[1], .16f, VERDE, mostra * .95f);
            p.linha(a[0], chao, a[1], b[0], chao, b[1], .10f, VERDE, mostra * .7f);
            p.quadro(a[0], ya, a[1], b[0], yb, b[1], b[0], chao, b[1], a[0], chao, a[1], VERDE, mostra * .20f, mostra * .02f);
            if (i % 8 == 0) {
                // Três setas por coluna, sempre descendo.
                double[] e = contorno(z, (i - .9) / n), f = contorno(z, (i + .9) / n); float alto = ya - chao - 3;
                for (int k = 0; k < 3; k++) {
                    float q = (t * .28f + k / 3f) % 1, y = ya - q * alto, v = mostra * suave(q * 6) * suave((1 - q) * 5) * .9f;
                    p.linha(e[0], y, e[1], a[0], y - 1.6f, a[1], .13f, VERDE, v); p.linha(a[0], y - 1.6f, a[1], f[0], y, f[1], .13f, VERDE, v);
                }
            }
            a = b; ya = yb;
        }
    }
    private static float topo(Zona z, double[] a) { return Math.max(z.piso + 10, z.limite(a[0], a[1])); }

    private static void berco(Pena p, Berco b, float t) {
        int cor = b.ocupado ? CORAL : VERDE; double x = b.x + .5, w = b.z + .5; float y = b.y + .15f, a = mostraB * (b.ocupado ? .55f : .75f + .2f * (float) Math.sin(t * 3)), l = 8.2f, c = 3.2f;
        // Cantos da plataforma e uma coluna de luz no centro; vermelho quando já tem nave.
        if (b.giro >= 4) {
            // Pátio dos spawns: contorno do hexágono; com giro ímpar a colmeia vira 90 graus.
            boolean vira = b.giro % 2 == 1; float[] hx = {0, 7.7f, 7.7f, 0, -7.7f, -7.7f}, hz = {-9, -4.5f, 4.5f, 9, 4.5f, -4.5f};
            for (int s = 0; s < 6; s++) { int q = (s + 1) % 6; double x1 = vira ? hz[s] : hx[s], z1 = vira ? hx[s] : hz[s], x2 = vira ? hz[q] : hx[q], z2 = vira ? hx[q] : hz[q]; p.linha(x + x1, y, w + z1, x + x2, y, w + z2, .14f, cor, a); }
        } else for (int s = 0; s < 4; s++) { int sx = s % 2 * 2 - 1, sz = s / 2 * 2 - 1; p.linha(x + sx * l, y, w + sz * l, x + sx * (l - c), y, w + sz * l, .14f, cor, a); p.linha(x + sx * l, y, w + sz * l, x + sx * l, y, w + sz * (l - c), .14f, cor, a); }
        if (b.ocupado) return;
        for (int k = 0; k < 2; k++) { float q = (t * .5f + k * .5f) % 1, r = 5.5f * (1 - q) + 1; anel(p, x, y + q * .2f, w, r, cor, a * suave(q * 4) * suave((1 - q) * 4)); }
        float alto = 16; p.quadro(x - .22, y, w, x + .22, y, w, x + .22, y + alto, w, x - .22, y + alto, w, cor, a * .5f, 0); p.quadro(x, y, w - .22, x, y, w + .22, x, y + alto, w + .22, x, y + alto, w - .22, cor, a * .5f, 0);
    }
    private static void anel(Pena p, double x, float y, double z, float r, int cor, float a) {
        for (int i = 0; i < 24; i++) { double g = i * Math.PI / 12, h = g + Math.PI / 12; p.linha(x + Math.cos(g) * r, y, z + Math.sin(g) * r, x + Math.cos(h) * r, y, z + Math.sin(h) * r, .08f, cor, a); }
    }

    /** Traços virados para a câmera, em coordenadas do mundo. */
    private static final class Pena {
        final VertexConsumer out; final Matrix4f m; final double ox, oy, oz; final Vector3f a = new Vector3f(), b = new Vector3f(), n = new Vector3f(), v = new Vector3f();
        Pena(VertexConsumer out, Matrix4f m, double ox, double oy, double oz) { this.out = out; this.m = m; this.ox = ox; this.oy = oy; this.oz = oz; }
        private void ponto(Vector3f q, int cor) { out.addVertex(q.x, q.y, q.z, cor, .5f, .5f, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_BRIGHT, 0, .92f, .392f); }
        private static int tom(int cor, float a) { return Math.round(Math.clamp(a, 0f, 1f) * 255) << 24 | cor & 0xffffff; }
        void linha(double x1, double y1, double z1, double x2, double y2, double z2, float larga, int cor, float alfa) {
            if (alfa < .012f) return;
            m.transformPosition(a.set((float) (x1 - ox), (float) (y1 - oy), (float) (z1 - oz))); m.transformPosition(b.set((float) (x2 - ox), (float) (y2 - oy), (float) (z2 - oz)));
            n.set(b).sub(a).cross(v.set(a).add(b)); if (n.lengthSquared() < 1e-9f) return;
            // De longe o traço engorda para não sumir entre os pixels.
            n.normalize(Math.max(larga, v.length() * .00045f)); int c = tom(cor, alfa);
            v.set(a).add(n); ponto(v, c); v.set(a).sub(n); ponto(v, c); v.set(b).sub(n); ponto(v, c); v.set(b).add(n); ponto(v, c);
        }
        void quadro(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int cor, float cima, float baixo) {
            if (cima < .008f && baixo < .008f) return;
            int c = tom(cor, cima), d = tom(cor, baixo);
            canto(x1, y1, z1, c); canto(x2, y2, z2, c); canto(x3, y3, z3, d); canto(x4, y4, z4, d);
        }
        private void canto(double x, double y, double z, int cor) { m.transformPosition(v.set((float) (x - ox), (float) (y - oy), (float) (z - oz))); ponto(v, cor); }
    }
}
