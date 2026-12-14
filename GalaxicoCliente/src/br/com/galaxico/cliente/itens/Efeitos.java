package br.com.galaxico.cliente.itens;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Efeitos dos .gxi: partículas, rastro, anel, brilho (no Desenhista), feixe, trajetória e mira. Só visual. */
final class Efeitos {
    private static final RandomSource SORTE = RandomSource.create();
    private static final Identifier BRANCO = Identifier.fromNamespaceAndPath("galaxico", "textures/efeitos/branco.png");
    private static final Vector3f V = new Vector3f();
    private static final double[] PONTOS = new double[3 * 80];
    private static java.lang.reflect.Method irisSombra;
    private static Object iris;
    private static boolean irisProcurado;

    private Efeitos() {}

    private static float s() { return SORTE.nextFloat() * 2 - 1; }

    /** Pausa no passe de sombra do Iris: ali a pilha não está no espaço da câmera. */
    static boolean sombra() {
        if (!irisProcurado) {
            irisProcurado = true;
            try {
                var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                iris = api.getMethod("getInstance").invoke(null);
                irisSombra = api.getMethod("isRenderingShadowPass");
            } catch (Throwable ausente) { irisSombra = null; }
        }
        if (irisSombra == null) return false;
        try { return (boolean) irisSombra.invoke(iris); } catch (Throwable e) { return false; }
    }

    /** Quantas partículas cabem agora, seguindo o ajuste de partículas do jogo. */
    private static int vagas() {
        var ajuste = Minecraft.getInstance().options.particles().get();
        int teto = ajuste == ParticleStatus.ALL ? 600 : ajuste == ParticleStatus.DECREASED ? 220 : 50;
        return Math.max(0, teto - Faisca.vivas);
    }

    private static float dose() {
        var ajuste = Minecraft.getInstance().options.particles().get();
        return ajuste == ParticleStatus.ALL ? 1 : ajuste == ParticleStatus.DECREASED ? .45f : .15f;
    }

    // ------------------------------------------------------------------ posições

    /** Guarda a posição no mundo de cada locator no desenho deste quadro e solta o rastro entre o quadro anterior e este. */
    static void registrar(Instancia inst, Matrix4f pose, boolean primeira) {
        if (sombra()) return;
        var g = inst.g;
        int n = g.locNome.length;
        if (n == 0) return;
        var cam = Minecraft.getInstance().gameRenderer.mainCamera();
        var cp = cam.position();
        long agora = System.nanoTime();
        inst.locAntesValido = inst.locValido && agora - inst.locQuando < 150_000_000L;
        System.arraycopy(inst.locMundo, 0, inst.locAntes, 0, inst.locMundo.length);
        for (int i = 0; i < n; i++) {
            Desenhista.locator(g, inst.ossos, pose, i, V);
            if (primeira) cam.rotation().transform(V);
            inst.locMundo[i * 3] = cp.x + V.x;
            inst.locMundo[i * 3 + 1] = cp.y + V.y;
            inst.locMundo[i * 3 + 2] = cp.z + V.z;
        }
        inst.locValido = true;
        inst.locQuando = agora;
        if (!inst.locAntesValido || !Itens3D.efeitosLigados()) return;
        var mundo = Minecraft.getInstance().level;
        if (mundo == null || Minecraft.getInstance().isPaused()) return;
        for (int i = 0; i < g.fx.length; i++) {
            var f = g.fx[i];
            if (f.tipo != Gxi.TipoFx.TRAIL || !inst.fxAtivo[i] || f.ancora < 0) continue;
            int a = f.ancora * 3;
            if (f.ancora2 >= 0) { // faixa entre dois locators, com degradê de color para color2
                int b = f.ancora2 * 3, k = Math.min(10, vagas());
                for (int j = 0; j < k; j++) {
                    double t = (j + SORTE.nextFloat()) / Math.max(1, k);
                    int cor = mistura(f.cor, f.cor2, (float) t);
                    Minecraft.getInstance().particleEngine.add(new Faisca(mundo, inst.locMundo[a] + (inst.locMundo[b] - inst.locMundo[a]) * t,
                        inst.locMundo[a + 1] + (inst.locMundo[b + 1] - inst.locMundo[a + 1]) * t, inst.locMundo[a + 2] + (inst.locMundo[b + 2] - inst.locMundo[a + 2]) * t,
                        0, 0, 0, cor, cor, f.largura * .5f, 0, (int) f.vida[0], 0, 1, f.brilha, false));
                }
                continue;
            }
            double dx = inst.locMundo[a] - inst.locAntes[a], dy = inst.locMundo[a + 1] - inst.locAntes[a + 1], dz = inst.locMundo[a + 2] - inst.locAntes[a + 2];
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 1e-3 || d > 6) continue;
            float passo = Math.max(.03f, f.largura * .35f) / dose();
            int k = Math.min((int) (d / passo) + 1, Math.min(24, vagas()));
            for (int j = 0; j < k; j++) {
                double t = (j + SORTE.nextFloat()) / k;
                Minecraft.getInstance().particleEngine.add(new Faisca(mundo, inst.locAntes[a] + dx * t, inst.locAntes[a + 1] + dy * t, inst.locAntes[a + 2] + dz * t,
                    0, 0, 0, f.cor, f.cor2, f.largura * .5f, 0, (int) f.vida[0], 0, 1, f.brilha, false));
            }
        }
    }

    private static int mistura(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s < 32; s += 8) {
            int x = (a >>> s) & 255, y = (b >>> s) & 255;
            r |= Math.round(x + (y - x) * t) << s;
        }
        return r;
    }

    private static Vec3 ponto(Instancia inst, int loc) {
        if (loc >= 0 && inst.locValido && System.nanoTime() - inst.locQuando < 500_000_000L)
            return new Vec3(inst.locMundo[loc * 3], inst.locMundo[loc * 3 + 1], inst.locMundo[loc * 3 + 2]);
        var mundo = Minecraft.getInstance().level;
        Entity e = mundo == null ? null : mundo.getEntity(inst.entidade);
        if (e == null) return null;
        if (loc == -2) return e.position();
        return e instanceof LivingEntity v ? v.getEyePosition().add(0, -.4, 0) : e.position();
    }

    // ------------------------------------------------------------------ disparos

    /** Efeito de uma vez (entrada de estado ou evento fx:). */
    static void disparar(Instancia inst, int i) {
        if (i < 0 || i >= inst.g.fx.length || !Itens3D.efeitosLigados()) return;
        var f = inst.g.fx[i];
        switch (f.tipo) {
            case GLOW -> inst.glowT[i] = 0;
            case PARTICLES -> particulas(inst, f, f.quantos[0] + SORTE.nextFloat() * (f.quantos[1] - f.quantos[0]));
            case RING -> anel(inst, f);
            default -> { }
        }
    }

    static void evento(Instancia inst, String acao) {
        if (acao.startsWith("fx:")) disparar(inst, inst.g.fxIndice(acao.substring(3)));
        else if (acao.startsWith("sound:")) {
            var mundo = Minecraft.getInstance().level;
            var em = ponto(inst, -1);
            var id = Identifier.tryParse(acao.substring(6));
            if (mundo != null && em != null && id != null)
                mundo.playLocalSound(em.x, em.y, em.z, SoundEvent.createVariableRangeEvent(id), SoundSource.PLAYERS, .8f, 1, false);
        }
    }

    private static void particulas(Instancia inst, Gxi.Fx f, float quantos) {
        var mundo = Minecraft.getInstance().level;
        var em = ponto(inst, f.ancora);
        if (mundo == null || em == null) return;
        var cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        float longe = em.distanceToSqr(cam) > 32 * 32 ? .4f : 1;
        float q = quantos * dose() * longe;
        int n = Math.min(Math.min(inst.g.limiteFx, vagas()), (int) q + (SORTE.nextFloat() < q - (int) q ? 1 : 0));
        for (int k = 0; k < n; k++) {
            V.set(s(), s(), s());
            if (V.lengthSquared() > 1e-4f) V.normalize(f.velocidade * (.5f + .5f * SORTE.nextFloat()));
            float t = f.tamanho[0] + SORTE.nextFloat() * (f.tamanho[1] - f.tamanho[0]);
            int vida = (int) (f.vida[0] + SORTE.nextFloat() * (f.vida[1] - f.vida[0]));
            Minecraft.getInstance().particleEngine.add(new Faisca(mundo, em.x + s() * f.espalha, em.y + s() * f.espalha, em.z + s() * f.espalha,
                V.x, V.y, V.z, f.cor, f.cor2, t, t, vida, f.gravidade, Math.clamp(f.arrasto, 0, 1), f.brilha, false));
        }
    }

    private static void anel(Instancia inst, Gxi.Fx f) {
        var mundo = Minecraft.getInstance().level;
        var em = ponto(inst, f.ancora);
        if (mundo == null || em == null || vagas() <= 0) return;
        Minecraft.getInstance().particleEngine.add(new Faisca(mundo, em.x, em.y, em.z, 0, 0, 0, f.cor, f.cor2,
            Math.max(.02f, f.raio[0]), f.raio[1], (int) f.vida[0], 0, 1, f.brilha, true));
    }

    /** Efeitos contínuos por tique (partículas e anéis com during) e limpeza das instâncias. */
    static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        if (mc.player.tickCount % 40 == 0) Itens3D.varrer();
        if (mc.isPaused() || !Itens3D.efeitosLigados()) return;
        long agora = System.nanoTime();
        for (var inst : Itens3D.instancias()) {
            if (inst.g == null || agora - inst.visto > 200_000_000L) continue;
            var fx = inst.g.fx;
            for (int i = 0; i < fx.length; i++) {
                if (!inst.fxAtivo[i]) continue;
                var f = fx[i];
                if (f.tipo == Gxi.TipoFx.PARTICLES) particulas(inst, f, f.taxa >= 0 ? f.taxa : Math.max(1, f.quantos[1] / 4));
                else if (f.tipo == Gxi.TipoFx.RING && SORTE.nextFloat() < (f.taxa >= 0 ? f.taxa : .1f)) anel(inst, f);
            }
        }
    }

    // ------------------------------------------------------------------ balística (previsão do plugin)

    /** Simula o projétil do atirador; devolve quantos pontos foram gravados em PONTOS (o último é o impacto, se houve). */
    // O índice 0 indica contato, o 1 distingue o mob. O HUD e os efeitos consultam o mesmo caminho do jogo.
    static int simular(LivingEntity atirador, Gxi.Fx f, float parcial, boolean[] acertou) {
        String p = f.projetil == null ? "arrow" : f.projetil;
        float tiques = atirador.isUsingItem() ? atirador.getTicksUsingItem(parcial) : 0;
        double vel, grav = .05, arrasto = .99, agua = .6;
        int impulso = 0;
        boolean herda = true;
        switch (p) {
            case "parallax" -> {
                float puxa = tiques / 20, forca = Math.min(1, (puxa * puxa + puxa * 2) / 3);
                if (forca < .1f) return 0;
                vel = 3.9 * forca;
                impulso = Math.round(10 * forca);
            }
            case "crossbow" -> { vel = 3.15; herda = false; }
            case "trident", "spear" -> { vel = 2.5 * (atirador.isInWater() ? 1.28 : 1); agua = .99; }
            case "snowball" -> { vel = 1.5; grav = .03; }
            case "custom" -> vel = 1.5;
            default -> {
                float puxa = tiques / 20, forca = Math.min(1, (puxa * puxa + puxa * 2) / 3);
                if (forca < .1f) return 0;
                vel = 3 * forca;
            }
        }
        if (f.projVel > 0 && (p.equals("custom") || f.tipo == Gxi.TipoFx.TRAJECTORY && f.projVel > 1)) vel = f.projVel;
        if (f.projGrav >= 0 && p.equals("custom")) grav = f.projGrav;
        if (f.projArrasto >= 0 && p.equals("custom")) arrasto = f.projArrasto;
        if (f.impulso >= 0) impulso = f.impulso;
        var olho = atirador.getEyePosition(parcial);
        var dir = atirador.getViewVector(parcial);
        var mov = atirador.getDeltaMovement();
        double x = olho.x, y = olho.y - .1, z = olho.z;
        double vx = dir.x * vel + (herda ? mov.x : 0), vy = dir.y * vel + (herda && !atirador.onGround() ? mov.y : 0), vz = dir.z * vel + (herda ? mov.z : 0);
        var mundo = atirador.level();
        int n = 0;
        double maximo = f.alcance * f.alcance;
        acertou[0] = false;
        if(acertou.length>1)acertou[1]=false;
        boolean entidades=p.equals("arrow")||p.equals("crossbow");
        PONTOS[n++] = x; PONTOS[n++] = y; PONTOS[n++] = z;
        for (int t = 0; t < 72 && n < PONTOS.length; t++) {
            var de = new Vec3(x, y, z);
            var ate = new Vec3(x + vx, y + vy, z + vz);
            var bate = mundo.clip(new ClipContext(de, ate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, atirador));
            boolean bloco=bate.getType()!=HitResult.Type.MISS;
            Vec3 em=bloco?bate.getLocation():ate;
            Entity contato=null;
            if(entidades){
                var area=new net.minecraft.world.phys.AABB(de,em).inflate(.31);
                for(var e:mundo.getEntities(atirador,area,a->a instanceof LivingEntity&&a.isAlive()&&!a.isSpectator()&&a.isPickable())){
                    if(e.isPassengerOfSameVehicle(atirador))continue;
                    var caixa=e.getBoundingBox().inflate(.3);
                    var onde=caixa.contains(de)?de:caixa.clip(de,em).orElse(null);
                    if(onde==null||onde.distanceToSqr(de)>=em.distanceToSqr(de))continue;
                    if(bloco&&e.getBoundingBox().clip(de,em).isEmpty()&&!e.getBoundingBox().contains(em))continue;
                    em=onde;
                    contato=e;
                }
            }
            if(bloco||contato!=null){
                if(acertou.length>1)acertou[1]=contato instanceof net.minecraft.world.entity.Mob;
                PONTOS[n++] = em.x; PONTOS[n++] = em.y; PONTOS[n++] = em.z;
                acertou[0] = em.distanceToSqr(olho) <= maximo;
                return acertou[0] ? n / 3 : n / 3 - 1;
            }
            x += vx; y += vy; z += vz;
            if ((x - olho.x) * (x - olho.x) + (y - olho.y) * (y - olho.y) + (z - olho.z) * (z - olho.z) > maximo) break;
            PONTOS[n++] = x; PONTOS[n++] = y; PONTOS[n++] = z;
            boolean molhado = mundo.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
            double k = molhado ? agua : arrasto;
            vx *= k; vy *= k; vz *= k;
            if (t >= impulso) vy -= grav;
        }
        return n / 3;
    }

    // ------------------------------------------------------------------ mundo: feixe e trajetória

    // Durante a saída da mão, o modelo anterior ainda é desenhado por alguns quadros.
    // A mira com distância acompanha o item selecionado, nunca essa imagem de transição.
    static boolean indicadorAtivo(Minecraft mc,Instancia inst,Gxi.Fx fx){
        if(mc.player==null||inst.entidade!=mc.player.getId())return false;
        String id=inst.g.id;
        if("arco_oficina".equals(id)||"crossbow_oficina".equals(id))return false;
        boolean tecnologico="arco_de_paralaxe".equals(id)||"besta_inducao".equals(id);
        if(!tecnologico)return !"parallax".equals(fx.estilo)&&!"arrow".equals(fx.projetil)&&!"crossbow".equals(fx.projetil);
        var jogador=mc.player;
        if(jogador.isUsingItem()){
            if(inst.maoPrincipal!=(jogador.getUsedItemHand()==net.minecraft.world.InteractionHand.MAIN_HAND))return false;
        }else if(!inst.maoPrincipal&&!jogador.getMainHandItem().isEmpty())return false;
        var pilha=inst.maoPrincipal?jogador.getMainHandItem():jogador.getOffhandItem();
        return inst.g.id.equals(Itens3D.idModelo(pilha));
    }

    static void coletar(LevelRenderContext ctx) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !Itens3D.efeitosLigados()) return;
        long agora = System.nanoTime();
        var cam = ctx.levelState().cameraRenderState.pos;
        float parcial = Itens3D.parcial();
        for (var inst : Itens3D.instancias()) {
            if (inst.g == null || agora - inst.visto > 200_000_000L) continue;
            var fx = inst.g.fx;
            for (int i = 0; i < fx.length; i++) {
                if (!inst.fxAtivo[i]) continue;
                var f = fx[i];
                if (f.tipo != Gxi.TipoFx.BEAM && f.tipo != Gxi.TipoFx.TRAJECTORY) continue;
                if (!(mc.level.getEntity(inst.entidade) instanceof LivingEntity dono)) continue;
                if (f.tipo == Gxi.TipoFx.BEAM) feixe(ctx, cam, inst, f, dono, parcial);
                else if (dono == mc.player && indicadorAtivo(mc,inst,f)) trajetoria(ctx, cam, f, dono, parcial);
            }
        }
    }

    private static void feixe(LevelRenderContext ctx, Vec3 cam, Instancia inst, Gxi.Fx f, LivingEntity dono, float parcial) {
        var de = ponto(inst, f.ancora);
        if (de == null) return;
        var olho = dono.getEyePosition(parcial);
        Vec3 ate;
        int alvo = f.ancora2 >= 0 ? f.ancora2 : -1;
        if (alvo >= 0) ate = ponto(inst, alvo);
        else {
            var fim = olho.add(dono.getViewVector(parcial).scale(f.alcance));
            var bate = dono.level().clip(new ClipContext(olho, fim, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, dono));
            ate = bate.getType() == HitResult.Type.MISS ? fim : bate.getLocation();
        }
        if (ate == null) return;
        float pulso = .85f + .15f * (float) Math.sin(System.nanoTime() / 9e7);
        float largura = f.largura * pulso;
        int cor = f.cor;
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.eyes(BRANCO), (pose, saida) ->
            faixa(saida, pose.pose(), de.subtract(cam), ate.subtract(cam), largura, cor));
    }

    private static void trajetoria(LevelRenderContext ctx, Vec3 cam, Gxi.Fx f, LivingEntity dono, float parcial) {
        var acertou = new boolean[2];
        int n = simular(dono, f, parcial, acertou);
        if (n < 2) return;
        var pts = java.util.Arrays.copyOf(PONTOS, n * 3);
        int cor = f.cor;
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.eyes(BRANCO), (pose, saida) -> {
            // pontilhado: um ponto a cada tique, menor perto do olho
            for (int i = 1; i < n; i++) {
                double x = pts[i * 3] - cam.x, y = pts[i * 3 + 1] - cam.y, z = pts[i * 3 + 2] - cam.z;
                double d = Math.sqrt(x * x + y * y + z * z);
                float t = (float) Math.min(.25, .012 + d * .004);
                if (i == n - 1 && acertou[0]) t *= 3.2f;
                ponto(saida, pose.pose(), (float) x, (float) y, (float) z, t, i == n - 1 && acertou[0] ? cor : (cor & 0x00FFFFFF) | 0xB0000000);
            }
        });
    }

    private static void faixa(VertexConsumer o, Matrix4f m, Vec3 a, Vec3 b, float largura, int cor) {
        var eixo = new Vector3f((float) (b.x - a.x), (float) (b.y - a.y), (float) (b.z - a.z));
        var meio = new Vector3f((float) (a.x + b.x) / 2, (float) (a.y + b.y) / 2, (float) (a.z + b.z) / 2);
        var lado = new Vector3f(eixo).cross(meio);
        if (lado.lengthSquared() < 1e-8f) return;
        lado.normalize(largura / 2);
        quad(o, m, (float) a.x - lado.x, (float) a.y - lado.y, (float) a.z - lado.z, (float) a.x + lado.x, (float) a.y + lado.y, (float) a.z + lado.z,
            (float) b.x + lado.x, (float) b.y + lado.y, (float) b.z + lado.z, (float) b.x - lado.x, (float) b.y - lado.y, (float) b.z - lado.z, cor);
    }

    private static void ponto(VertexConsumer o, Matrix4f m, float x, float y, float z, float t, int cor) {
        var cam = Minecraft.getInstance().gameRenderer.mainCamera();
        var l = cam.leftVector();
        var u = cam.upVector();
        float lx = l.x() * t, ly = l.y() * t, lz = l.z() * t, ux = u.x() * t, uy = u.y() * t, uz = u.z() * t;
        quad(o, m, x - lx - ux, y - ly - uy, z - lz - uz, x + lx - ux, y + ly - uy, z + lz - uz,
            x + lx + ux, y + ly + uy, z + lz + uz, x - lx + ux, y - ly + uy, z - lz + uz, cor);
    }

    private static void quad(VertexConsumer o, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, int cor) {
        vertice(o, m, ax, ay, az, 0, 0, cor);
        vertice(o, m, bx, by, bz, 0, 1, cor);
        vertice(o, m, cx, cy, cz, 1, 1, cor);
        vertice(o, m, dx, dy, dz, 1, 0, cor);
    }

    private static void vertice(VertexConsumer o, Matrix4f m, float x, float y, float z, float u, float v, int cor) {
        var p = m.transformPosition(x, y, z, new Vector3f());
        o.addVertex(p.x, p.y, p.z, cor, u, v, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_BRIGHT, 0, 1, 0);
    }

    // ------------------------------------------------------------------ HUD: mira

    static void hud(GuiGraphicsExtractor g, DeltaTracker tempo) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !Itens3D.efeitosLigados()) return;
        long agora = System.nanoTime();
        float parcial = tempo.getGameTimeDeltaPartialTick(false);
        for (var inst : Itens3D.instancias()) {
            if (inst.g == null || inst.entidade != mc.player.getId() || agora - inst.visto > 200_000_000L) continue;
            var fx = inst.g.fx;
            for (int i = 0; i < fx.length; i++) {
                if (inst.fxAtivo[i] && fx[i].tipo == Gxi.TipoFx.RETICLE && indicadorAtivo(mc,inst,fx[i])) { mira(g, mc, fx[i], parcial); return; }
            }
        }
    }

    // A forma identifica um mob mesmo sem distinguir as cores. A legenda fica do lado livre.
    private static void painel(GuiGraphicsExtractor g,Minecraft mc,int x,int y,boolean mob,int cor,float d,boolean esquerda){
        int r=mob?7:5+Math.min(3,(int)(d/24));
        for(int sombra=1;sombra>=0;sombra--){
            int tinta=sombra==0?cor:0xAE141824;
            if(mob){
                for(int i=-r;i<=r;i++){
                    int dy=r-Math.abs(i);
                    for(int j:new int[]{-1,1}){
                        int cy=y+j*dy;
                        g.fill(x+i-sombra,cy-sombra,x+i+1+sombra,cy+1+sombra,tinta);
                    }
                }
            }else{
                for(int dx:new int[]{-1,1})for(int dy:new int[]{-1,1}){
                    int a=x+r*dx,b=y+r*dy;
                    g.fill(a-2*(dx>0?1:0)-sombra,b-sombra,a+1+2*(dx<0?1:0)+sombra,b+1+sombra,tinta);
                    g.fill(a-sombra,b-2*(dy>0?1:0)-sombra,a+1+sombra,b+1+2*(dy<0?1:0)+sombra,tinta);
                }
            }
            g.fill(x-sombra,y-sombra,x+sombra+1,y+sombra+1,tinta);
        }
        String texto=Math.round(d)+" m";
        int tam=mc.font.width(texto);
        boolean esq=esquerda?x-r-5>tam:x+tam+r+5>g.guiWidth();
        int a=esq?x-r-4-tam:x+r+5;
        g.fill(a-2,y-6,a+tam+2,y+5,0x99101620);
        g.text(mc.font,texto,a,y-4,cor,true);
    }

    private static void mira(GuiGraphicsExtractor g, Minecraft mc, Gxi.Fx f, float parcial) {
        var p = mc.player;
        Vec3 alvo = null;
        boolean mob=false;
        boolean indicador="arrow".equals(f.projetil)||"crossbow".equals(f.projetil);
        if(indicador&&mc.options.getCameraType()==net.minecraft.client.CameraType.THIRD_PERSON_FRONT)return;
        var oficial=indicador?Marcador.atual(mc):null;
        if(oficial!=null){
            alvo=oficial.position();
            mob=Marcador.vivo;
        }else if (f.projetil != null) {
            var acertou = new boolean[2];
            int n = simular(p, f, parcial, acertou);
            mob=acertou[1];
            if(indicador&&(n<2||!acertou[0]))return;
            if (n > 0 && acertou[0]) alvo = new Vec3(PONTOS[(n - 1) * 3], PONTOS[(n - 1) * 3 + 1], PONTOS[(n - 1) * 3 + 2]);
        } else {
            var olho = p.getEyePosition(parcial);
            var bate = mc.level.clip(new ClipContext(olho, olho.add(p.getViewVector(parcial).scale(f.alcance)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
            if (bate.getType() != HitResult.Type.MISS) alvo = bate.getLocation();
        }
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        int cor = f.cor | 0xFF000000;
        float dist = -1;
        if (alvo != null) {
            var cam = mc.gameRenderer.mainCamera();
            var rel = alvo.subtract(cam.position());
            var clip = cam.getViewRotationProjectionMatrix(new Matrix4f()).transform(new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1));
            if(indicador&&clip.w<=0)return;
            if (clip.w > 0) {
                cx = Math.round((clip.x / clip.w * .5f + .5f) * w);
                cy = Math.round((1 - (clip.y / clip.w * .5f + .5f)) * h);
            }
            dist = (float) alvo.distanceTo(p.getEyePosition(parcial));
        }
        if(indicador){
            if(cx<0||cy<0||cx>=w||cy>=h)return;
            painel(g,mc,cx,cy,mob,mob?f.cor2|0xFF000000:cor,dist,"arrow".equals(f.projetil));
            return;
        }
        switch (f.estilo) {
            case "dot" -> g.fill(cx - 1, cy - 1, cx + 1, cy + 1, cor);
            case "circle" -> {
                for (int a = 0; a < 16; a++) {
                    double r = a * Math.PI / 8;
                    int x = cx + (int) Math.round(Math.cos(r) * 5), y = cy + (int) Math.round(Math.sin(r) * 5);
                    g.fill(x, y, x + 1, y + 1, cor);
                }
            }
            case "parallax" -> {
                // colchetes nos quatro cantos; abrem com a distância, como a mira do servidor
                int r = alvo == null ? 9 : 5 + Math.min(6, (int) (dist / 24));
                int c = 3;
                g.fill(cx - r, cy - r, cx - r + c, cy - r + 1, cor); g.fill(cx - r, cy - r, cx - r + 1, cy - r + c, cor);
                g.fill(cx + r - c + 1, cy - r, cx + r + 1, cy - r + 1, cor); g.fill(cx + r, cy - r, cx + r + 1, cy - r + c, cor);
                g.fill(cx - r, cy + r, cx - r + c, cy + r + 1, cor); g.fill(cx - r, cy + r - c + 1, cx - r + 1, cy + r + 1, cor);
                g.fill(cx + r - c + 1, cy + r, cx + r + 1, cy + r + 1, cor); g.fill(cx + r, cy + r - c + 1, cx + r + 1, cy + r + 1, cor);
                g.fill(cx, cy, cx + 1, cy + 1, cor);
                g.text(mc.font, alvo == null ? "—" : String.format(java.util.Locale.ROOT, "%.0f m", dist), cx + r + 4, cy - 4, cor, true);
            }
            default -> {
                g.fill(cx - 4, cy, cx + 5, cy + 1, cor);
                g.fill(cx, cy - 4, cx + 1, cy + 5, cor);
            }
        }
    }
}
