package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.Opcoes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Partículas dos jetpacks para quem tem o mod. Nascem no bocal desenhado e usam as cores do próprio fogo. */
final class Graos {
    private static final RandomSource SORTE = RandomSource.create();
    private static final int[][] MOSAICO = {{236, 176, 88}, {86, 206, 188}, {240, 226, 204}};

    enum Tipo { CHAMA, FAISCA, BRASA, FUMACA, CRISTAL, ESTRELA, GLIFO, POEIRA }

    private Graos() {}

    private static float s() { return SORTE.nextFloat() * 2 - 1; }

    static void soltar(ClientLevel mundo, Avatar dono, Jato jato) {
        if (!Opcoes.particulasJetpack || jato.forca < .03f && jato.arranque <= 0) return;
        var camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        double longe = dono.distanceToSqr(camera);
        if (longe > 72 * 72) return;
        var ajuste = Minecraft.getInstance().options.particles().get();
        float dose = (ajuste == ParticleStatus.ALL ? 1 : ajuste == ParticleStatus.DECREASED ? .45f : .12f) * (longe > 30 * 30 ? .4f : 1);
        Vec3 deslocamento = jato.deslocamentoEmissao(dono);
        var p = jato.modelo.d.part;
        float f = jato.forca;
        for (int i = 0; i < jato.bocas.length; i++) {
            var b = jato.modelo.d.bocais[i];
            Vec3 de = jato.bocas[i];
            var ao = jato.saidas[i];
            if (de == null) continue;
            de = de.add(deslocamento);
            lancar(mundo, jato, b, de, ao, Tipo.CHAMA, p.chama * 1.6f * f * dose);
            lancar(mundo, jato, b, de, ao, Tipo.FAISCA, p.faisca * f * dose);
            lancar(mundo, jato, b, de, ao, Tipo.BRASA, p.brasa * f * dose);
            lancar(mundo, jato, b, de, ao, Tipo.FUMACA, p.fumaca * (.15f + f * .85f) * dose * .6f);
            lancar(mundo, jato, b, de, ao, Tipo.CRISTAL, p.cristal * f * dose);
            lancar(mundo, jato, b, de, ao, Tipo.ESTRELA, p.estrela * f * dose);
            lancar(mundo, jato, b, de, ao, Tipo.GLIFO, p.glifo * f * dose);
            lancar(mundo, jato, b, de, ao, Tipo.POEIRA, p.poeira * f * dose);
            if (f > .3f && SORTE.nextFloat() < dose * .85f) chao(mundo, dono, jato, b, de, ao);
            float comp = jato.modelo.d.fogo.comp * b.esc * f / 16;
            for (var u : jato.modelo.d.unicas) if (u.de.equals("bocal")) {
                double t = 1 / 16.0 + SORTE.nextFloat() * comp * .6;
                unica(mundo, jato, u, de.add(ao.x * t, ao.y * t, ao.z * t), ao, Math.min(b.w, b.d) / 32, dose);
            }
        }
        for (int i = 0; i < jato.fontes.length; i++) {
            var e = jato.modelo.d.emissores[i];
            for (var u : jato.modelo.d.unicas) if (u.de.equals(e.nome)) unica(mundo, jato, u, jato.fontes[i].add(deslocamento), jato.rumos[i], e.raio / 16, dose);
        }
    }

    private static void unica(ClientLevel mundo, Jato jato, JatoModelo.Unica u, Vec3 de, Vector3f ao, float raio, float dose) {
        float q = u.taxa * (u.repouso ? Math.max(jato.forca, .25f) : jato.forca) * dose;
        int n = (int) q + (SORTE.nextFloat() < q - (int) q ? 1 : 0);
        while (n-- > 0) adicionar(new Exclusivo(mundo, jato, u, de.add(s() * raio, s() * raio, s() * raio), ao));
    }

    /** Fagulhas e fumaça de partida. */
    static void partida(ClientLevel mundo, Avatar dono, Jato jato) {
        if (!Opcoes.particulasJetpack || dono.distanceToSqr(Minecraft.getInstance().gameRenderer.mainCamera().position()) > 48 * 48) return;
        Vec3 deslocamento = jato.deslocamentoEmissao(dono);
        for (int i = 0; i < jato.bocas.length; i++) {
            if (jato.bocas[i] == null) continue;
            Vec3 bocal = jato.bocas[i].add(deslocamento);
            var b = jato.modelo.d.bocais[i];
            float q = jato.modelo.padrao ? .5f : 1;
            lancar(mundo, jato, b, bocal, jato.saidas[i], Tipo.FUMACA, 4 * q);
            lancar(mundo, jato, b, bocal, jato.saidas[i], Tipo.FAISCA, 5 * q);
            if (!jato.modelo.padrao) lancar(mundo, jato, b, bocal, jato.saidas[i], Tipo.ESTRELA, 3);
        }
    }

    private static void lancar(ClientLevel mundo, Jato jato, JatoModelo.Bocal b, Vec3 de, Vector3f ao, Tipo tipo, float quantos) {
        int n = (int) quantos + (SORTE.nextFloat() < quantos - (int) quantos ? 1 : 0);
        float comp = jato.modelo.d.fogo.comp * b.esc * jato.forca / 16, raio = Math.min(b.w, b.d) / 32;
        for (int i = 0; i < n; i++) {
            // parte do meio da chama para não nascer em cima do metal
            float t = switch (tipo) { case FAISCA -> .1f; case FUMACA -> .85f; case CHAMA -> .5f + .4f * SORTE.nextFloat(); default -> .25f + .75f * SORTE.nextFloat(); } * comp + .05f;
            float abre = raio * (tipo == Tipo.POEIRA || tipo == Tipo.ESTRELA ? 1.7f : 1.1f), sopro, leque;
            switch (tipo) {
                case CHAMA -> { sopro = .3f; leque = .025f; }
                case FAISCA -> { sopro = .34f; leque = .13f; }
                case BRASA -> { sopro = .2f; leque = .06f; }
                case FUMACA -> { sopro = .16f; leque = .03f; }
                case CRISTAL -> { sopro = .24f; leque = .05f; }
                case ESTRELA -> { sopro = .1f; leque = .035f; }
                case GLIFO -> { sopro = .2f; leque = .05f; }
                default -> { sopro = .14f; leque = .05f; }
            }
            var v = jato.vel;
            float leva = .35f / 20;
            adicionar(new Grao(mundo, de.x + ao.x * t + s() * abre, de.y + ao.y * t + s() * .03, de.z + ao.z * t + s() * abre,
                ao.x * sopro + v.x * leva + s() * leque, ao.y * sopro + Math.max(-.3f, v.y * leva) + s() * leque, ao.z * sopro + v.z * leva + s() * leque, tipo, jato.modelo, SORTE.nextFloat() < .5f));
        }
    }

    /** Perto do chão o jato bate e se espalha para os lados. */
    private static void chao(ClientLevel mundo, Avatar dono, Jato jato, JatoModelo.Bocal b, Vec3 de, Vector3f ao) {
        double alcance = 3.4;
        var bate = mundo.clip(new ClipContext(de, de.add(ao.x * alcance, ao.y * alcance, ao.z * alcance), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, dono));
        if (bate.getType() == HitResult.Type.MISS) return;
        var em = bate.getLocation();
        float perto = 1 - (float) (em.distanceTo(de) / alcance);
        var p = jato.modelo.d.part;
        int n = 1 + (int) (perto * (jato.modelo.padrao ? 1.5f : 3));
        for (int i = 0; i < n; i++) {
            double g = SORTE.nextFloat() * Math.PI * 2, r = .12 + .16 * perto * SORTE.nextFloat();
            var tipo = i % 3 == 0 ? Tipo.FUMACA : jato.modelo.padrao ? Tipo.CHAMA : p.cristal > 0 ? Tipo.CRISTAL : p.glifo > 0 ? Tipo.GLIFO : p.brasa > 0 ? Tipo.BRASA : Tipo.POEIRA;
            adicionar(new Grao(mundo, em.x + Math.cos(g) * .12, em.y + .06, em.z + Math.sin(g) * .12, Math.cos(g) * r, .012 + .03 * SORTE.nextFloat(), Math.sin(g) * r, tipo, jato.modelo, false));
        }
    }

    private static void adicionar(SingleQuadParticle g) { Minecraft.getInstance().particleEngine.add(g); }

    private static TextureAtlasSprite figura(String nome) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.fromNamespaceAndPath("galaxico", "jato_" + nome));
    }

    /** Partícula exclusiva de um jetpack Tier 1. */
    private static final class Exclusivo extends SingleQuadParticle {
        private final JatoModelo.Unica u;
        private final TextureAtlasSprite[] quadros;
        private final Vector3f ex, ey, ez, v;
        private final float fase, escala, gira, raio;
        private double cx, cy, cz;

        private static TextureAtlasSprite sprite(Jato j, JatoModelo.Unica u, int i) {
            return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.fromNamespaceAndPath("galaxico", "u_" + j.modelo.id + "_" + u.nome + "_" + i));
        }

        Exclusivo(ClientLevel mundo, Jato j, JatoModelo.Unica u, Vec3 de, Vector3f ao) {
            super(mundo, de.x, de.y, de.z, sprite(j, u, 0));
            this.u = u;
            ex = new Vector3f(j.ex); ey = new Vector3f(j.ey); ez = new Vector3f(j.ez);
            quadros = new TextureAtlasSprite[u.quadros];
            for (int i = 0; i < quadros.length; i++) quadros[i] = sprite(j, u, i);
            if (u.sorteia) setSprite(quadros[SORTE.nextInt(quadros.length)]);
            v = new Vector3f(ao).mul(u.sopro).add(s() * u.leque, s() * u.leque, s() * u.leque);
            if (u.impulso != null) v.fma(u.impulso[0], ex).fma(u.impulso[1], ey).fma(u.impulso[2], ez);
            // acompanha parte do movimento do jogador
            v.div(16).fma(.35f / 20, j.vel);
            cx = de.x; cy = de.y; cz = de.z;
            fase = SORTE.nextFloat() * 6.28f;
            escala = (.8f + .4f * SORTE.nextFloat()) / 16;
            gira = u.gira * (SORTE.nextBoolean() ? 1 : -1);
            raio = u.orbita == null ? 0 : u.orbita.raio * (.8f + .4f * SORTE.nextFloat()) / 16;
            lifetime = Math.round(u.vida[0] + (u.vida[1] - u.vida[0]) * SORTE.nextFloat());
            roll = oRoll = u.reto ? 0 : fase;
            hasPhysics = false;
            pintar();
        }

        private void pintar() {
            float k = Math.min(1, (float) age / lifetime), q = Math.min(k, .999f) * (u.cores.length - 1);
            int i = (int) q;
            q -= i;
            var a = u.cores[i];
            var b = u.cores[Math.min(i + 1, u.cores.length - 1)];
            setColor((a[0] + (b[0] - a[0]) * q) / 255, (a[1] + (b[1] - a[1]) * q) / 255, (a[2] + (b[2] - a[2]) * q) / 255);
            setAlpha(Math.min(1, k * 8 + .25f) * Math.min(1, (1 - k) * u.some) * u.alfa);
            if (!u.sorteia) setSprite(quadros[Math.min(quadros.length - 1, (int) (k * quadros.length))]);
        }

        @Override public void tick() {
            xo = x; yo = y; zo = z; oRoll = roll;
            if (age++ >= lifetime) { remove(); return; }
            v.y -= u.gravidade / 16;
            cx += v.x; cy += v.y; cz += v.z;
            v.mul(u.atrito);
            float bal = (float) Math.cos(age * .3 + fase) * u.balanco / 16;
            cx += ex.x * bal; cy += ex.y * bal; cz += ex.z * bal;
            double px = cx, py = cy, pz = cz;
            if (u.orbita != null) {
                float g = fase + age * u.orbita.vel, r = raio * Math.min(1, age / 6f), c = (float) Math.cos(g) * r, d = (float) Math.sin(g) * r;
                var a = u.orbita.eixo.equals("x") ? ey : ex;
                var b = u.orbita.eixo.equals("z") ? ey : ez;
                px += a.x * c + b.x * d; py += a.y * c + b.y * d; pz += a.z * c + b.z * d;
            }
            setPos(px, py, pz);
            if (age == 1 && u.orbita != null) { xo = x; yo = y; zo = z; }
            roll += gira;
            pintar();
        }

        @Override public float getQuadSize(float parcial) {
            float k = Math.clamp((age + parcial) / lifetime, 0, 1);
            return (u.tam[0] + (u.tam[1] - u.tam[0]) * k) * escala * (u.pisca > 0 ? .6f + .4f * (float) Math.abs(Math.sin((age + parcial) * u.pisca + fase)) : 1);
        }
        @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
        @Override protected int getLightCoords(float parcial) { return u.semLuz ? super.getLightCoords(parcial) : LightCoordsUtil.FULL_BRIGHT; }
    }

    private static final class Grao extends SingleQuadParticle {
        private final Tipo tipo;
        private final int[][] cores;
        private final float tamanho, fase, gira;

        Grao(ClientLevel mundo, double x, double y, double z, double vx, double vy, double vz, Tipo tipo, JatoModelo modelo, boolean claro) {
            super(mundo, x, y, z, figura(switch (tipo) {
                case CHAMA, FAISCA -> "quadro"; case BRASA, POEIRA -> "ponto"; case FUMACA -> "fumaca_" + SORTE.nextInt(2);
                case CRISTAL -> "cristal"; case ESTRELA -> "estrela"; case GLIFO -> "glifo_" + SORTE.nextInt(3);
            }));
            this.tipo = tipo;
            xd = vx; yd = vy; zd = vz;
            fase = SORTE.nextFloat() * 6.28f;
            hasPhysics = tipo == Tipo.FAISCA || tipo == Tipo.CHAMA || tipo == Tipo.BRASA;
            float t, g = 0, atrito;
            int vida;
            switch (tipo) {
                case CHAMA -> { t = .05f; vida = 7; atrito = .86f; }
                case FAISCA -> { t = .022f; vida = 14; atrito = .97f; gravity = .75f; }
                case BRASA -> { t = .04f; vida = 22; atrito = .9f; gravity = -.04f; }
                case FUMACA -> { t = .11f; vida = 20; atrito = .88f; gravity = -.05f; }
                case CRISTAL -> { t = .052f; vida = 12; atrito = .9f; g = s() * .35f; }
                case ESTRELA -> { t = .06f; vida = 14; atrito = .82f; }
                case GLIFO -> { t = .065f; vida = 16; atrito = .88f; }
                default -> { t = .032f; vida = 18; atrito = .9f; }
            }
            friction = atrito;
            gira = g;
            tamanho = t * (.75f + .5f * SORTE.nextFloat());
            lifetime = vida + SORTE.nextInt(vida / 2 + 1);
            roll = oRoll = tipo == Tipo.CRISTAL ? fase : tipo == Tipo.FUMACA ? (SORTE.nextInt(4) * 1.5708f) : 0;
            var c = modelo.d.fogo.cores;
            if (tipo == Tipo.GLIFO) { var u = MOSAICO[SORTE.nextInt(MOSAICO.length)]; cores = new int[][]{u, u}; }
            else if (tipo == Tipo.FUMACA) { var u = c[3]; int[] cinza = {(u[0] + 3 * 120) / 4, (u[1] + 3 * 116) / 4, (u[2] + 3 * 116) / 4}; cores = new int[][]{cinza, {70, 68, 70}}; }
            else if (modelo.d.fogo.prisma) { double h = fase; cores = new int[][]{c[0], {(int) (165 + 90 * Math.sin(h)), (int) (185 + 65 * Math.sin(h + 2.1)), 255}}; }
            else cores = claro ? new int[][]{c[0], c[1], c[2]} : new int[][]{c[1], c[2], c[3]};
            pintar(0);
            quadSize = tamanho;
        }

        private void pintar(float k) {
            float q = Math.min(k, .999f) * (cores.length - 1);
            int i = (int) q;
            q -= i;
            var p = cores[i];
            var s = cores[Math.min(i + 1, cores.length - 1)];
            setColor((p[0] + (s[0] - p[0]) * q) / 255, (p[1] + (s[1] - p[1]) * q) / 255, (p[2] + (s[2] - p[2]) * q) / 255);
            setAlpha(tipo == Tipo.FUMACA ? .42f * (1 - k) * Math.min(1, k * 6 + .3f) : tipo == Tipo.CHAMA ? .9f * Math.min(1, (1 - k) * 1.8f) : Math.min(1, (1 - k) * 2.2f));
        }

        @Override public void tick() {
            super.tick();
            if (removed) return;
            pintar((float) age / lifetime);
            oRoll = roll;
            roll += gira;
            switch (tipo) {
                case BRASA, POEIRA -> { xd += Math.cos(age * .35 + fase) * .0045; zd += Math.sin(age * .35 + fase) * .0045; }
                case GLIFO -> { if (age % 5 == 0) { oRoll = roll += 1.5708f; } }
                case FAISCA -> { if (onGround) { yd = .06 + SORTE.nextFloat() * .05; xd *= .6; zd *= .6; onGround = false; } }
                default -> { }
            }
        }

        @Override public float getQuadSize(float parcial) {
            float k = Math.clamp((age + parcial) / lifetime, 0, 1);
            return tamanho * switch (tipo) {
                case CHAMA -> 1.1f - .85f * k;
                case FUMACA -> .7f + 1.7f * k;
                case ESTRELA -> (float) Math.abs(Math.sin(k * Math.PI * 2.5 + fase)) * (1 - k * .5f) + .15f;
                case FAISCA -> (hashPisca() ? 1.35f : .8f) * (1 - .5f * k);
                default -> 1 - .6f * k;
            };
        }

        private boolean hashPisca() { return ((age * 7 + (int) (fase * 10)) & 3) == 0; }
        @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
        @Override protected int getLightCoords(float parcial) { return tipo == Tipo.FUMACA ? super.getLightCoords(parcial) : LightCoordsUtil.FULL_BRIGHT; }
    }
}
