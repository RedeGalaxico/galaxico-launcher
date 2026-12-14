package br.com.galaxico.cliente.itens;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Modelo .gxi (formato gxi/1) já pronto para desenhar: malha por osso, animações, estados e efeitos. */
public final class Gxi {
    /** Quad: normal (3) + 4 vértices (x, y, z, u, v), em pixels de modelo. Mesmo formato do Modelo das armaduras. */
    static final int QUAD = 23;
    static final float RAD = (float) Math.PI / 180;
    /** Índice extra de display para o item em voo (contexto NONE do ItemDisplay de voo/*). */
    static final int VOO = ItemDisplayContext.values().length;

    public record Regra(Identifier itemModel, Seletor quando) {}

    static final class Canal {
        int osso, tipo; // 0 rotação, 1 posição, 2 escala
        float[] t, v;
        byte[] interp; // 0 linear, 1 smooth, 2 step
    }

    static final class Anim {
        String nome;
        float comprimento = 1, blend = -1;
        boolean loop, porProgresso;
        Canal[] canais = new Canal[0];
        float[] eventoT = new float[0];
        String[] eventoAcao = new String[0];
        boolean mexe() { return canais.length > 0; }
    }

    static final class Bracos {
        // terceira pessoa (graus de ModelPart)
        float[] direito, esquerdo;
        float giroCorpo;
        boolean duasMaos, mira, temTerceira, somar;
        // primeira pessoa
        float[] fpTrans, fpRot;
        int fpMaoVisivel = -1, fpOutraVisivel = -1; // -1 = padrão
        int fpMaoAncora = -1, fpOutraAncora = -1;
        boolean temPrimeira;
    }

    static final class Estado {
        String nome;
        float prioridade, blend = -1, velocidade = 1;
        Seletor quando;
        Expr progresso;
        int anim = -1, entrada = -1, saida = -1;
        int[] fx = new int[0];
        Bracos bracos;
        boolean mira;
    }

    enum TipoFx { PARTICLES, TRAIL, GLOW, RETICLE, BEAM, RING, TRAJECTORY, LIGHT }

    static final class Fx {
        String nome;
        TipoFx tipo;
        int ancora = -1, ancora2 = -1, osso = -1;
        int cor = 0xFFFFFFFF, cor2 = 0;
        float[] quantos = {8, 8}, tamanho = {.06f, .1f}, vida = {8, 14}, raio = {.1f, 1.2f};
        float velocidade = .1f, espalha = .15f, gravidade = 0, arrasto = .9f, taxa = -1, largura = .2f;
        float de = .4f, ate = 1, duracao = .5f, alcance = 32;
        boolean brilha = true, repete;
        String estilo = "cross", projetil = null;
        float projVel = -1, projGrav = -1, projArrasto = -1;
        int impulso = -1;
        /** -1 = sem during; >=0 índice de estado; -2 always; -3.. seletor booleano. */
        int durante = -1;
        String duranteSeletor;
        Seletor quando;
        boolean continuo() {
            return switch (tipo) { case TRAIL, RETICLE, BEAM, TRAJECTORY, LIGHT -> true; case GLOW -> repete; default -> false; };
        }
    }

    record Vestir(int lugar, Matrix4f ajuste) {}

    public final String id, origem;
    public final List<Regra> regras = new ArrayList<>();
    final Identifier textura, emissiva;
    final float tw, th;
    final String[] ossoNome;
    final int[] pai, ordem, ancoraOsso; // ancoraOsso: parte do corpo (peça vestida) ou -1
    final float[] pivo, repouso; // repouso em radianos
    final float[][] quads, quadsLuz, quadsTransl; // quadsTransl: faces translúcidas (campos de energia), sempre acesas
    final boolean[] ossoVisivel;
    final String[] locNome;
    final float[] locPos;
    final int[] locOsso;
    final float escalaTerceira;
    final ItemTransform[] display = new ItemTransform[VOO + 1];
    final boolean[] vanilla = new boolean[VOO + 1];
    final Estado[] estados;
    final Anim[] anims;
    final Fx[] fx;
    final Bracos bracosPadrao;
    final Vestir vestir;
    final Matrix4f[] encaixes = new Matrix4f[4];
    final Vector3fc[] extremos;
    final int limiteFx;
    final boolean animado, temLuz, temTransl;
    /** Ossos virtuais: __fp (o mod assume a 1ª pessoa), __braco_d / __braco_e / __corpo (somam à pose de arms.third). */
    final int ossoFp, ossoBracoD, ossoBracoE, ossoCorpo, ossoTp;

    private final Map<String, Integer> ossoIdx = new HashMap<>(), animIdx = new HashMap<>(), fxIdx = new HashMap<>(),
        estadoIdx = new HashMap<>(), locIdx = new HashMap<>();

    int locator(String nome) { return nome == null ? -1 : locIdx.getOrDefault(nome, -1); }
    int estado(String nome) { return estadoIdx.getOrDefault(nome, -1); }

    // ------------------------------------------------------------------ leitura

    private static float f(JsonObject o, String k, float padrao) {
        var e = o.get(k);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsFloat() : padrao;
    }

    private static boolean b(JsonObject o, String k, boolean padrao) {
        var e = o.get(k);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : padrao;
    }

    private static String s(JsonObject o, String k) {
        var e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    static float[] vec(JsonElement e, int n, float padrao) {
        var r = new float[n];
        Arrays.fill(r, padrao);
        if (e != null && e.isJsonArray()) {
            var a = e.getAsJsonArray();
            for (int i = 0; i < Math.min(n, a.size()); i++) r[i] = a.get(i).getAsFloat();
        }
        return r;
    }

    /** Número ou [min, max]. */
    private static float[] faixa(JsonObject o, String k, float[] padrao) {
        var e = o.get(k);
        if (e == null) return padrao;
        if (e.isJsonArray()) { var v = vec(e, 2, 0); return new float[]{Math.min(v[0], v[1]), Math.max(v[0], v[1])}; }
        float x = e.getAsFloat();
        return new float[]{x, x};
    }

    static int cor(String c, int padrao) {
        if (c == null || !c.startsWith("#")) return padrao;
        var h = c.substring(1);
        try {
            if (h.length() == 3) h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2);
            if (h.length() == 6) return 0xFF000000 | Integer.parseInt(h, 16);
            if (h.length() == 8) return (int) Long.parseLong(h, 16);
        } catch (NumberFormatException ignorado) { }
        return padrao;
    }

    private static Identifier recurso(String r) {
        if (r == null) return null;
        try { return Identifier.parse(r); } catch (RuntimeException e) { return null; }
    }

    Gxi(JsonObject j, String origem) {
        this.origem = origem;
        if (!"gxi/1".equals(s(j, "format"))) throw new IllegalArgumentException("format diferente de gxi/1");
        id = s(j, "id") == null ? origem : s(j, "id");
        textura = recurso(s(j, "texture"));
        if (textura == null) throw new IllegalArgumentException("texture ausente");
        emissiva = recurso(s(j, "emissive"));
        var ts = vec(j.get("texture_size"), 2, 16);
        tw = ts[0] <= 0 ? 16 : ts[0];
        th = ts[1] <= 0 ? 16 : ts[1];
        limiteFx = (int) f(j, "fx_limit", 96);

        // ossos em ordem topológica (pai antes do filho)
        var lista = j.getAsJsonArray("bones");
        int n = lista == null ? 0 : lista.size();
        var objs = new JsonObject[n];
        for (int i = 0; i < n; i++) {
            objs[i] = lista.get(i).getAsJsonObject();
            ossoIdx.putIfAbsent(s(objs[i], "name"), i);
        }
        ossoNome = new String[n];
        pai = new int[n];
        ordem = new int[n];
        ancoraOsso = new int[n];
        pivo = new float[n * 3];
        repouso = new float[n * 3];
        quads = new float[n][];
        quadsLuz = new float[n][];
        quadsTransl = new float[n][];
        ossoVisivel = new boolean[n];
        var feito = new boolean[n];
        int k = 0;
        for (int passada = 0; passada <= n && k < n; passada++) {
            for (int i = 0; i < n; i++) {
                if (feito[i]) continue;
                Integer p = ossoIdx.get(s(objs[i], "parent"));
                if (p != null && p != i && !feito[p] && passada < n) continue; // pai ainda não saiu
                feito[i] = true;
                ordem[k++] = i;
            }
        }
        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE}, max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        boolean luz = false, transl = false;
        for (int i = 0; i < n; i++) {
            var o = objs[i];
            ossoNome[i] = s(o, "name");
            Integer p = ossoIdx.get(s(o, "parent"));
            pai[i] = p == null || p == i ? -1 : p;
            var pv = vec(o.get("pivot"), 3, 0);
            var rt = vec(o.get("rotation"), 3, 0);
            for (int a = 0; a < 3; a++) { pivo[i * 3 + a] = pv[a]; repouso[i * 3 + a] = rt[a] * RAD; }
            ossoVisivel[i] = b(o, "visible", true);
            ancoraOsso[i] = parteDoCorpo(s(o, "attach"));
            boolean ossoLuz = b(o, "emissive", false);
            var fosco = new ArrayList<float[]>();
            var aceso = new ArrayList<float[]>();
            var vidro = new ArrayList<float[]>();
            var cubos = o.getAsJsonArray("cubes");
            if (cubos != null) for (var ce : cubos) {
                var c = ce.getAsJsonObject();
                boolean cuboLuz = ossoLuz || b(c, "emissive", false);
                cubo(c, cuboLuz, fosco, aceso, vidro, min, max);
            }
            quads[i] = juntar(fosco);
            quadsLuz[i] = juntar(aceso);
            quadsTransl[i] = juntar(vidro);
            luz |= quadsLuz[i].length > 0;
            transl |= quadsTransl[i].length > 0;
        }
        temLuz = luz;
        temTransl = transl;
        // ossos virtuais (sem cubos): 1ª pessoa própria e braços/tronco animados em 3ª pessoa
        ossoFp = ossoIdx.getOrDefault("__fp", -1);
        ossoBracoD = ossoIdx.getOrDefault("__braco_d", -1);
        ossoBracoE = ossoIdx.getOrDefault("__braco_e", -1);
        ossoCorpo = ossoIdx.getOrDefault("__corpo", -1);
        ossoTp = ossoIdx.getOrDefault("__tp", -1);
        if (min[0] > max[0]) { min = new float[]{0, 0, 0}; max = new float[]{16, 16, 16}; }
        extremos = new Vector3fc[8];
        for (int c = 0; c < 8; c++) extremos[c] = new Vector3f((c & 1) == 0 ? min[0] : max[0], (c & 2) == 0 ? min[1] : max[1], (c & 4) == 0 ? min[2] : max[2]).div(16);

        // locators
        var locs = j.getAsJsonObject("locators");
        int nl = locs == null ? 0 : locs.size();
        locNome = new String[nl];
        locPos = new float[nl * 3];
        locOsso = new int[nl];
        if (locs != null) {
            int i = 0;
            for (var e : locs.entrySet()) {
                locNome[i] = e.getKey();
                locIdx.put(e.getKey(), i);
                float[] pos;
                int osso = -1;
                if (e.getValue().isJsonObject()) {
                    var lo = e.getValue().getAsJsonObject();
                    pos = vec(lo.get("pos"), 3, 0);
                    osso = ossoIdx.getOrDefault(s(lo, "bone"), -1);
                } else pos = vec(e.getValue(), 3, 0);
                System.arraycopy(pos, 0, locPos, i * 3, 3);
                locOsso[i] = osso >= 0 ? osso : ossoPerto(objs, pos);
                i++;
            }
        }

        // display e contextos
        var disp = j.getAsJsonObject("display");
        escalaTerceira=disp!=null&&disp.has("thirdperson_righthand")?vec(disp.getAsJsonObject("thirdperson_righthand").get("scale"),3,1)[0]:1;
        for (var ctx : ItemDisplayContext.values()) display[ctx.ordinal()] = transformacao(disp, nomeDisplay(ctx));
        display[VOO] = transformacao(disp, "thrown");
        var ctxs = j.getAsJsonObject("contexts");
        if (ctxs != null) for (var e : ctxs.entrySet()) {
            boolean v = "vanilla".equals(e.getValue().getAsString());
            for (int c : contextos(e.getKey())) vanilla[c] = v;
        }

        // animações
        var an = j.getAsJsonObject("animations");
        anims = new Anim[an == null ? 0 : an.size()];
        if (an != null) {
            int i = 0;
            for (var e : an.entrySet()) {
                animIdx.put(e.getKey(), i);
                anims[i++] = anim(e.getKey(), e.getValue().getAsJsonObject());
            }
        }
        boolean mexe = false;
        for (var a : anims) mexe |= a.mexe();
        animado = mexe;

        // efeitos (índices de estado resolvidos depois)
        var fl = j.getAsJsonObject("fx");
        fx = new Fx[fl == null ? 0 : fl.size()];
        if (fl != null) {
            int i = 0;
            for (var e : fl.entrySet()) { fxIdx.put(e.getKey(), i); fx[i++] = efeito(e.getKey(), e.getValue().getAsJsonObject()); }
        }

        // estados, por prioridade (maior primeiro; empate pela ordem do arquivo)
        var st = j.getAsJsonObject("states");
        var tmp = new ArrayList<Estado>();
        var arms = j.getAsJsonObject("arms");
        if (st != null) for (var e : st.entrySet()) {
            var o = e.getValue().getAsJsonObject();
            var es = new Estado();
            es.nome = e.getKey();
            es.prioridade = f(o, "priority", 0);
            es.blend = f(o, "blend", -1);
            es.velocidade = f(o, "speed", 1);
            var w = o.getAsJsonObject("when");
            es.quando = Seletor.de(w);
            es.mira = w != null && (b(w, "using", false) || b(w, "blocking", false));
            es.progresso = s(o, "progress") == null ? null : Expr.ler(s(o, "progress"));
            es.anim = animIdx.getOrDefault(s(o, "anim"), -1);
            es.entrada = animIdx.getOrDefault(s(o, "enter"), -1);
            es.saida = animIdx.getOrDefault(s(o, "exit"), -1);
            var lf = o.getAsJsonArray("fx");
            if (lf != null) {
                var ids = new ArrayList<Integer>();
                for (var x : lf) { Integer q = fxIdx.get(x.getAsString()); if (q != null) ids.add(q); }
                es.fx = ids.stream().mapToInt(Integer::intValue).toArray();
            }
            if (arms != null && arms.has(e.getKey())) es.bracos = bracos(arms.getAsJsonObject(e.getKey()), es.mira);
            tmp.add(es);
        }
        tmp.sort((a, c) -> Float.compare(c.prioridade, a.prioridade));
        estados = tmp.toArray(new Estado[0]);
        for (int i = 0; i < estados.length; i++) estadoIdx.put(estados[i].nome, i);
        bracosPadrao = arms != null && arms.has("default") ? bracos(arms.getAsJsonObject("default"), false) : null;
        if (fl != null) for (int i = 0; i < fx.length; i++) {
            var d = s(fl.getAsJsonObject(fx[i].nome), "during");
            if (d == null) continue;
            if (d.equals("always")) fx[i].durante = -2;
            else if (estadoIdx.containsKey(d)) fx[i].durante = estadoIdx.get(d);
            else { fx[i].durante = -3; fx[i].duranteSeletor = d; }
        }

        // regras de match
        var m = j.getAsJsonArray("match");
        if (m != null) for (var e : m) {
            var o = e.getAsJsonObject();
            var im = recurso(s(o, "item_model"));
            if (im != null) regras.add(new Regra(im, Seletor.de(o.getAsJsonObject("when"))));
        }
        if (regras.isEmpty()) throw new IllegalArgumentException("match vazio");

        // peça vestida
        var wo = j.getAsJsonObject("worn");
        if (wo != null) {
            int lugar = switch (String.valueOf(s(wo, "slot"))) { case "head" -> 0; case "chest" -> 1; case "legs" -> 2; case "feet" -> 3; default -> -1; };
            var t = vec(wo.get("translation"), 3, 0);
            var r = vec(wo.get("rotation"), 3, 0);
            var sc = vec(wo.get("scale"), 3, 1);
            // espaço do .gxi (Blockbench: y para cima, origem nos pés) -> espaço do boneco (y para baixo, origem no pescoço)
            var ajuste = new Matrix4f().translate(0, 24, 0).rotateZ((float) Math.PI)
                .translate(t[0], t[1], t[2]).rotateZYX(r[2] * RAD, r[1] * RAD, r[0] * RAD).scale(sc[0], sc[1], sc[2]);
            vestir = lugar < 0 ? null : new Vestir(lugar, ajuste);
            if(lugar==3){
                String[] bases={"pe_d","pe_e","canela_d","canela_e"};
                for(int encaixe=0;encaixe<bases.length;encaixe++){
                    int id=locator(bases[encaixe]);
                    if(id<0||locOsso[id]<0)continue;
                    int o=id*3;
                    var centro=ajuste.transformPosition(new Vector3f(locPos[o],locPos[o+1],locPos[o+2]));
                    encaixes[encaixe]=new Matrix4f().translation(-centro.x,-centro.y,-centro.z).mul(ajuste);
                    ancoraOsso[locOsso[id]]=6+encaixe;
                }
            }
        } else vestir = null;
    }

    /** 0 cabeça, 1 corpo, 2 braço D, 3 braço E, 4 perna D, 5 perna E (ordem do Desenho das armaduras). */
    static int parteDoCorpo(String nome) {
        if (nome == null) return -1;
        return switch (nome) {
            case "head" -> 0; case "body" -> 1; case "right_arm" -> 2; case "left_arm" -> 3; case "right_leg" -> 4; case "left_leg" -> 5;
            default -> -1;
        };
    }

    private int ossoPerto(JsonObject[] objs, float[] p) {
        int melhor = ordem.length > 0 ? ordem[0] : -1;
        float dist = Float.MAX_VALUE;
        for (int i = 0; i < objs.length; i++) {
            var cubos = objs[i].getAsJsonArray("cubes");
            if (cubos == null) continue;
            for (var ce : cubos) {
                var c = ce.getAsJsonObject();
                var a = vec(c.get("from"), 3, 0);
                var z = vec(c.get("to"), 3, 0);
                float d = 0;
                for (int e = 0; e < 3; e++) {
                    float lo = Math.min(a[e], z[e]), hi = Math.max(a[e], z[e]);
                    float fora = p[e] < lo ? lo - p[e] : p[e] > hi ? p[e] - hi : 0;
                    d += fora * fora;
                }
                if (d < dist) { dist = d; melhor = i; }
            }
        }
        return melhor;
    }

    static String nomeDisplay(ItemDisplayContext c) {
        return switch (c) {
            case THIRD_PERSON_LEFT_HAND -> "thirdperson_lefthand"; case THIRD_PERSON_RIGHT_HAND -> "thirdperson_righthand";
            case FIRST_PERSON_LEFT_HAND -> "firstperson_lefthand"; case FIRST_PERSON_RIGHT_HAND -> "firstperson_righthand";
            case HEAD -> "head"; case GUI -> "gui"; case GROUND -> "ground"; case FIXED -> "fixed"; case ON_SHELF -> "on_shelf";
            default -> "none";
        };
    }

    private static int[] contextos(String k) {
        int tl = ItemDisplayContext.THIRD_PERSON_LEFT_HAND.ordinal(), tr = ItemDisplayContext.THIRD_PERSON_RIGHT_HAND.ordinal();
        int fl = ItemDisplayContext.FIRST_PERSON_LEFT_HAND.ordinal(), fr = ItemDisplayContext.FIRST_PERSON_RIGHT_HAND.ordinal();
        return switch (k) {
            case "firstperson" -> new int[]{fl, fr};
            case "thirdperson" -> new int[]{tl, tr};
            case "hand" -> new int[]{fl, fr, tl, tr};
            case "thrown" -> new int[]{VOO};
            default -> {
                for (var c : ItemDisplayContext.values()) if (nomeDisplay(c).equals(k)) yield new int[]{c.ordinal()};
                yield new int[0];
            }
        };
    }

    private static ItemTransform transformacao(JsonObject disp, String nome) {
        if (disp == null || !disp.has(nome)) return null;
        var o = disp.getAsJsonObject(nome);
        var r = vec(o.get("rotation"), 3, 0);
        var t = vec(o.get("translation"), 3, 0);
        var s = vec(o.get("scale"), 3, 1);
        for (int i = 0; i < 3; i++) { t[i] = Math.clamp(t[i], -80, 80) / 16; s[i] = Math.clamp(s[i], -4, 4); }
        return new ItemTransform(new Vector3f(r[0], r[1], r[2]), new Vector3f(t[0], t[1], t[2]), new Vector3f(s[0], s[1], s[2]));
    }

    private static float[] juntar(List<float[]> l) {
        var r = new float[l.size() * QUAD];
        for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, r, i * QUAD, QUAD);
        return r;
    }

    // cantos de cada face: TL, BL, BR, TR (visto de fora), em índices de (x0|x1, y0|y1, z0|z1)
    private static final String[] FACES = {"north", "south", "east", "west", "up", "down"};
    private static final int[][][] CANTOS = {
        {{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}}, // north: esquerda = leste
        {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}}, // south
        {{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}}, // east
        {{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}}, // west
        {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}}, // up: topo da textura = norte
        {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}}, // down: topo da textura = sul
    };
    private static final float[][] NORMAIS = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};


    // As faces planas, os doze chanfros e os oito cantos são criados só ao carregar o recurso.
    private static float[] canto(float[] q, int i) {
        int p=3+5*i;
        return new float[]{q[p],q[p+1],q[p+2],q[p+3]*.91f+q[6+5*((i+2)%4)]*.09f,q[p+4]*.91f+q[7+5*((i+2)%4)]*.09f};
    }
    private static void poligono(List<float[]> destino,Vector3f n,float[] a,float[] b,float[] c,float[] d) {
        var ab=new Vector3f(b[0]-a[0],b[1]-a[1],b[2]-a[2]);
        var ac=new Vector3f(c[0]-a[0],c[1]-a[1],c[2]-a[2]);
        if(ab.cross(ac).dot(n)<0){var temp=b;b=d;d=temp;}
        var quad=new float[QUAD];
        quad[0]=n.x;quad[1]=n.y;quad[2]=n.z;
        int p=3;
        for(var item:new float[][]{a,b,c,d}){
            System.arraycopy(item,0,quad,p,3);
            // Uma única ilha UV por chanfro para não interpolar entre faces distantes no atlas.
            quad[p+3]=a[3];quad[p+4]=a[4];p+=5;
        }
        destino.add(quad);
    }
    private static void acabamento(float[][] planos,float largura,List<float[]> opacos) {
        float[][][] cantos=new float[8][3][];
        Vector3f[][] ns=new Vector3f[8][3];
        for(int face=0;face<6;face++){
            var q=planos[face];
            int eixo=face<2?2:face<4?0:1;
            for(int i=0;i<4;i++){
                var k=CANTOS[face][i];int id=(k[0]<<0)|(k[1]<<1)|(k[2]<<2);
                var a=canto(q,i);cantos[id][eixo]=a;
                ns[id][eixo]=new Vector3f(q[0],q[1],q[2]);
            }
        }
        for(int id=0;id<8;id++){
            var ns1=ns[id];var c=cantos[id];
            for(int axis=0;axis<3;axis++){
                var delta=new Vector3f(ns1[(axis+1)%3]).add(ns1[(axis+2)%3]).mul(largura);
                c[axis][0]-=delta.x;c[axis][1]-=delta.y;c[axis][2]-=delta.z;
            }
        }
        for(int face=0;face<6;face++){
            var q=planos[face];int axis=face<2?2:face<4?0:1;
            for(int i=0;i<4;i++){
                var k=CANTOS[face][i];int id=k[0]|k[1]<<1|k[2]<<2;
                System.arraycopy(cantos[id][axis],0,q,3+i*5,3);
            }
        }
        for(int id=0;id<8;id++){
            var c=cantos[id];var n=ns[id];
            poligono(opacos,new Vector3f(n[0]).add(n[1]).add(n[2]).normalize(),c[0],c[1],c[2],c[2]);
            for(int axis=0;axis<3;axis++)if((id&(1<<axis))==0){
                int a=(axis+1)%3,b=(axis+2)%3;var d=cantos[id|(1<<axis)];
                poligono(opacos,new Vector3f(n[a]).add(n[b]).normalize(),c[a],c[b],d[b],d[a]);
            }
        }
    }


    private void cubo(JsonObject c, boolean luzCubo, List<float[]> fosco, List<float[]> aceso, List<float[]> vidro, float[] min, float[] max) {
        boolean vidroCubo = b(c, "translucent", false);
        var de = vec(c.get("from"), 3, 0);
        var ate = vec(c.get("to"), 3, 0);
        float infla = f(c, "inflate", 0);
        float[] x = {Math.min(de[0], ate[0]) - infla, Math.max(de[0], ate[0]) + infla};
        float[] y = {Math.min(de[1], ate[1]) - infla, Math.max(de[1], ate[1]) + infla};
        float[] z = {Math.min(de[2], ate[2]) - infla, Math.max(de[2], ate[2]) + infla};
        var rot = vec(c.get("rotation"), 3, 0);
        var pv = vec(c.get("pivot"), 3, 0);
        Matrix4f giro = null;
        if (rot[0] != 0 || rot[1] != 0 || rot[2] != 0)
            giro = new Matrix4f().translate(pv[0], pv[1], pv[2]).rotateZYX(rot[2] * RAD, rot[1] * RAD, rot[0] * RAD).translate(-pv[0], -pv[1], -pv[2]);
        boolean espelho = b(c, "mirror", false);
        var faces = c.getAsJsonObject("faces");
        if (faces == null) return;
        var p = new Vector3f();
        float menor=Math.min(x[1]-x[0],Math.min(y[1]-y[0],z[1]-z[0]));
        float maior=Math.max(x[1]-x[0],Math.max(y[1]-y[0],z[1]-z[0]));
        boolean bisel=!luzCubo&&!vidroCubo&&faces.size()==6&&menor>.54f&&maior>1.42f;
        float[][] planos=new float[6][];
        for (int fi = 0; fi < 6; fi++) {
            if (!faces.has(FACES[fi]) || !faces.get(FACES[fi]).isJsonObject()) continue;
            var face = faces.getAsJsonObject(FACES[fi]);
            if (!face.has("uv")) continue;
            var uv = vec(face.get("uv"), 4, 0);
            if (espelho) { float t = uv[0]; uv[0] = uv[2]; uv[2] = t; }
            float[][] cantosUv = {{uv[0], uv[1]}, {uv[0], uv[3]}, {uv[2], uv[3]}, {uv[2], uv[1]}}; // TL, BL, BR, TR
            int voltas = ((int) f(face, "rotation", 0) / 90 % 4 + 4) % 4;
            var q = new float[QUAD];
            var n = new Vector3f(NORMAIS[fi][0], NORMAIS[fi][1], NORMAIS[fi][2]);
            if (giro != null) giro.transformDirection(n).normalize();
            q[0] = n.x; q[1] = n.y; q[2] = n.z;
            for (int v = 0; v < 4; v++) {
                var k = CANTOS[fi][v];
                p.set(x[k[0]], y[k[1]], z[k[2]]);
                if (giro != null) giro.transformPosition(p);
                var t = cantosUv[(v + voltas) % 4]; // girar a textura no sentido horário
                int o = 3 + v * 5;
                q[o] = p.x; q[o + 1] = p.y; q[o + 2] = p.z; q[o + 3] = t[0] / tw; q[o + 4] = t[1] / th;
                min[0] = Math.min(min[0], p.x); min[1] = Math.min(min[1], p.y); min[2] = Math.min(min[2], p.z);
                max[0] = Math.max(max[0], p.x); max[1] = Math.max(max[1], p.y); max[2] = Math.max(max[2], p.z);
            }
            if (vidroCubo || b(face, "translucent", false)) vidro.add(q);
            else (luzCubo || b(face, "emissive", false) ? aceso : fosco).add(q);
            planos[fi]=q;
            if(b(face,"emissive",false)||b(face,"translucent",false))bisel=false;
        }
        for(var plano:planos)if(plano==null)bisel=false;
        if(bisel)acabamento(planos,Math.min(.24f,menor*.087f),fosco);
    }

    private Anim anim(String nome, JsonObject o) {
        var a = new Anim();
        a.nome = nome;
        a.comprimento = Math.max(1e-3f, f(o, "length", 1));
        var lp = o.get("loop");
        a.loop = lp != null && lp.isJsonPrimitive() && lp.getAsJsonPrimitive().isBoolean() && lp.getAsBoolean();
        a.porProgresso = "progress".equals(s(o, "driver"));
        a.blend = f(o, "blend", -1);
        var canais = new ArrayList<Canal>();
        var bs = o.getAsJsonObject("bones");
        if (bs != null) for (var e : bs.entrySet()) {
            Integer osso = ossoIdx.get(e.getKey());
            if (osso == null || !e.getValue().isJsonObject()) continue;
            for (var ce : e.getValue().getAsJsonObject().entrySet()) {
                int tipo = switch (ce.getKey()) { case "rotation" -> 0; case "position" -> 1; case "scale" -> 2; default -> -1; };
                if (tipo < 0 || !ce.getValue().isJsonArray()) continue;
                JsonArray kfs = ce.getValue().getAsJsonArray();
                var c = new Canal();
                c.osso = osso;
                c.tipo = tipo;
                c.t = new float[kfs.size()];
                c.v = new float[kfs.size() * 3];
                c.interp = new byte[kfs.size()];
                for (int i = 0; i < kfs.size(); i++) {
                    var kf = kfs.get(i).getAsJsonArray();
                    c.t[i] = kf.get(0).getAsFloat();
                    var v = vec(kf.get(1), 3, tipo == 2 ? 1 : 0);
                    System.arraycopy(v, 0, c.v, i * 3, 3);
                    String in = kf.size() > 2 ? kf.get(2).getAsString() : "linear";
                    c.interp[i] = (byte) (in.equals("smooth") ? 1 : in.equals("step") ? 2 : 0);
                }
                // garante ordem crescente
                for (int i = 1; i < c.t.length; i++) if (c.t[i] < c.t[i - 1]) c.t[i] = c.t[i - 1];
                if (c.t.length > 0) canais.add(c);
            }
        }
        a.canais = canais.toArray(new Canal[0]);
        var ev = o.getAsJsonArray("events");
        if (ev != null) {
            a.eventoT = new float[ev.size()];
            a.eventoAcao = new String[ev.size()];
            for (int i = 0; i < ev.size(); i++) {
                var e = ev.get(i).getAsJsonArray();
                a.eventoT[i] = e.get(0).getAsFloat();
                a.eventoAcao[i] = e.get(1).getAsString();
            }
        }
        return a;
    }

    int fxIndice(String nome) { return fxIdx.getOrDefault(nome, -1); }

    private Fx efeito(String nome, JsonObject o) {
        var x = new Fx();
        x.nome = nome;
        try { x.tipo = TipoFx.valueOf(String.valueOf(s(o, "type")).toUpperCase()); } catch (IllegalArgumentException e) { x.tipo = TipoFx.LIGHT; }
        String anc = s(o, "anchor");
        if (x.tipo == TipoFx.BEAM && s(o, "from") != null) anc = s(o, "from");
        x.ancora = locator(anc);
        if ("feet".equals(anc) || "ground".equals(anc)) x.ancora = -2;
        x.ancora2 = locator(s(o, "anchor2"));
        if (x.tipo == TipoFx.BEAM && locator(s(o, "to")) >= 0) x.ancora2 = locator(s(o, "to"));
        x.osso = ossoIdx.getOrDefault(s(o, "bone"), -1);
        x.cor = cor(s(o, "color"), 0xFFFFFFFF);
        x.cor2 = cor(s(o, "color2"), x.cor);
        x.quantos = faixa(o, "count", x.tipo == TipoFx.RING ? new float[]{1, 1} : new float[]{8, 8});
        x.tamanho = faixa(o, "size", x.tamanho);
        x.vida = faixa(o, "life", x.tipo == TipoFx.TRAIL || x.tipo == TipoFx.RING ? new float[]{8, 8} : x.vida);
        x.raio = faixa(o, "radius", x.raio);
        x.velocidade = faixa(o, "speed", new float[]{.1f, .1f})[1];
        x.espalha = faixa(o, "spread", new float[]{.15f, .15f})[1];
        x.gravidade = faixa(o, "gravity", new float[]{0, 0})[1];
        x.arrasto = f(o, "drag", .92f);
        x.taxa = f(o, "rate", -1);
        x.largura = faixa(o, "width", new float[]{x.tipo == TipoFx.BEAM ? .06f : .2f, 0})[0];
        x.de = f(o, "from", .4f);
        x.ate = f(o, "to", 1);
        x.duracao = Math.max(.02f, faixa(o, "length", new float[]{.5f, .5f})[0]);
        x.repete = b(o, "loop", false);
        x.brilha = b(o, "glow", true);
        x.estilo = s(o, "style") == null ? (x.tipo == TipoFx.RETICLE ? "cross" : "") : s(o, "style");
        x.projetil = s(o, "projectile");
        if (x.projetil == null && "parallax".equals(x.estilo)) x.projetil = "parallax";
        x.projVel = f(o, "speed", -1);
        x.projGrav = f(o, "gravity", -1);
        x.projArrasto = f(o, "drag", -1);
        x.impulso = (int) f(o, "boost_ticks", -1);
        x.alcance = f(o, "max_distance", x.tipo == TipoFx.TRAJECTORY || x.tipo == TipoFx.RETICLE ? 144 : 32);
        x.quando = Seletor.de(o.getAsJsonObject("when"));
        return x;
    }

    private Bracos bracos(JsonObject o, boolean mira) {
        var r = new Bracos();
        var t = o.getAsJsonObject("third");
        if (t != null) {
            r.temTerceira = true;
            r.direito = t.has("right_arm") ? vec(t.get("right_arm"), 3, 0) : null;
            r.esquerdo = t.has("left_arm") ? vec(t.get("left_arm"), 3, 0) : null;
            r.giroCorpo = f(t, "body_yaw", 0);
            r.duasMaos = b(t, "two_handed", false);
            r.mira = b(t, "aim", mira);
            r.somar = "add".equals(s(t, "mode"));
        }
        var p = o.getAsJsonObject("first");
        if (p != null) {
            r.temPrimeira = true;
            var d = p.getAsJsonObject("right");
            if (d != null) {
                r.fpTrans = d.has("translation") ? vec(d.get("translation"), 3, 0) : null;
                r.fpRot = d.has("rotation") ? vec(d.get("rotation"), 3, 0) : null;
                if (d.has("visible")) r.fpMaoVisivel = b(d, "visible", true) ? 1 : 0;
                r.fpMaoAncora = locator(s(d, "anchor"));
            }
            var e = p.getAsJsonObject("left");
            if (e != null) {
                if (e.has("visible")) r.fpOutraVisivel = b(e, "visible", false) ? 1 : 0;
                r.fpOutraAncora = locator(s(e, "anchor"));
            }
        }
        return r;
    }

    ItemTransform transformacao(int ctx) { return display[ctx]; }
}
