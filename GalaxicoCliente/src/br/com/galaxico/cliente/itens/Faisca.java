package br.com.galaxico.cliente.itens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

/** Partícula dos efeitos dos itens: ponto colorido que esmaece de color para color2; com raio, vira anel que cresce. */
final class Faisca extends SingleQuadParticle {
    static int vivas;
    private final int c1, c2;
    private final float t0, t1;
    private final boolean brilha, anel;

    Faisca(ClientLevel mundo, double x, double y, double z, double vx, double vy, double vz, int c1, int c2,
           float t0, float t1, int vida, float gravidade, float arrasto, boolean brilha, boolean anel) {
        super(mundo, x, y, z, figura(anel ? "gx_anel" : "gx_brilho"));
        xd = vx; yd = vy; zd = vz;
        this.c1 = c1;
        this.c2 = c2;
        this.t0 = t0;
        this.t1 = t1;
        this.brilha = brilha;
        this.anel = anel;
        gravity = gravidade;
        friction = arrasto;
        hasPhysics = false;
        lifetime = Math.max(1, vida);
        quadSize = t0;
        pintar(0);
        vivas++;
    }

    private static net.minecraft.client.renderer.texture.TextureAtlasSprite figura(String nome) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.fromNamespaceAndPath("galaxico", nome));
    }

    private void pintar(float k) {
        float r = ((c1 >> 16) & 255) + ((((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * k);
        float g = ((c1 >> 8) & 255) + ((((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * k);
        float b = (c1 & 255) + (((c2 & 255) - (c1 & 255)) * k);
        setColor(r / 255, g / 255, b / 255);
        float a = ((c1 >>> 24) & 255) / 255f;
        setAlpha((a <= 0 ? 1 : a) * Math.min(1, (1 - k) * 2.2f));
    }

    @Override public void tick() {
        super.tick();
        if (!removed) pintar((float) age / lifetime);
    }

    @Override public void remove() {
        if (!removed) vivas = Math.max(0, vivas - 1);
        super.remove();
    }

    @Override public float getQuadSize(float parcial) {
        float k = Math.clamp((age + parcial) / lifetime, 0, 1);
        return anel ? t0 + (t1 - t0) * (1 - (1 - k) * (1 - k)) : t0 * (1 - .5f * k);
    }

    @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
    @Override protected int getLightCoords(float parcial) { return brilha ? LightCoordsUtil.FULL_BRIGHT : super.getLightCoords(parcial); }
}
