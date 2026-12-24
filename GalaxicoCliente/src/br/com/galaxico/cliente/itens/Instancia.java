package br.com.galaxico.cliente.itens;

import org.joml.Matrix4f;

import java.util.Arrays;

/**
 * Animador de um .gxi numa entidade e mão (ou num estado sem dono, para GUI e chão): escolhe o estado por prioridade,
 * troca com transição suave, toca entrada/saída, dispara eventos e monta as matrizes dos ossos. Nada é alocado por quadro.
 */
final class Instancia {
    private static final int SAIDA = 0, ENTRADA = 1, PRINCIPAL = 2;
    private static final float BLEND_PADRAO = .12f;

    final long chave;
    int entidade = -1;
    Gxi g;
    int estado = -2, alvo = -1, fase = PRINCIPAL, animAtual = -1;
    float t, tAntes, progresso, golpeAntes, peso = 1, duracaoBlend = BLEND_PADRAO;
    long visto, antes;
    /** Valores por osso: rotação (graus, convenção de animação do Blockbench), posição (px), escala. */
    float[] atual = new float[0], de = new float[0], fim = new float[0];
    Matrix4f[] ossos = new Matrix4f[0];
    /** Brilho por osso (0..1) e cor; um envelope por fx de glow. */
    float[] brilho = new float[0];
    int[] brilhoCor = new int[0];
    float[] glowT = new float[0];
    boolean[] fxAtivo = new boolean[0];
    /** Posição no mundo de cada locator no último desenho (x, y, z) e se vale. */
    double[] locMundo = new double[0];
    double[] locAntes = new double[0];
    long locQuando;
    boolean locValido, locAntesValido;
    // um argumento por vista: a passada de sombra dos shaders desenha o próprio jogador em 3ª pessoa
    // entre a preparação e o desenho da 1ª pessoa, e não pode trocar o contexto da mão
    final Quadro quadro = new Quadro(), quadroFp = new Quadro(), quadroSombra = new Quadro();
    // braços
    final float[] braco = new float[8]; // direito xyz, esquerdo xyz, giro do corpo, peso
    boolean bracoDireitoTem, bracoEsquerdoTem, duasMaos, mira, ladoDireito, maoPrincipal;
    float pesoBraco;
    Gxi.Bracos bracos;
    boolean emUso,carregada,outraOcupada;
    final org.joml.Vector3f linhaLocal=new org.joml.Vector3f();
    int ladoSegura=-1;
    float apoio, direcao;
    float levantar;
    boolean encaixou;
    private int ocultarAte=-1;

    void soltarFlechaMob(int tick) {
        ocultarAte=tick+3;
        if (encaixou) {
            encaixou=false;
            montar();
        }
    }
    final EspadaVanilla espada=new EspadaVanilla();
    final CorteIon corte=new CorteIon();
    private float escudo,tempoRespira;
    private int guardaFisica=-1;
    boolean maoD,maoE, comAgua;
    int anteriorBimanual=-1;
    final UsoLocal usoLocal=new UsoLocal();
    final Contexto contexto = new Contexto();

    Instancia(long chave) { this.chave = chave; }

    private void preparar(Gxi novo) {
        ocultarAte=-1;
        levantar=0;encaixou=false;corte.reiniciar();apoio=0;anteriorBimanual=-1;maoD=maoE=duasMaos=bracoEsquerdoTem=false;
        g = novo;
        espada.reiniciar(novo);
        guardaFisica=g.estado("guarda_1p");
        escudo=tempoRespira=0;
        int n = novo.ossoNome.length;
        if (atual.length != n * 9) { atual = new float[n * 9]; de = new float[n * 9]; fim = new float[n * 9]; }
        if (ossos.length != n) { ossos = new Matrix4f[n]; for (int i = 0; i < n; i++) ossos[i] = new Matrix4f(); }
        if (brilho.length != n) { brilho = new float[n]; brilhoCor = new int[n]; }
        if (glowT.length != novo.fx.length) { glowT = new float[novo.fx.length]; fxAtivo = new boolean[novo.fx.length]; }
        Arrays.fill(glowT, -1);
        if (locMundo.length != novo.locNome.length * 3) { locMundo = new double[novo.locNome.length * 3]; locAntes = new double[locMundo.length]; }
        locValido = locAntesValido = false;
        repouso(fim);
        System.arraycopy(fim, 0, de, 0, fim.length);
        estado = -2;
        alvo = -1;
        fase = PRINCIPAL;
        pesoBraco = 0;
        bracos = null;
        for (var q : new Quadro[] {quadro, quadroFp, quadroSombra}) {
            q.g = novo;
            q.inst = this;
            q.ossos = ossos;
            q.brilho = brilho;
            q.brilhoCor = brilhoCor;
        }
    }

    private static void repouso(float[] v) {
        for (int i = 0; i < v.length; i += 9) { Arrays.fill(v, i, i + 6, 0); v[i + 6] = v[i + 7] = v[i + 8] = 1; }
    }

    /** Escolhe o estado do quadro: o primeiro (maior prioridade) cujo `when` casa. */
    static int escolher(Gxi g, Contexto c) {
        for (int i = 0; i < g.estados.length; i++) if (g.estados[i].quando.ok(c)) return i;
        return -1;
    }

    void avancar(Gxi novo, Contexto c, long agora, boolean pausado) {
        if (novo != g || agora-visto>550_000_000L) { preparar(novo); antes = agora; }
        float dt = Math.clamp((agora - antes) / 1e9f, 0, .1f);
        if (pausado) dt = 0;
        antes = visto = agora;
        emUso=c.usando;
        carregada=c.carregada;
        outraOcupada=c.dono!=null&&!c.dono.getOffhandItem().isEmpty();
        int uso=usoLocal.avancar(g,c,agora,false);
        int quer=uso>=0?uso:escolher(g,c);
        if(g.id.equals("mapa")&&c.pilha.has(net.minecraft.core.component.DataComponents.MAP_ID)){
            quer=g.estado(c.maoPrincipal&&!outraOcupada?"leitura":"lateral");
        }
        boolean espadachim=g.id.equals("espada_vanilla")&&c.comCorpo;
        if(espadachim)quer=espada.escolher(this,c,dt);
        // golpe repetido: recomeça o estado
        boolean recomeca = !espadachim && quer >= 0 && quer == alvo && c.golpe && c.progressoGolpe + .2f < golpeAntes;
        golpeAntes = c.golpe ? c.progressoGolpe : 0;
        if (estado == -2) { trocar(quer, true); }
        else if (quer != alvo || recomeca) trocar(quer, false);
        var es = alvo >= 0 ? g.estados[alvo] : null;
        progresso = es != null && es.progresso != null ? es.progresso.progresso(c) : 0;

        // tempo da animação da fase
        float vel = es != null ? es.velocidade : 1;
        var anim = animAtual >= 0 ? g.anims[animAtual] : null;
        tAntes = t;
        if (anim != null) {
            if (anim.porProgresso && fase == PRINCIPAL) t = (Pegada.arco(g.id)?Math.clamp((progresso-.345f)/.655f,0,1):progresso) * anim.comprimento;
            else t += dt * vel;
            disparar(anim, c);
            if (!anim.loop && !anim.porProgresso && t >= anim.comprimento && fase != PRINCIPAL) proximaFase();
            else if (anim.loop && t >= anim.comprimento) t %= anim.comprimento;
        }
        // pose
        repouso(atual);
        anim = animAtual >= 0 ? g.anims[animAtual] : null;
        if (anim != null) amostrar(anim, Math.min(t, anim.comprimento), atual);
        peso = Math.min(1, peso + dt / Math.max(.001f, duracaoBlend));
        float w = peso * peso * (3 - 2 * peso);
        for (int i = 0; i < fim.length; i++) fim[i] = de[i] + (atual[i] - de[i]) * w;
        if(guardaFisica>=0 && g.ossoFp>=0 && c.comCorpo){
            // A posição pode ser invertida a qualquer momento sem reiniciar o movimento.
            escudo=Math.clamp(escudo+dt*(c.usando?1f/.325f:-1f/.395f),0f,1f);
            tempoRespira=(tempoRespira+dt)%3.2f;
            float x=escudo*escudo*(3-2*escudo);
            var a=g.anims[g.estados[guardaFisica].anim];
            amostrar(a,a.comprimento*x,atual);
            int o=g.ossoFp*9;
            System.arraycopy(atual,o,fim,o,6);
            float onda=(float)Math.sin(tempoRespira*1.9634954f);
            fim[o+4]+=onda*(.118f-.053f*x);
            fim[o+2]+=.38f*onda;
            float retorno=Math.max(0,c.desdeBloqueio/6.5f);
            if(retorno<1){
                float impacto=x*(float)Math.sin(retorno*4.82f)*(1-retorno)*(1-retorno);
                fim[o+5]+=2.3f*impacto;fim[o]+=5.8f*impacto;fim[o+2]-=3.1f*impacto;
            }
        }
        if(g.id.equals("arco_de_paralaxe")||g.id.equals("arco_oficina")){
            // Curso reversível independente de quantos tiques a flecha já foi puxada.
            boolean subindo=c.usando && !(c.dono==net.minecraft.client.Minecraft.getInstance().player&&Troca.principal.saida);
            levantar=Math.clamp(levantar+dt*(subindo?1/.416f:-1/.434f),0,1);
        }
        if(g.id.equals("corte_ion"))corte.avancar(this,c,dt);
        if(espadachim)espada.pose(this,dt);
        efeitos(c, dt, es);
        // A animação de saída ainda utiliza os pontos de contato do estado anterior.
        var pose=fase==SAIDA&&anteriorBimanual>=0?g.estados[anteriorBimanual]:es;
        bracos(pose,dt);
        if(fase!=SAIDA)anteriorBimanual=duasMaos?alvo:-1;
        apoio=duasMaos?Math.min(1,apoio+dt*7.8f):Math.max(0,apoio-dt*7.2f);
        if(Pegada.arco(g.id)){
            // Primeiro a mão alcança o ponto de contato, depois surge a flecha.
            if(!c.usando)ocultarAte=-1;
            encaixou=c.usando && duasMaos && apoio>.985f && levantar>=.947f && c.dono.tickCount>ocultarAte;
        }
        equipamento(c);
        montar();
    }

    private void trocar(int novo, boolean primeiro) {
        var velho = alvo >= 0 ? g.estados[alvo] : null;
        int antigo = alvo;
        alvo = novo;
        estado = novo;
        System.arraycopy(fim, 0, de, 0, fim.length);
        var es = novo >= 0 ? g.estados[novo] : null;
        duracaoBlend = es != null && es.blend >= 0 ? es.blend : BLEND_PADRAO;
        peso = primeiro ? 1 : 0;
        if (!primeiro && velho != null && velho.saida >= 0 && antigo != novo) iniciar(SAIDA, velho.saida);
        else if (es != null && es.entrada >= 0) iniciar(ENTRADA, es.entrada);
        else iniciar(PRINCIPAL, es != null ? es.anim : -1);
        if (es != null && Itens3D.efeitosLigados()) for (int f : es.fx) if (!g.fx[f].continuo()) Efeitos.disparar(this, f);
    }

    private void iniciar(int qual, int anim) {
        fase = qual;
        animAtual = anim;
        t = 0;
        tAntes = -1e-4f;
        if (anim >= 0 && g.anims[anim].blend >= 0) duracaoBlend = g.anims[anim].blend;
    }

    private void proximaFase() {
        var es = alvo >= 0 ? g.estados[alvo] : null;
        System.arraycopy(fim, 0, de, 0, fim.length);
        peso = 0;
        duracaoBlend = .06f;
        if (fase == SAIDA && es != null && es.entrada >= 0) iniciar(ENTRADA, es.entrada);
        else iniciar(PRINCIPAL, es != null ? es.anim : -1);
    }

    private void disparar(Gxi.Anim a, Contexto c) {
        if (a.eventoT.length == 0 || !Itens3D.efeitosLigados()) return;
        float t0 = tAntes, t1 = t;
        boolean volta = a.loop && t1 >= a.comprimento;
        for (int i = 0; i < a.eventoT.length; i++) {
            float e = a.eventoT[i];
            boolean cruza = e > t0 && e <= t1 || volta && e <= t1 - a.comprimento || t0 < 0 && e == 0;
            if (t1 < t0 && !a.porProgresso) cruza = e > t0 || e <= t1;
            if (cruza) Efeitos.evento(this, a.eventoAcao[i]);
        }
    }

    private void efeitos(Contexto c, float dt, Gxi.Estado es) {
        var fx = g.fx;
        boolean ligados = Itens3D.efeitosLigados();
        for (int i = 0; i < fx.length; i++) {
            var f = fx[i];
            boolean ativo = false;
            if (ligados) {
                if (f.durante == -2) ativo = true;
                else if (f.durante >= 0) ativo = f.durante == alvo;
                else if (f.durante == -3) ativo = duranteSeletor(f.duranteSeletor, c);
                else if (es != null && f.continuo()) for (int k : es.fx) if (k == i) { ativo = true; break; }
                if (ativo && f.quando != Seletor.SEMPRE) ativo = f.quando.ok(c);
            }
            fxAtivo[i] = ativo;
            if (f.tipo == Gxi.TipoFx.GLOW) {
                if (ativo && glowT[i] < 0) glowT[i] = 0;
                if (glowT[i] >= 0) glowT[i] += dt;
                if (!ativo && f.continuo()) glowT[i] = -1;
            }
        }
        // brilho por osso
        Arrays.fill(brilho, 0);
        for (int i = 0; i < fx.length; i++) {
            var f = fx[i];
            if (f.tipo != Gxi.TipoFx.GLOW || glowT[i] < 0 || f.osso < 0) continue;
            float k = glowT[i] / f.duracao, v;
            if (f.repete || fxAtivo[i] && f.durante != -1) { float onda = k % 2; v = f.de + (f.ate - f.de) * (onda <= 1 ? onda : 2 - onda); }
            else if (k <= 1) v = f.de + (f.ate - f.de) * k;
            else if (k <= 2) v = f.ate * (2 - k);
            else { glowT[i] = -1; continue; }
            for (int o = 0; o < g.ossoNome.length; o++) if (descende(o, f.osso) && v > brilho[o]) { brilho[o] = v; brilhoCor[o] = f.cor; }
        }
    }

    private boolean descende(int osso, int de) {
        for (int o = osso, n = 0; o >= 0 && n < 64; o = g.pai[o], n++) if (o == de) return true;
        return false;
    }

    private static boolean duranteSeletor(String s, Contexto c) {
        return switch (s) {
            case "swing" -> c.golpe; case "using" -> c.usando; case "charged" -> c.carregada; case "blocking" -> c.bloqueando;
            case "sneaking" -> c.agachado; case "sprinting" -> c.correndo; case "in_water" -> c.naAgua; case "on_ground" -> c.noChao;
            case "cooldown" -> c.recarga; case "fishing" -> c.pescando;
            default -> false;
        };
    }

    private void bracos(Gxi.Estado es, float dt) {
        var b = es != null && es.bracos != null ? es.bracos : g.bracosPadrao;
        if (b != null) bracos = b;
        duasMaos=false;bracoEsquerdoTem=false;
        float quer = b != null && b.temTerceira ? 1 : 0;
        float passo = dt / Math.max(.05f, duracaoBlend);
        pesoBraco = quer > pesoBraco ? Math.min(quer, pesoBraco + passo) : Math.max(quer, pesoBraco - passo);
        if (bracos != null && bracos.temTerceira) {
            bracoDireitoTem = bracos.direito != null;
            bracoEsquerdoTem = bracos.esquerdo != null;
            if (bracoDireitoTem) System.arraycopy(bracos.direito, 0, braco, 0, 3);
            if (bracoEsquerdoTem) System.arraycopy(bracos.esquerdo, 0, braco, 3, 3);
            braco[6] = bracos.giroCorpo;
            // ossos virtuais animados somam à pose fixa (graus de ModelPart), já misturados pela transição de estado
            if (bracoDireitoTem && g.ossoBracoD >= 0) for (int e = 0; e < 3; e++) braco[e] += fim[g.ossoBracoD * 9 + e];
            if (bracoEsquerdoTem && g.ossoBracoE >= 0) for (int e = 0; e < 3; e++) braco[3 + e] += fim[g.ossoBracoE * 9 + e];
            if (g.ossoCorpo >= 0) braco[6] += fim[g.ossoCorpo * 9 + 1];
            duasMaos = bracos.duasMaos;
            mira = bracos.mira;
        }
        braco[7] = pesoBraco;
    }

    /** Pose do estado sem transição (GUI, chão, moldura): tempo global. */
    /** Sem dono: verdadeiro quando a pose parada muda com o tempo a ponto de aparecer no espaço do inventário. */
    boolean vivo = true;
    /** Pontos da interface (um espaço tem 16). Com escala 3 na tela equivale a um quarto de pixel. */
    private static final float VISIVEL = .08f;
    private static final int AMOSTRAS = 24;

    private boolean mexe(Gxi.Anim a) {
        if ("vanilla_clock".equals(g.modelo) || g.id.equals("recuperacao") || g.id.equals("bussola")) return true;
        if (a == null || !a.loop || a.porProgresso || !a.mexe()) return false;
        var tela = g.display[net.minecraft.world.item.ItemDisplayContext.GUI.ordinal()];
        float escala = tela == null ? 1 : Math.max(Math.abs(tela.scale().x()), Math.max(Math.abs(tela.scale().y()), Math.abs(tela.scale().z())));
        var caixas = new float[ossos.length][];
        for (int i = 0; i < ossos.length; i++) {
            float[] m = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            for (var d : new float[][] {g.quads[i], g.quadsLuz[i], g.quadsTransl[i]})
                for (int q = 0; q < d.length; q += Gxi.QUAD) for (int v = q + 3; v < q + Gxi.QUAD; v += 5)
                    for (int e = 0; e < 3; e++) { m[e] = Math.min(m[e], d[v + e]); m[e + 3] = Math.max(m[e + 3], d[v + e]); }
            if (m[0] <= m[3]) caixas[i] = m;
        }
        var primeira = new org.joml.Vector3f[ossos.length * 8];
        var p = new org.joml.Vector3f();
        for (int s = 0; s < AMOSTRAS; s++) {
            repouso(fim);
            amostrar(a, a.comprimento * s / AMOSTRAS, fim);
            montar();
            for (int i = 0; i < ossos.length; i++) if (caixas[i] != null) for (int k = 0; k < 8; k++) {
                var m = caixas[i];
                ossos[i].transformPosition(p.set(m[(k & 1) * 3], m[(k >> 1 & 1) * 3 + 1], m[(k >> 2) * 3 + 2]));
                if (s == 0) primeira[i * 8 + k] = new org.joml.Vector3f(p);
                else if (p.distance(primeira[i * 8 + k]) * escala > VISIVEL) return true;
            }
        }
        return false;
    }

    void estatico(Gxi novo, int qual, float tempo,Contexto c) {
        if (novo != g) {
            preparar(novo);
            int n = qual >= 0 ? g.estados[qual].anim : -1;
            vivo = mexe(n >= 0 ? g.anims[n] : null);
        }
        // Quem não se mexe à vista fica sempre na mesma pose, para o ícone guardado não depender da hora em que foi feito.
        if (!vivo) tempo = qual >= 0 && g.estados[qual].anim >= 0 && !g.anims[g.estados[qual].anim].loop ? Float.MAX_VALUE : 0;
        var es = qual >= 0 ? g.estados[qual] : null;
        repouso(fim);
        Arrays.fill(brilho, 0);
        if (es != null && es.anim >= 0) {
            var a = g.anims[es.anim];
            float tt = a.porProgresso ? 0 : a.loop ? tempo % a.comprimento : Math.min(tempo, a.comprimento);
            amostrar(a, tt, fim);
        }
        if(Pegada.arco(g.id)){
            // Primeiro a mão alcança o ponto de contato, depois surge a flecha.
            encaixou=c.usando && duasMaos && apoio>.985f && levantar>=.947f;
        }
        equipamento(c);
        montar();
    }
    private void equipamento(Contexto c) {
        if(g.id.equals("balde_oficina")||g.id.equals("balde_abissal")){
            comAgua=Vanilla3D.cheio(g,c.pilha);
            float nivel=comAgua?1:0;
            if(estado>=0&&chave>=0){
                String nome=g.estados[estado].nome;
                if(comAgua&&nome.equals("uso_1"))nivel=Math.clamp((progresso-.26f)/.24f,0f,1f);
                if(!comAgua&&nome.equals("uso_0"))nivel=1-Math.clamp((progresso-.27f)/.18f,0f,1f);
            }
            if(nivel<1)for(int i=0;i<g.ossoNome.length;i++)if("agua_lab".equals(g.ossoNome[i]))
                {if(nivel<=0)fim[i*9+6]=fim[i*9+7]=fim[i*9+8]=0;
                 else fim[i*9+4]-=(1-nivel)*(g.id.equals("balde_oficina")?4.3f:.1f);}
            return;
        }
        if ("vanilla_clock".equals(g.modelo)) {
            var mundo=net.minecraft.client.Minecraft.getInstance().level;
            if(mundo==null)return;
            // Amanhecer às 6h. Cada mil ticks representa uma hora no mostrador.
            float hora=(Math.floorMod(mundo.getOverworldClockTime(),24000L)+6000)/1000f;
            if(!mundo.dimension().equals(net.minecraft.world.level.Level.OVERWORLD))
                hora=(mundo.getGameTime()%120)/10f;
            for(int i=0;i<g.ossoNome.length;i++){
                if("horas".equals(g.ossoNome[i]))fim[i*9+2]=net.minecraft.util.Mth.wrapDegrees(-58f-hora*30f);
                if("minutos".equals(g.ossoNome[i]))fim[i*9+2]=net.minecraft.util.Mth.wrapDegrees(25f-hora*360f);
            }
            return;
        }
        boolean rec=g.id.equals("recuperacao");
        if(!rec&&!g.id.equals("bussola"))return;
        var p=c.dono instanceof net.minecraft.world.entity.player.Player dono?dono:net.minecraft.client.Minecraft.getInstance().player;
        if(p==null)return;
        var dest=rec?p.getLastDeathLocation().orElse(null):p.level().getRespawnData().globalPos();
        if ("vanilla_compass".equals(g.modelo)) {
            var magnetita=c.pilha.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            if(magnetita!=null)dest=magnetita.target().orElse(null);
        }
        double dx=dest==null?0:dest.pos().getX()+.5-p.getX(),dz=dest==null?0:dest.pos().getZ()+.5-p.getZ();
        float alvo=dest==null||!p.level().dimension().equals(dest.dimension())||dx*dx+dz*dz<.00001?
            ((p.tickCount+Itens3D.parcial())*12f)%360f:
            (float)Math.toDegrees(Math.atan2(-dx,dz))-p.getYRot();
        direcao=net.minecraft.util.Mth.wrapDegrees(alvo);
        for(int i=0;i<g.ossoNome.length;i++)if((rec?"vetor":"agulha").equals(g.ossoNome[i])){
            fim[i*9+(rec?2:1)]=rec?-direcao:direcao;
            break;
        }
    }

    // ------------------------------------------------------------------ amostragem e matrizes

    static void amostrar(Gxi.Anim a, float t, float[] saida) {
        for (var c : a.canais) {
            int o = c.osso * 9 + c.tipo * 3;
            int n = c.t.length, i = 0;
            if (t <= c.t[0]) { copiar(c.v, 0, saida, o, c.tipo); continue; }
            if (t >= c.t[n - 1]) { copiar(c.v, n - 1, saida, o, c.tipo); continue; }
            while (i < n - 2 && t >= c.t[i + 1]) i++;
            float span = c.t[i + 1] - c.t[i], k = span <= 0 ? 1 : (t - c.t[i]) / span;
            byte a0 = c.interp[i], a1 = c.interp[i + 1];
            for (int e = 0; e < 3; e++) {
                float p1 = c.v[i * 3 + e], p2 = c.v[(i + 1) * 3 + e], r;
                if (a0 == 1 || a1 == 1) {
                    float p0 = i > 0 ? c.v[(i - 1) * 3 + e] : p1, p3 = i + 2 < n ? c.v[(i + 2) * 3 + e] : p2;
                    float k2 = k * k, k3 = k2 * k;
                    r = .5f * (2 * p1 + (-p0 + p2) * k + (2 * p0 - 5 * p1 + 4 * p2 - p3) * k2 + (-p0 + 3 * p1 - 3 * p2 + p3) * k3);
                } else if (a0 == 2) r = p1;
                else r = p1 + (p2 - p1) * k;
                saida[o + e] = r;
            }
        }
    }

    private static void copiar(float[] v, int i, float[] saida, int o, int tipo) {
        saida[o] = v[i * 3];
        saida[o + 1] = v[i * 3 + 1];
        saida[o + 2] = v[i * 3 + 2];
    }

    /** M = pai · T(pivô + posição) · R(repouso + animação, ZYX) · S · T(-pivô); px do modelo. */
    void montar() {
        final float r = Gxi.RAD;
        for (int k = 0; k < g.ordem.length; k++) {
            int i = g.ordem[k], p = g.pai[i], o = i * 9;
            float px = g.pivo[i * 3], py = g.pivo[i * 3 + 1], pz = g.pivo[i * 3 + 2];
            var m = ossos[i];
            if (p >= 0) m.set(ossos[p]); else m.identity();
            // convenção do painel de animação do Blockbench: rotação (-x, -y, z) e posição (-x, y, z)
            m.translate(px - fim[o + 3], py + fim[o + 4], pz + fim[o + 5])
                .rotateZYX(g.repouso[i * 3 + 2] + fim[o + 2] * r, g.repouso[i * 3 + 1] - fim[o + 1] * r, g.repouso[i * 3] - fim[o] * r)
                .scale(fim[o + 6], fim[o + 7], fim[o + 8])
                .translate(-px, -py, -pz);
            if (!g.ossoVisivel[i]) m.scale(0);
            if(!encaixou && Pegada.arco(g.id)){
                int n=g.locator("nock");
                if(n>=0 && i==g.locOsso[n]){
                    // Recolher a malha no próprio encaixe preserva o alvo da mão em ambas as câmeras.
                    m.translate(g.locPos[n*3],g.locPos[n*3+1],g.locPos[n*3+2]).scale(0);
                }
            }
        }
    }
}
