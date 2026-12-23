package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.Vestido;
import br.com.galaxico.cliente.jetpack.JetpackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.client.model.HumanoidModel;

import java.util.HashMap;
import java.util.Map;

/** Movimento de um avatar: guarda fase do passo, pesos de cada estado e o balanço dos tecidos entre um quadro e outro. */
public final class Animador {
    private static final Map<Integer, Animador> TODOS = new HashMap<>();
    private static final int D = 0, E = 1;

    private final Pose pose = new Pose(), alvo = new Pose(), outra = new Pose();
    private final Tecidos[] panos = new Tecidos[4];
    private long visto, antes;
    private boolean novo = true;
    /** Blocos entre os pés e o chão, e velocidade do toque no chão deste quadro (partículas das armaduras). */
    private double altura;
    private float batida;
    private boolean noChao = true;
    private float vf, vr, vy, fasePasso, giroPernas, corpoAntes, giroCorpo;
    private final float[] yawPe = new float[2];
    private float yawCorpo, inicioPe, torcao, olharAntes, olharParado, pGira, passoGiro, ergueGiro;
    private int peDaVez;
    private boolean girando;
    private boolean re;
    private float pAnda, pCorre, pAgacha, pAr, pQueda, pNada, pAgua, pRasteja, pEscala, pSenta, pVoa, pGuarda, pSoco, pVanilla;
    private float forca = 1, apoioAndar = .47f, apoioCorrer = .33f, ladoSalto = 1, subidaSalto, subidaAntes;
    private float imovel, seco = 9, noAr, quedaMax, mola, molaVel, faseSubida, faseNado, faseQueda, tempo;
    private final VooEstimado estimativa = new VooEstimado();
    private final java.util.UUID jogador;
    private float folgaJato;
    private boolean pulou, noSalto, jatoSustenta, guiaDireita = true, socoDireito = true;
    private float golpeAntes;
    /** Por braço: tem item, o item é bloco e o braço segue a pose do mod (0 durante golpe e uso). */
    private final float[] pSeg = new float[2], pBloco = new float[2], pSolto = {1, 1};

    private Animador(Avatar avatar) { jogador = avatar.getUUID(); }

    public static void registrarVoo() { VoosVisiveis.registrar(); }

    public static void limpar() { TODOS.clear(); VoosVisiveis.limpar(); }

    public static void varrer() {
        long agora = System.nanoTime();
        TODOS.values().removeIf(a -> agora - a.visto > 4_000_000_000L);
    }

    private static void trocarMao(Avatar avatar, AvatarRenderState estado, boolean principal) {
        var transicao=principal?br.com.galaxico.cliente.itens.Troca.principal:br.com.galaxico.cliente.itens.Troca.outra;
        var mostrado=transicao.apresentar(avatar,principal?avatar.getMainHandItem():avatar.getOffhandItem());
        if(!transicao.saida)return;
        boolean dir=principal==(estado.mainArm==net.minecraft.world.entity.HumanoidArm.RIGHT);
        if(dir)estado.rightHandItemStack=mostrado;else estado.leftHandItemStack=mostrado;
        var mao=dir?estado.rightHandItemState:estado.leftHandItemState;
        net.minecraft.client.Minecraft.getInstance().getItemModelResolver().updateForLiving(mao,mostrado,
            dir?net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND:net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND,avatar);
    }

    private static void recolher(float[] bracos,int k,float t){
        if(t<=.001f)return;
        float lado=k==0?1:-1;
        if(bracos[k]<.01f){
            bracos[k]=t;bracos[k+1]=13;bracos[k+2]=0;bracos[k+3]=lado*10;
        }else{
            bracos[k+1]+=(13-bracos[k+1])*t;
            bracos[k+2]*=1-t;
            bracos[k+3]+=(lado*10-bracos[k+3])*t;
        }
    }

    public static void extrair(Avatar avatar, AvatarRenderState estado, float parcial) {
        var vestido = (Vestido) estado;
        if(Opcoes.itens3d&&(br.com.galaxico.cliente.itens.Itens3D.ferramenta(estado.getMainHandItemStack())
                || br.com.galaxico.cliente.itens.Troca.posePropria(estado.getMainHandItemStack())))
            estado.swingAnimation=0;
        // pose de braços dos itens 3D na mão (os itens foram extraídos antes, nesta mesma chamada)
        var bracos = vestido.galaxico$bracos();
        var mc=net.minecraft.client.Minecraft.getInstance();
        boolean proprio=avatar==mc.player;
        if(proprio&&!mc.options.getCameraType().isFirstPerson()){
            trocarMao(avatar,estado,true);
            trocarMao(avatar,estado,false);
        }
        br.com.galaxico.cliente.itens.Itens3D.bracos(avatar.getId(), estado.mainArm, bracos);
        if (!Opcoes.animacoes && !Opcoes.tecidos && !Opcoes.primeiraPessoa) { vestido.galaxico$pose(null); return; }
        if(proprio){
            int k=br.com.galaxico.cliente.itens.Troca.arco(estado.getMainHandItemStack())||estado.mainArm==net.minecraft.world.entity.HumanoidArm.LEFT?4:0;
            recolher(bracos,k,br.com.galaxico.cliente.itens.Troca.principal.baixa);
            recolher(bracos,4-k,br.com.galaxico.cliente.itens.Troca.outra.baixa);
        }
        if(br.com.galaxico.cliente.itens.Itens3D.ocupaOutra(avatar.getId(),avatar.getMainHandItem()))
            (estado.mainArm==net.minecraft.world.entity.HumanoidArm.RIGHT?estado.leftHandItemState:estado.rightHandItemState).clear();
        var a = TODOS.get(avatar.getId());
        if (a == null || !a.jogador.equals(avatar.getUUID())) {
            a = new Animador(avatar);
            TODOS.put(avatar.getId(), a);
        }
        a.avancar(avatar, estado);
        var copia = new Pose().copiar(a.pose);
        copia.v[Pose.GIRO] += bracos[8];
        if (!Opcoes.animacoes) copia.peso = 0;
        vestido.galaxico$pose(copia);
        for (int i = 0; i < 4; i++) {
            Modelo modelo = vestido.galaxico$pecas()[i];
            if (modelo == null || !modelo.movel && (!Opcoes.tecidos || modelo.tecidos.length == 0)) { a.panos[i] = null; continue; }
            if (modelo.movel) for (var outro : a.panos) if (outro != null && outro.modelo == modelo) { a.panos[i] = outro; break; }
            if (a.panos[i] == null || a.panos[i].modelo != modelo) a.panos[i] = new Tecidos(modelo, i);
            if (Opcoes.tecidos) vestido.galaxico$panos()[i] = a.panos[i].valores();
            vestido.galaxico$moveis()[i] = a.panos[i].movel;
        }
    }

    private static float suave(float x) { x = Math.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
    private static float sen(double x) { return (float) Math.sin(x); }
    private static float cos(double x) { return (float) Math.cos(x); }
    private static float onda(float fase) { return cos(fase * 2 * Math.PI); }

    /** Descida do quadril numa pose parada: a sola mais baixa encosta no chão. */
    private static float assento(Pose p) {
        return 12 - Math.max(alcance(p, D), alcance(p, E));
    }

    private static float alcance(Pose p, int l) {
        return Esqueleto.alcance(p.v[Pose.PERNA + l * 4], p.v[Pose.PERNA + l * 4 + 3], p.v[Pose.SOLA + l], p.v[Pose.PONTA + l]);
    }

    // perna no passo atual: andar e correr misturados, com a amplitude da velocidade
    private float coxa(float g) { return mix(Ciclo.ANDAR.coxa(g, apoioAndar) * forca, Ciclo.CORRER.coxa(g, apoioCorrer), pCorre); }
    private float joelho(float g) { return mix(Ciclo.ANDAR.joelho(g, apoioAndar) * Math.min(1, forca), Ciclo.CORRER.joelho(g, apoioCorrer), pCorre); }
    private float sola(float g) { return mix(Ciclo.ANDAR.sola(g, apoioAndar), Ciclo.CORRER.sola(g, apoioCorrer), pCorre); }

    /** Onde está a sola na fase g, em pixels à frente do quadril. */
    private float pisada(float g, boolean furtivo) {
        float a = Ciclo.FURTIVO.apoio;
        return furtivo ? Esqueleto.avanco(Ciclo.FURTIVO.coxa(g, a), Ciclo.FURTIVO.joelho(g, a), Ciclo.FURTIVO.sola(g, a), 0)
            : Esqueleto.avanco(coxa(g), joelho(g), sola(g), 0);
    }

    /** Voltas por segundo para o pé apoiado recuar junto com o chão, sem deslizar. */
    private float ritmo(float rapidez, float tamanho) {
        boolean furtivo = pAgacha > .5f;
        float apoio = furtivo ? Ciclo.FURTIVO.apoio : mix(apoioAndar, apoioCorrer, pCorre);
        float media = Math.max(4, (pisada(0, furtivo) - pisada(apoio, furtivo)) / apoio), g = fasePasso % .5f, ajuste = 1;
        if (g < apoio - .02f) ajuste = Math.clamp(media / Math.max(1, (pisada(g, furtivo) - pisada(g + .02f, furtivo)) / .02f), .72f, 1.38f);
        return Math.min(rapidez / (media * Ciclo.METRO * tamanho), 3.1f) * ajuste;
    }

    /** Três chaves de um salto: impulso, ápice e chegada ao chão. */
    public static float salto(float u, float impulso, float apice, float chegada) {
        // parábola pelas três chaves: o membro não para no meio do salto
        return impulso + u * (4 * apice - 3 * impulso - chegada) + u * u * (2 * impulso - 4 * apice + 2 * chegada);
    }

    private boolean vooLivre(Avatar av, boolean livre) {
        if (av == Minecraft.getInstance().player && av instanceof Player p) return livre && p.getAbilities().flying;
        if (!(av instanceof net.minecraft.client.player.RemotePlayer remoto)) return false;
        if (!livre || VoosVisiveis.sincronizado()) {
            estimativa.limpar();
            return livre && VoosVisiveis.contem(jogador);
        }
        if (av.onClimbable() || av.isInLava() || remoto.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)
                || remoto.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) {
            estimativa.limpar();
            return false;
        }
        return estimativa.atualizar(av.tickCount, av.getY())
            && av.level().noCollision(av, av.getBoundingBox().move(0, -.08, 0));
    }

    private static double ateChao(Avatar av) {
        var pes = av.position();
        var toque = av.level().clip(new net.minecraft.world.level.ClipContext(pes, pes.add(0, -48, 0),
            net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, av));
        return toque.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 48 : pes.y - toque.getLocation().y;
    }

    void mover(br.com.galaxico.cliente.armadura.movel.Movel movel, float dt, float relogio, float corrida, float flutua, float inercia, float descida, float pouso) {
        movel.mover(dt, tempo, relogio, corrida, flutua, inercia, descida, pouso, vf, vr, vy, giroCorpo, fasePasso, pAnda, pCorre, pAr, noAr, pose.v, altura, noChao, batida);
    }

    private void avancar(Avatar av, AvatarRenderState s) {
        long agora = System.nanoTime();
        float dt = Math.clamp((agora - antes) / 1e9f, 0, .1f);
        if (Minecraft.getInstance().isPaused()) dt = 0;
        antes = visto = agora;
        if (novo) dt = 0;
        mirar(av, s, dt);

        // velocidade no referencial do corpo (blocos por segundo)
        double mx = (av.getX() - av.xo) * 20, my = (av.getY() - av.yo) * 20, mz = (av.getZ() - av.zo) * 20;
        if (s.isPassenger || mx * mx + my * my + mz * mz > 90 * 90) mx = my = mz = 0;
        float yaw = (float) Math.toRadians(s.bodyRot);
        float frente = (float) (-sen(yaw) * mx + cos(yaw) * mz), direita = (float) (-cos(yaw) * mx - sen(yaw) * mz);
        float k = novo ? 1 : 1 - (float) Math.exp(-14 * dt);
        vf += (frente - vf) * k;
        vr += (direita - vr) * k;
        vy += ((float) my - vy) * (novo ? 1 : 1 - (float) Math.exp(-22 * dt));
        float dGiro = net.minecraft.util.Mth.wrapDegrees(s.bodyRot - corpoAntes);
        corpoAntes = s.bodyRot;
        if (dt > 0) giroCorpo += (Math.clamp(dGiro / dt, -500, 500) - giroCorpo) * (1 - (float) Math.exp(-10 * dt));
        float rapidez = (float) Math.hypot(vf, vr);
        tempo += dt;

        // estados
        // NPCs e manequins nem sempre avisam que estão no chão: parado de verdade no ar por um tempo conta como chão
        imovel = Math.abs(my) < .02 && rapidez < .1f ? imovel + dt : 0;
        boolean chao = av.onGround() || imovel > .35f || novo && Math.abs(my) < .02, sentado = s.isPassenger;
        var jato = JetpackClient.visual(av.getUUID());
        // na superfície a água vai e volta a cada onda: segura o estado por um instante
        seco = s.isInWater ? 0 : seco + dt;
        boolean molhado = seco < .45f && (s.isInWater || !av.onGround());
        // com jetpack, só é voo enquanto o motor empurra; a folga evita trocar de pose a cada toque no pulo
        if (jato != null && jato.sustenta()) folgaJato = .35f; else folgaJato -= dt;
        jatoSustenta = !av.onGround() && folgaJato > 0;
        boolean livre = !av.onGround() && !sentado && !molhado && !s.isFallFlying && s.swimAmount <= 0
            && !s.isSpectator && !s.isAutoSpinAttack && s.deathTime <= 0 && !av.isSleeping();
        boolean voando = vooLivre(av, livre) || livre && jato != null && jatoSustenta;
        boolean escalando = av.onClimbable() && !av.onGround() && !voando && !sentado;
        boolean deitado = s.swimAmount > 0;
        boolean agua = molhado && !deitado && !av.onGround() && !sentado && !voando;
        boolean solto = !chao && !sentado && !escalando && !agua && !voando && !deitado && !s.isFallFlying;
        if (solto || voando) noAr += dt; else noAr = 0;
        if (solto) quedaMax = Math.max(quedaMax, -vy);
        // descer degrau ou laje não é queda: só conta pulo de verdade ou tempo maior no ar
        pulou = solto && (pulou || my > 5);
        boolean saltou = solto && (pulou || noAr > .34f);
        noChao = chao || sentado;
        batida = noChao && dt > 0 ? quedaMax : 0;
        altura = noChao ? 0 : ateChao(av);
        if (!solto) {
            if (chao && quedaMax > 6.8f) molaVel += Math.min((quedaMax - 5) * 13, 105) * (1 - .55f * suave(rapidez / 4)); // correndo, o passo seguinte absorve
            quedaMax = 0;
        }
        for (int i = 0; i < 4; i++) { // mola do pouso, em passos curtos para não depender do FPS
            float h = dt / 4;
            molaVel += (-260 * mola - 24 * molaVel) * h;
            mola = Math.clamp(mola + molaVel * h, -.6f, 6);
        }

        pAnda = ir(pAnda, suave(rapidez / .8f), 12, dt);
        pCorre = ir(pCorre, av.isSprinting() && !re ? suave((rapidez - 2.5f) / 1.5f) : 0, 8, dt);
        pAgacha = ir(pAgacha, s.isCrouching ? 1 : 0, 14, dt);
        // quem empurra é o pé que está no chão; a outra perna guia o salto. Ao pousar, o passo continua da perna que chegou.
        // com FPS baixo o toque no chão entre dois pulos pode não aparecer: voltar a subir depois de cair já é outro pulo
        boolean emendou = saltou && noSalto && my > 5 && subidaAntes < -1;
        subidaAntes = (float) my;
        if (emendou) guiaDireita = !guiaDireita; else if (saltou && !noSalto) guiaDireita = fasePasso >= .5f;
        if (!saltou && noSalto && chao && rapidez > 1) fasePasso = guiaDireita == re ? .5f : 0;
        noSalto = saltou;
        ladoSalto = novo ? (guiaDireita ? 1 : 0) : Math.clamp(ladoSalto + (guiaDireita ? dt : -dt) / .16f, 0, 1);
        subidaSalto = ir(subidaSalto, saltou ? Math.clamp((8 - vy) / 16, 0, 1) : subidaSalto, 20, dt);
        pAr = novo ? (saltou ? 1 : 0) : Math.clamp(pAr + (saltou ? dt / (pulou ? .13f : .24f) : -dt / .15f), 0, 1);
        pQueda = ir(pQueda, saltou ? suave((-vy - 9.5f) / 6) : 0, 6, dt);
        pNada = ir(pNada, deitado && molhado ? 1 : 0, 9, dt);
        pRasteja = ir(pRasteja, deitado && !molhado ? 1 : 0, 10, dt);
        pAgua = ir(pAgua, agua ? 1 : 0, 8, dt);
        pEscala = ir(pEscala, escalando ? 1 : 0, 12, dt);
        pSenta = ir(pSenta, sentado ? 1 : 0, 16, dt);
        pVoa = ir(pVoa, voando ? 1 : 0, 7, dt);
        boolean original = s.isFallFlying || s.isAutoSpinAttack || s.deathTime > 0 || s.bedOrientation != null
            || av.isSleeping() || s.isSpectator || s.isBaby;
        pVanilla = novo ? (original ? 1 : 0) : ir(pVanilla, original ? 1 : 0, 12, dt);

        // direção das pernas: de lado elas giram; de costas o ciclo roda ao contrário
        if (rapidez > .35f) {
            float rumo = (float) Math.toDegrees(Math.atan2(vr, vf));
            if (Math.abs(rumo) > 105) re = true; else if (Math.abs(rumo) < 80) re = false;
            float gira = re ? net.minecraft.util.Mth.wrapDegrees(rumo + 180) : rumo;
            giroPernas = ir(giroPernas, Math.clamp(gira, -60, 60), 12, dt);
        } else giroPernas = ir(giroPernas, 0, 8, dt);
        // passos menores em velocidade baixa; em velocidade alta o pé fica menos tempo no chão
        forca = Math.clamp(.3f + .175f * rapidez, .4f, 1.1f);
        apoioAndar = mix(.47f, .4f, suave((rapidez - 4.4f) / 2.2f));
        apoioCorrer = mix(.33f, .28f, suave((rapidez - 5.8f) / 4));
        if (!saltou && !voando) fasePasso += (re ? -1 : 1) * ritmo(rapidez, Math.max(.1f, s.scale * s.ageScale)) * dt;
        fasePasso -= (float) Math.floor(fasePasso);
        faseSubida += vy * dt / 1.15f;
        // fase somada quadro a quadro: multiplicar o tempo total pela velocidade faz os membros saltarem quando ela muda
        faseQueda += dt * mix(4, 11, suave((-vy - 13) / 14));
        faseNado += dt * mix(.62f, 1.2f, suave((float) Math.hypot(rapidez, vy) / 5));

        montar(av, s, rapidez, sentado, dt);
        pose.peso = 1 - pVanilla;
        if (dt > 0) for (int i = 0; i < 4; i++) {
            boolean repetido = panos[i] == null;
            for (int j = 0; j < i; j++) repetido |= panos[j] == panos[i];
            if (!repetido) panos[i].mover(dt, tempo, this, pose, s);
        }
        novo = false;
    }

    /**
     * Para onde o corpo aponta. Parado, os pés ficam plantados e quem acompanha a mira é a cabeça e depois o tronco;
     * quando o giro passa do confortável, um pé de cada vez levanta e realinha. Andando, vale a direção do jogo, suavizada.
     */
    private void mirar(Avatar av, AvatarRenderState s, float dt) {
        float olhar = s.bodyRot + s.yRot;
        if (novo) {
            yawCorpo = corpoAntes = yawPe[0] = yawPe[1] = s.bodyRot;
            olharAntes = olhar;
        }
        olharParado = Math.abs(volta(olhar - olharAntes)) < 25 * dt + .01f ? olharParado + dt : 0;
        olharAntes = olhar;
        double mx = av.getX() - av.xo, mz = av.getZ() - av.zo;
        boolean plantado = av.onGround() && mx * mx + mz * mz < .0006 && !s.isPassenger && s.swimAmount <= 0 && !s.isFallFlying
            && s.bedOrientation == null && s.deathTime <= 0 && Opcoes.animacoes;
        float falta = volta(olhar - yawCorpo);
        if (plantado) {
            if (!girando && (Math.abs(falta) > 34 || Math.abs(falta) > 12 && olharParado > .6f)) {
                girando = true;
                passoGiro = 0;
                peDaVez = falta > 0 ? D : E; // o pé do lado para onde vira abre o passo
                inicioPe = yawPe[peDaVez];
            }
            if (girando) yawCorpo += falta * (1 - (float) Math.exp(-9 * dt));
            falta = volta(olhar - yawCorpo);
            if (Math.abs(falta) > 55) yawCorpo = olhar - Math.signum(falta) * 55;
        } else {
            girando = false;
            yawCorpo += volta(s.bodyRot - yawCorpo) * (s.isPassenger || novo || !Opcoes.animacoes ? 1 : 1 - (float) Math.exp(-15 * dt));
        }
        falta = volta(olhar - yawCorpo);
        pGira = ir(pGira, girando ? 1 : 0, 14, dt);
        if (girando) {
            passoGiro += dt / mix(.24f, .15f, suave(Math.abs(volta(olhar - inicioPe)) / 90));
            yawPe[peDaVez] = inicioPe + volta(yawCorpo + falta * .5f - inicioPe) * suave(passoGiro);
            if (passoGiro >= 1) {
                passoGiro = 0;
                peDaVez = 1 - peDaVez;
                inicioPe = yawPe[peDaVez];
                if (Math.abs(falta) < 5 && Math.abs(volta(yawPe[peDaVez] - yawCorpo)) < 9) girando = false;
            }
        } else if (!plantado) for (int l = 0; l < 2; l++) yawPe[l] += volta(yawCorpo - yawPe[l]) * Math.min(1, dt * 14);
        for (int l = 0; l < 2; l++) yawPe[l] = yawCorpo + Math.clamp(volta(yawPe[l] - yawCorpo), -32, 32);
        torcao = ir(torcao, Math.clamp(falta, -70, 70), 16, dt);
        // o desenho inteiro usa esta direção; a cabeça continua olhando exatamente para a mira
        s.bodyRot = yawCorpo;
        s.yRot = falta;
    }

    private static float volta(float graus) { return net.minecraft.util.Mth.wrapDegrees(graus); }
    float frente() { return vf; }
    float direita() { return vr; }
    float subida() { return vy; }
    float giro() { return giroCorpo; }
    float deitado() { return Math.max(pNada, pRasteja); }

    private float ir(float atual, float destino, float taxa, float dt) {
        float r = atual + (destino - atual) * (novo ? 1 : 1 - (float) Math.exp(-taxa * dt));
        return Math.abs(r - destino) < .0005f ? destino : r;
    }

    private void montar(Avatar av, AvatarRenderState s, float rapidez, boolean sentado, float dt) {
        float respira = sen(tempo * 1.75), lento = sen(tempo * .55), medio = sen(tempo * 1.1 + 1);

        // parado
        pose.zerar().tronco(1.2f + respira * .9f, lento * 1.5f, medio * .5f, 1)
            .braco(D, 2 + respira * 1.2f, 5 + respira * .9f, 8, 11 + respira * 1.6f)
            .braco(E, 1 + respira * 1.2f, 5 + respira * .9f, 8, 12 + respira * 1.4f)
            .perna(D, 3, 1.5f, 6, 5).perna(E, 1, 1.5f, 6, 3).pes(1, 0)
            .mao(D, .40f, -.375f + respira * .006f, -.66f, -.24f, .42f, -.86f, 8)
            .mao(E, .43f, -.45f + respira * .006f, -.63f, -.24f, .42f, -.86f, 8);
        pose.v[Pose.CABECA] = respira * .5f;
        pose.v[Pose.DESCE] = assento(pose);

        // passo e corrida
        float anda = pAnda;
        if (anda > 0) {
            float f = fasePasso, a = onda(f), b = onda(f + .5f), dobro = onda(f * 2);
            float c = pCorre, sentido = re ? -1 : 1;
            float rumo = cos(Math.toRadians(giroPernas)) * sentido;
            alvo.zerar().tronco(mix(2 * rumo, 15 * rumo, c) + dobro * mix(.8f, 1.6f, c), a * mix(6 * forca, 13, c),
                -sen(Math.toRadians(giroPernas)) * mix(2.5f, 6, c) * sentido + a * .8f, 1);
            alvo.v[Pose.DESCE] = mix(Ciclo.ANDAR.descida(f, forca), Ciclo.CORRER.descida(f, 1), c);
            alvo.v[Pose.LADO] = -a * .22f * (1 - c);
            alvo.v[Pose.CABECA_TOMBO] = -a * .7f;
            for (int l = 0; l < 2; l++) {
                float g = f + l * .5f, balanco = onda(g + .5f - .03f);
                alvo.perna(l, coxa(g), mix(1, .4f, c), (l == 0 ? giroPernas : -giroPernas) + 3, joelho(g)).pe(l, sola(g), 0);
                alvo.braco(l, mix(2 + 22 * balanco * forca, 2 + 46 * balanco, c), mix(5, 9, c), mix(9, 20 + 9 * balanco, c),
                    mix(9 + 8 * Math.max(0, balanco) * forca, 92 + 13 * balanco, c));
                // Mesmo ciclo das pernas. Metade de um ciclo entre uma mão e a outra.
                // O avanço é sobretudo em profundidade. Compensar a perspectiva em X.
                // Usar os mesmos ângulos do avatar. A posição do pulso vem das
                // projeções do braço e do antebraço, com o ombro abaixo da câmera.
                int baseBraco=Pose.BRACO+l*4;
                double ombro=Math.toRadians(alvo.v[baseBraco]-alvo.v[Pose.INCLINA]);
                double ante=ombro+Math.toRadians(alvo.v[baseBraco+Pose.DOBRA]);
                float avanco=sen(ombro)+sen(ante);
                float queda=cos(ombro)+cos(ante);
                float passagem=sen((g+.47f)*2*Math.PI);
                float passo=.055f*balanco;
                float z=mix(-.662f-passo,-.56f-.12f*avanco,c);
                float x=-z*mix(.611f,.594f-.103f*balanco+.024f*passagem,c);
                float y=mix(-.351f+.41f*passo,-.182f-.181f*queda+.014f*balanco,c);
                alvo.mao(l,x,y,z,
                    mix(-.225f,-.26f-.078f*balanco,c),
                    mix(.43f+.9f*passo,.395f-.285f*cos(ante),c),
                    mix(-.89f,-.746f-.17f*sen(ante),c),
                    mix(8+18*passo,9+4*balanco-3*passagem,c));
            }
            pose.misturar(alvo, anda);
        }

        // agachado: joelhos à frente dos pés, sola no chão e tronco baixo
        if (pAgacha > 0) {
            float f = fasePasso, a = onda(f);
            alvo.zerar().tronco(25 + respira * .8f, lento, 0, 1)
                .perna(D, 49, 2, 12, 71).perna(E, 39, 2, 12, 75).pes(1, 0)
                .braco(D, 26 + respira, 9, 24, 74).braco(E, 18 + respira, 9, 24, 82)
                .mao(D, .31f, -.31f + respira * .005f, -.60f, -.26f, .58f, -.76f, 18).mao(E, .34f, -.35f + respira * .005f, -.56f, -.26f, .58f, -.76f, 18);
            alvo.v[Pose.DESCE] = assento(alvo);
            alvo.v[Pose.AVANCO] = -1.4f;
            if (pAnda > 0) {
                outra.copiar(alvo).tronco(22, a * 8, a, 1);
                float apoio = Ciclo.FURTIVO.apoio;
                outra.v[Pose.DESCE] = Ciclo.FURTIVO.descida(f, 1);
                outra.v[Pose.AVANCO] = -.4f;
                for (int l = 0; l < 2; l++) {
                    float g = f + l * .5f, balanco = onda(g + .5f);
                    outra.perna(l, Ciclo.FURTIVO.coxa(g, apoio), 1.2f, (l == 0 ? giroPernas : -giroPernas) + 6, Ciclo.FURTIVO.joelho(g, apoio))
                        .pe(l, Ciclo.FURTIVO.sola(g, apoio), 0);
                    outra.braco(l, 22 + 12 * balanco, 8, 24, 78);
                    outra.mao(l, .32f, -.325f + .025f * balanco, -.58f - .05f * balanco, -.26f, .58f, -.76f, 18);
                }
                alvo.misturar(outra, pAnda);
            }
            pose.misturar(alvo, pAgacha);
        }

        // pés plantados e tronco seguindo a mira
        float firme = 1 - pAnda;
        for (int l = 0; l < 2; l++) {
            float abre = volta(yawPe[l] - yawCorpo) * firme;
            pose.v[Pose.PERNA + l * 4 + 2] += l == 0 ? abre : -abre;
        }
        if (pGira > 0 && firme > 0) {
            ergueGiro = ir(ergueGiro, girando ? sen(Math.PI * Math.min(1, passoGiro)) : 0, 40, dt);
            float ergue = ergueGiro;
            outra.copiar(pose);
            for (int l = 0; l < 2; l++) {
                float sobe = l == peDaVez ? ergue : 0; // só o pé que dá o passo sai do chão, e pouco
                outra.v[Pose.PERNA + l * 4] += 13 * sobe;
                outra.v[Pose.PERNA + l * 4 + 3] += 25 * sobe;
                outra.v[Pose.BRACO + l * 4] += (l == peDaVez ? -5 : 5) * ergue;
            }
            outra.v[Pose.LADO] += (peDaVez == D ? -.5f : .5f) * ergue; // o peso vai para o pé de apoio
            pose.misturar(outra, pGira * firme);
        }
        float torce = torcao * mix(.5f, .3f, pAnda) * (1 - .5f * pCorre);
        pose.v[Pose.GIRO] += torce;
        pose.v[Pose.TOMBO] += torce * .07f;
        pose.v[Pose.INCLINA] += Math.clamp(s.xRot, -70, 80) * mix(.13f, .07f, pAnda);
        // no ar: impulso, ápice e queda
        if (pAr > 0) {
            // parado: encolhe e estica as duas pernas. Correndo: passada saltada, com as pernas abertas no ar e alternando a cada pulo
            float u = subidaSalto, corre = suave((rapidez - .8f) / 2.6f), gira = re ? -giroPernas : giroPernas, lado = suave(ladoSalto);
            float tras = re ? -1 : 1, impeto = mix(.82f, 1, pCorre);
            alvo.zerar().tronco(mix(salto(u, 6, 3, 9), salto(u, 17, 5, 13) * impeto * tras, corre),
                (lado * 2 - 1) * corre * salto(u, 13, 10, 5) * impeto, 0, 0);
            for (int l = 0; l < 2; l++) {
                float guia = l == D ? lado : 1 - lado, w = impeto * tras; // 1 = perna que vai à frente
                float coxaG = salto(u, 66, 54, 31) * w, coxaE = salto(u, -40, -24, 12) * w, um = l == D ? 1 : -1;
                float joelhoG = Math.max(4, salto(u, 94, 46, 10)), joelhoE = Math.max(8, salto(u, 12, 64, 82));
                alvo.perna(l, mix(salto(u, -2, 30, 15) + um * 4 * sen(u * Math.PI), mix(coxaE, coxaG, guia), corre), 2.5f,
                    (l == 0 ? gira : -gira) * .8f + 3, mix(salto(u, 5, 56, 21), mix(joelhoE, joelhoG, guia), corre));
                alvo.pe(l, mix(salto(u, 0, .3f, 1), mix(0, salto(u, .6f, .5f, .9f), guia), corre),
                    mix(salto(u, 26, 14, 0), mix(salto(u, 26, 18, 4), 0, guia), corre));
                // braço contrário à perna; abre no ápice para equilibrar
                float bracoG = salto(u, -52, -26, 16), bracoE = salto(u, 60, 30, -8);
                alvo.braco(l, mix(salto(u, 44, 16, 4), mix(bracoE, bracoG, guia) * impeto, corre), mix(salto(u, 12, 30, 20), salto(u, 9, 20, 13), corre),
                    mix(4, 14, corre), mix(salto(u, 34, 30, 34), salto(u, 78, 62, 56) * mix(.6f, 1, pCorre), corre));
                float alto = salto(u, .10f, .05f, -.02f), pende = (guia * 2 - 1) * corre * salto(u, .09f, .06f, .01f);
                alvo.mao(l, .41f - .05f * corre, -.35f + alto - pende, -.60f + pende, -.18f, .56f, -.80f, 10);
            }
            float q = pQueda, bate = suave((-vy - 13) / 14), t = faseQueda;
            outra.zerar().tronco(mix(5, 13, bate), 2 * sen(t * .5), 0, 0)
                .perna(D, 16 + 12 * sen(t), 7, 5, 36 + 12 * sen(t + 1)).perna(E, 8 - 12 * sen(t), 7, 5, 34 - 12 * sen(t + 1)).pes(0, 12)
                .braco(D, 8 + 14 * bate * sen(t), mix(52, 112, bate) + 9 * sen(t * .9), 0, 26 + 10 * sen(t + 2))
                .braco(E, 8 - 14 * bate * sen(t), mix(52, 112, bate) + 9 * sen(t * .9 + 2), 0, 26 - 10 * sen(t + 2))
                .mao(D, .50f, -.24f + .03f * sen(t), -.58f, .16f, .70f, -.70f, -12).mao(E, .50f, -.24f - .03f * sen(t), -.58f, .16f, .70f, -.70f, -12);
            pose.misturar(alvo.misturar(outra, q), suave(pAr));
        }

        // boiando em pé
        if (pAgua > 0) {
            // sem sair do lugar: pedala e rema com as mãos
            float t = tempo * 4.4f, esforco = 1 + .35f * suave(Math.abs(vy) / 3);
            alvo.zerar().tronco(8 + 3 * sen(t * .5), 6 * sen(t * .5), 3 * sen(t * .5 + 1), 0)
                .perna(D, 26 + 31 * esforco * sen(t), 9, 8, 52 - 34 * sen(t + .9)).perna(E, 26 - 31 * esforco * sen(t), 9, 8, 52 + 34 * sen(t + .9)).pes(.2f, 14)
                .braco(D, 38 + 20 * sen(t * .7), 46 + 24 * esforco * cos(t * .7), 12, 36 + 16 * sen(t * .7 + 2))
                .braco(E, 38 + 20 * sen(t * .7), 46 + 24 * esforco * cos(t * .7), 12, 36 + 16 * sen(t * .7 + 2))
                .mao(D, .42f + .06f * cos(t * .8), -.34f, -.62f + .04f * sen(t * .8), -.10f, .25f, -.95f, 40).mao(E, .42f + .06f * cos(t * .8 + .5), -.34f, -.62f + .04f * sen(t * .8 + .5), -.10f, .25f, -.95f, 40);
            alvo.v[Pose.ALTURA] = 1.1f * sen(t * .7 + .6);
            // avançando: nado de peito, com o corpo inclinado e a pernada de sapo
            float avanca = suave((rapidez - .35f) / 1.3f), r = faseNado - (float) Math.floor(faseNado), sinal = re ? -1 : 1;
            if (avanca > 0) {
                float puxa = suave(r / .38f) - suave((r - .62f) / .3f), junta = suave((r - .28f) / .2f) - suave((r - .55f) / .25f);
                float encolhe = suave((r - .25f) / .33f) - suave((r - .6f) / .16f), lado = sen(Math.toRadians(giroPernas));
                outra.zerar().tronco((re ? -8 : 46) - 12 * puxa, 0, -10 * lado * sinal, 0);
                for (int l = 0; l < 2; l++) {
                    outra.braco(l, 166 - 92 * puxa, 6 + 50 * puxa - 46 * junta, 8 * junta, 6 + 34 * puxa + 66 * junta);
                    outra.perna(l, (re ? 10 : -34) + 66 * encolhe, 4 + 27 * encolhe, 4 + 20 * encolhe, 10 + 88 * encolhe).pe(l, .5f * encolhe, 26 * (1 - encolhe));
                    outra.mao(l, .13f + .34f * puxa - .24f * junta, -.25f - .10f * junta, -.82f + .28f * puxa, -.04f + .10f * puxa, .22f, -.97f, 50);
                }
                outra.v[Pose.CABECA] = -6 * puxa;
                outra.v[Pose.ALTURA] = 1.8f * puxa - .9f;
                alvo.misturar(outra, avanca);
            }
            pose.misturar(alvo, pAgua);
        }

        // nado de frente e rastejo (o jogo já deita o corpo)
        if (pNada > 0) {
            // o ombro desce com a braçada e o quadril responde na outra metade do ciclo
            alvo.zerar().tronco(5 * sen(faseNado * 4 * Math.PI), 28 * onda(faseNado), 5 * sen(faseNado * 2 * Math.PI), 0);
            alvo.v[Pose.CABECA_TOMBO] = 7 * onda(faseNado);
            alvo.v[Pose.AVANCO] = .8f * sen(faseNado * 4 * Math.PI);
            for (int l = 0; l < 2; l++) {
                float g = faseNado + l * .5f, r = g - (float) Math.floor(g), puxa, fora = 0, dobra;
                if (r < .55f) { float t = suave(r / .55f); puxa = mix(174, -14, t); dobra = 34 * sen(t * Math.PI); }
                else { float t = suave((r - .55f) / .45f); puxa = mix(-14, 174, t); fora = 44 * sen(t * Math.PI); dobra = 74 * sen(t * Math.PI); }
                float chute = sen(faseNado * 6 * Math.PI + l * Math.PI);
                float atraso = sen(faseNado * 6 * Math.PI + l * Math.PI - 1.1);
                alvo.braco(l, puxa, 5 + fora, 0, dobra).perna(l, 24 * chute, 3, 2, 19 - 17 * atraso).pe(l, 0, 26);
                float alcanca = onda(g);
                alvo.mao(l, .32f - .14f * alcanca, -.30f + .13f * alcanca, -.56f - .26f * alcanca, -.12f, .22f, -.97f, 50);
            }
            pose.misturar(alvo, pNada);
        }
        if (pRasteja > 0) {
            float f = fasePasso, a = onda(f), m = pAnda;
            alvo.zerar().tronco(0, 5 * a * m, 4 * a * m, 0);
            for (int l = 0; l < 2; l++) {
                float b = onda(f + l * .5f) * m;
                alvo.braco(l, 163 + 7 * b, 20 - 12 * b, 0, 34 - 26 * b).perna(l, 4 - 5 * b, 12 - 10 * b, 14, 16 - 13 * b);
                alvo.mao(l, .30f, -.30f + .03f * b, -.60f - .12f * b, -.22f, .20f, -.95f, 30);
            }
            pose.misturar(alvo, pRasteja);
        }

        // escadas e cipós
        if (pEscala > 0) {
            float b = onda(faseSubida);
            alvo.zerar().tronco(-2, 4 * b, 2 * b, 0)
                .braco(D, 122 + 30 * b, 5, 6, 52 - 34 * b).braco(E, 122 - 30 * b, 5, 6, 52 + 34 * b)
                .perna(D, 42 - 26 * b, 5, 6, 66 - 30 * b).perna(E, 42 + 26 * b, 5, 6, 66 + 30 * b).pes(.8f, 0)
                .mao(D, .26f, -.16f + .22f * b, -.60f, -.05f, .86f, -.50f, 20).mao(E, .26f, -.16f - .22f * b, -.60f, -.05f, .86f, -.50f, 20);
            pose.misturar(alvo, pEscala);
        }

        // montaria, barco e assentos
        if (pSenta > 0) {
            var veiculo = av.getVehicle();
            boolean montado = veiculo instanceof LivingEntity, barco = veiculo instanceof AbstractBoat;
            alvo.zerar().tronco((montado ? 5 : -3) + respira * .8f, lento, 0, 0)
                .perna(D, montado ? 70 : 84, montado ? 25 : 8, montado ? 10 : 6, montado ? 74 : barco ? 14 : 18)
                .perna(E, montado ? 70 : 84, montado ? 25 : 8, montado ? 10 : 6, montado ? 74 : barco ? 14 : 18)
                .braco(D, 30 + respira, 5, 20, montado ? 46 : 34).braco(E, 30 + respira, 5, 20, montado ? 46 : 34)
                .mao(D, .25f, -.37f, -.64f, -.18f, .42f, -.88f, 24).mao(E, .25f, -.37f, -.64f, -.18f, .42f, -.88f, 24);
            pose.misturar(alvo, pSenta);
        }

        // voo criativo e jetpack
        if (pVoa > 0) {
            float inclina = Math.clamp(vf * 2.6f, -14, 40), lado = Math.clamp(vr * 2.2f, -16, 16), paira = sen(tempo * 1.9);
            alvo.zerar().tronco(inclina + respira, 0, -lado, 0)
                .perna(D, -inclina * .55f + 5 + paira * 2, 4, 5, 20 + Math.abs(inclina) * .35f).perna(E, -inclina * .75f - 5 - paira * 2, 4, 5, 34 + Math.abs(inclina) * .3f).pes(0, 18)
                .braco(D, -8 - inclina * .35f, 21 + paira * 2.5f, 4, 24).braco(E, -8 - inclina * .35f, 21 - paira * 2.5f, 4, 24)
                .mao(D, .47f, -.37f + paira * .01f, -.62f, .02f, .46f, -.87f, -6).mao(E, .47f, -.37f - paira * .01f, -.62f, .02f, .46f, -.87f, -6);
            alvo.v[Pose.PERNA + 1] += lado * .5f;
            alvo.v[Pose.PERNA + 5] -= lado * .5f;
            alvo.v[Pose.ALTURA] = paira * .5f;
            pose.misturar(alvo, pVoa);
        }

        // pouso: os joelhos absorvem a queda
        if (Math.abs(mola) > .01f) {
            float graus = Math.clamp(mola, 0, 5) * 9.5f * pose.v[Pose.CHAO], antesDoPouso = assento(pose);
            for (int l = 0; l < 2; l++) {
                pose.v[Pose.PERNA + l * 4] += graus;
                pose.v[Pose.PERNA + l * 4 + 3] += graus * 1.7f;
                pose.v[Pose.BRACO + l * 4 + 1] += mola * 3.5f;
                pose.v[Pose.BRACO + l * 4 + 3] += mola * 4;
                pose.v[Pose.MAO + l * Pose.MAO_TAM + 1] -= mola * .022f;
            }
            pose.v[Pose.DESCE] += assento(pose) - antesDoPouso;
            pose.v[Pose.INCLINA] += mola * 3.5f;
        }
        golpear(s, dt);
        segurar(av, s, respira, dt);
    }

    /**
     * Braço que leva bloco ou item. Ferramenta: cotovelo meio dobrado, balanço mais curto e atrasado que o da mão vazia, como quem
     * sente o peso. Bloco: levado à frente da barriga, quase sem balanço, e quica a cada pisada. Correndo, a ferramenta sobe junto
     * com o braço e o bloco vai para perto do peito.
     */
    private void segurar(Avatar av, AvatarRenderState s, float respira, float dt) {
        float f = fasePasso, dobro = onda(f * 2), c = pCorre, anda = pAnda;
        // nadando, escalando ou rastejando o braço com item acompanha o corpo; no ar, metade do movimento do salto
        float corpo = (1 - Math.max(Math.max(pNada, pRasteja), Math.max(pEscala, pAgua))) * (1 - .5f * pAr) * (1 - .5f * pSenta) * (1 - pVoa * .4f);
        boolean secundaria = s.currentSwing != null && s.currentSwing.hand() == net.minecraft.world.InteractionHand.OFF_HAND;
        var ladoGolpe = secundaria ? s.mainArm.getOpposite() : s.mainArm;
        for (int l = 0; l < 2; l++) {
            var lado = l == D ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
            var item = av.getItemHeldByArm(lado);
            boolean tem = !item.isEmpty() && s.getArmPose(lado) == HumanoidModel.ArmPose.ITEM;
            boolean bloco = tem && item.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().isSolid();
            boolean golpe = s.swingAnimation > 0 && lado == ladoGolpe;
            pSeg[l] = ir(pSeg[l], tem ? 1 : 0, 10, dt);
            pBloco[l] = ir(pBloco[l], bloco ? 1 : 0, 9, dt);
            pSolto[l] = ir(pSolto[l], golpe || s.isUsingItem ? 0 : 1, golpe ? 45 : 9, dt);
            pose.v[Pose.SEGURA + l] = pSolto[l];
            float w = pSeg[l] * corpo;
            if (w <= 0) continue;
            float k = pBloco[l];
            // um pouco mais atrasado que a mão vazia: o peso do item segura o braço
            float bal = onda(f + l * .5f + .5f - .09f), sobe = Math.max(0, bal);
            // parado
            float fr = mix(8 + respira, 16 + respira * .6f, k), fo = mix(6, 9, k), to = mix(10, 17, k), db = mix(22 + respira * 1.4f, 50 + respira, k);
            // andando e correndo
            if (anda > 0) {
                float aFr = mix(mix(6 + 15 * bal * forca, 4 + 30 * bal, c), mix(16 + 5 * bal * forca, 16 + 8 * bal, c), k);
                float aFo = mix(mix(6, 9, c), mix(9, 10, c), k), aTo = mix(mix(10, 16, c), mix(16, 20, c), k);
                float aDb = mix(mix(22 + 9 * sobe * forca - 3 * dobro, 64 + 12 * bal, c), mix(50 - 4 * dobro * forca, 64 - 5 * dobro, c), k);
                fr = mix(fr, aFr, anda); fo = mix(fo, aFo, anda); to = mix(to, aTo, anda); db = mix(db, aDb, anda);
            }
            // agachado, parado ou andando
            if (pAgacha > 0) {
                float gFr = mix(mix(26, 24 + 8 * bal, anda), mix(30, 28 + 3 * bal, anda), k);
                fr = mix(fr, gFr, pAgacha); fo = mix(fo, mix(9, 10, k), pAgacha); to = mix(to, mix(18, 22, k), pAgacha); db = mix(db, mix(50, 72, k), pAgacha);
            }
            int i = Pose.BRACO + l * 4;
            pose.v[i] = mix(pose.v[i], fr, w);
            pose.v[i + 1] = mix(pose.v[i + 1], fo, w);
            pose.v[i + 2] = mix(pose.v[i + 2], to, w);
            pose.v[i + 3] = mix(pose.v[i + 3], db, w);
        }
        // primeira pessoa: o item da mão principal balança com o passo, sem repetir o balanço de câmera do jogo
        pose.v[Pose.PASSADA] = Math.clamp(pAnda * pose.v[Pose.CHAO], 0, 1);
        pose.v[Pose.CORRIDA]=pose.v[Pose.PASSADA]*pCorre*(1-pAgacha);
        float passo=pose.v[Pose.PASSADA]*(1-.48f*pAgacha);
        float frente=onda(fasePasso+.47f)*passo*mix(.055f,.089f,pCorre);
        pose.v[Pose.AVANCO_MAO]=frente;
        pose.v[Pose.BALANCO]=.0035f*dobro*passo;
        pose.v[Pose.BALANCO+1]=-.004f*(dobro+1)*passo;
        pose.v[Pose.BALANCO+2]=frente*12;
    }

    /** Soco de mão vazia. Com as duas mãos livres os golpes se alternam. */
    private void golpear(AvatarRenderState s, float dt) {
        boolean mestraLivre = Esqueleto.livre(s, s.mainArm), outraLivre = Esqueleto.livre(s, s.mainArm.getOpposite());
        float t = s.swingAnimation;
        boolean secundaria = s.currentSwing != null && s.currentSwing.hand() == net.minecraft.world.InteractionHand.OFF_HAND;
        boolean socando = t > 0 && (secundaria ? outraLivre : mestraLivre);
        if (socando && (golpeAntes <= 0 || t < golpeAntes - .05f)) {
            boolean mestraDireita = s.mainArm == HumanoidArm.RIGHT;
            if (secundaria) socoDireito = !mestraDireita;
            else socoDireito = outraLivre && pGuarda > .3f ? !socoDireito : mestraDireita;
        }
        golpeAntes = socando ? t : 0;
        boolean podeGuarda = mestraLivre && pNada + pRasteja + pEscala + pSenta < .5f;
        pGuarda = socando && podeGuarda ? ir(pGuarda, 1.6f, 22, dt) : Math.max(0, pGuarda - dt * .9f);
        pSoco = ir(pSoco, socando ? 1 : 0, socando ? 40 : 16, dt);
        float guarda = suave(pGuarda) * (1 - pCorre * .8f);
        int g = socoDireito ? D : E, o = 1 - g;
        if (guarda > 0) {
            outra.copiar(pose);
            outra.v[Pose.INCLINA] += 4;
            outra.braco(D, 40, 8, 26, 102).braco(E, 48, 8, 26, 98)
                .mao(D, .27f, -.25f, -.56f, -.20f, .76f, -.62f, 30).mao(E, .25f, -.22f, -.62f, -.20f, .76f, -.62f, 30);
            outra.v[Pose.GIRO] += s.mainArm == HumanoidArm.RIGHT ? 12 : -12;
            if (pAnda < .5f && pAr < .5f && pAgacha < .5f) outra.perna(D, -13, 4, 14, 13).perna(E, 19, 4, 4, 22).pes(1, 0).v[Pose.DESCE] = assento(outra);
            pose.misturar(outra, guarda);
        }
        if (pSoco > 0) {
            float e = t < .16f ? -.3f * suave(t / .16f) : t < .42f ? mix(-.3f, 1, suave((t - .16f) / .26f)) : 1 - suave((t - .42f) / .58f);
            float alcanca = Math.max(0, e), recua = Math.max(0, -e);
            outra.copiar(pose);
            outra.v[Pose.GIRO] = pose.v[Pose.GIRO] + (g == D ? -1 : 1) * (30 * alcanca - 14 * recua);
            outra.v[Pose.INCLINA] += 5 * alcanca;
            outra.braco(g, mix(40, 88 - s.xRot + outra.v[Pose.INCLINA], alcanca) - 30 * recua, mix(8, 0, alcanca), mix(26, 22, alcanca), mix(104, 3, alcanca) + 10 * recua);
            outra.braco(o, 42, 8, 26, 108);
            outra.mao(g, mix(.27f, .035f, alcanca) + .03f * recua, mix(-.25f, -.12f, alcanca), mix(-.56f, -.98f, alcanca) + .06f * recua,
                mix(-.20f, -.16f, alcanca), mix(.72f, .16f, alcanca), mix(-.66f, -1, alcanca), mix(30, 80, alcanca));
            outra.mao(o, .27f, -.27f, -.54f, -.20f, .72f, -.66f, 30);
            pose.misturar(outra, pSoco);
        }
    }
}
