package br.com.galaxico.cliente.armadura;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Malha de uma armadura (arquivo .gxa gerado por ARMADURAS/_gerador/exportar_mod.js). Unidade: 1/16 de bloco, eixos do ModelPart. */
public final class Modelo {
    public static final String ITENS = "galaxicoequipamentos";
    public static final int ELMO = 0, PEITO = 1, GREVAS = 2, BOTAS = 3;
    private static final Set<String> PLANETAS = Set.of("naris", "ferrum", "viridia", "aurea", "pelagia", "ignea", "umbra", "aster");
    private static final String[] PECAS = {"helmet", "chestplate", "leggings", "boots"};
    private static final Map<String, Modelo> PRONTOS = new HashMap<>();
    private static final Map<Identifier, Object[]> POR_ITEM = new HashMap<>();
    private static final int QUAD = 23;

    public enum Ancora { CABECA, CORPO, BRACO_D, BRACO_E, PERNA_D, PERNA_E, FILHO }
    public enum Junta { NENHUMA, COTOVELO_D, COTOVELO_E, JOELHO_D, JOELHO_E, TORNOZELO_D, TORNOZELO_E,
        MEIO_COTOVELO_D, MEIO_COTOVELO_E, MEIO_JOELHO_D, MEIO_JOELHO_E, MEIO_TORNOZELO_D, MEIO_TORNOZELO_E }

    public record Osso(String nome, int pai, int peca, float x, float y, float z, Ancora ancora, Junta junta, int raiz) {}
    /** dx,dz: direção para fora do corpo; perna: 1 direita, -1 esquerda, 2 as duas, 0 nenhuma. */
    public record Tecido(int osso, float dx, float dz, float peso, float fase, int perna, float torcao, float estufa) {}

    public final String id;
    /** Armadura com peças móveis e partículas próprias (pacote movel). */
    public final boolean movel;
    public final Identifier textura;
    public final Osso[] ossos;
    public final Tecido[] tecidos;
    public final int[] brilhos;
    private final int[] tecidoDoOsso;
    private final boolean[] pulsa;
    final float[][] foscos, acesos;

    /** Aparência escolhida para o item: planeta/peca (versão 1) ou planeta/vN/peca. */
    public static Modelo doItem(ItemStack pilha, int peca) {
        if (pilha == null || pilha.isEmpty()) return null;
        var chave = pilha.get(DataComponents.ITEM_MODEL);
        if (chave == null || !ITENS.equals(chave.getNamespace())) return null;
        var achado = POR_ITEM.computeIfAbsent(chave, Modelo::resolver);
        return achado.length == 2 && (int) achado[1] == peca ? (Modelo) achado[0] : null;
    }

    private static Object[] resolver(Identifier chave) {
        var partes = chave.getPath().split("/");
        if (partes.length < 2 || partes.length > 3 || !PLANETAS.contains(partes[0])) return new Object[0];
        String versao = partes.length == 2 ? "v1" : partes[1];
        if (!versao.matches("v(?:[1-9]|10)")) return new Object[0];
        for (int i = 0; i < PECAS.length; i++) {
            if (!PECAS[i].equals(partes[partes.length - 1])) continue;
            var modelo = carregar(partes[0] + "_" + versao.substring(1));
            return modelo == null ? new Object[0] : new Object[]{modelo, i};
        }
        return new Object[0];
    }

    public static Modelo carregar(String id) {
        if (PRONTOS.containsKey(id)) return PRONTOS.get(id);
        Modelo modelo = null;
        var arquivo = Identifier.fromNamespaceAndPath("galaxico", "armaduras/" + id + ".gxa");
        try {
            var recurso = Minecraft.getInstance().getResourceManager().getResource(arquivo);
            if (recurso.isPresent()) try (var dados = new DataInputStream(new BufferedInputStream(recurso.get().open(), 1 << 16))) {
                modelo = new Modelo(id, dados);
            }
        } catch (IOException | RuntimeException erro) {
            System.err.println("[Galáxico] armadura ilegível " + id + ": " + erro);
        }
        PRONTOS.put(id, modelo);
        return modelo;
    }

    public static void esquecer() { br.com.galaxico.cliente.armadura.movel.Movel.esquecer(); PRONTOS.clear(); POR_ITEM.clear(); br.com.galaxico.cliente.itens.Vitrine.esquecer(); }

    private static String texto(DataInputStream d) throws IOException {
        var b = new byte[d.readShort()];
        d.readFully(b);
        return new String(b, java.nio.charset.StandardCharsets.UTF_8);
    }

    private final int[][] porPeca=new int[PECAS.length][];
    private final boolean[] comLuz=new boolean[PECAS.length];
    private int[] comFaces,emissivos;

    // Menor lado médio das faces mantidas em cada nível, em unidades do modelo. O nível 0 é a malha inteira.
    private static final float[] CORTES = {0, 1 / 3f, .6f, 1};
    private final Modelo[] niveis = new Modelo[CORTES.length];

    /** Nível em que só saem faces menores que um pixel. unidade: tamanho de 1/16 de bloco na tela, em pixels. */
    public static int nivel(float unidade) {
        for (int i = CORTES.length - 1; i > 0; i--) if (CORTES[i] * unidade <= .85f) return i;
        return 0;
    }

    public Modelo detalhe(int nivel) {
        if (nivel <= 0) return this;
        if (niveis[nivel] == null) niveis[nivel] = new Modelo(this, CORTES[nivel]);
        return niveis[nivel];
    }

    /** A mesma armadura sem as faces pequenas. A ordem das outras não muda, para não alterar as que ficam no mesmo plano. */
    private Modelo(Modelo m, float corte) {
        id = m.id; movel = m.movel; textura = m.textura; ossos = m.ossos; tecidos = m.tecidos; brilhos = m.brilhos;
        tecidoDoOsso = m.tecidoDoOsso; pulsa = m.pulsa; panosFlex = m.panosFlex; panosAcesos = m.panosAcesos; flexiveis = m.flexiveis;
        System.arraycopy(m.porPeca, 0, porPeca, 0, porPeca.length);
        System.arraycopy(m.comLuz, 0, comLuz, 0, comLuz.length);
        System.arraycopy(m.pecaFlex, 0, pecaFlex, 0, pecaFlex.length);
        foscos = new float[ossos.length][];
        acesos = new float[ossos.length][];
        for (int i = 0; i < ossos.length; i++) {
            foscos[i] = panosFlex[i] != null ? m.foscos[i] : maiores(m.foscos[i], corte);
            acesos[i] = panosFlex[i] != null ? m.acesos[i] : maiores(m.acesos[i], corte);
        }
        comFaces = java.util.stream.IntStream.range(0, ossos.length).filter(i -> foscos[i].length > 0).toArray();
        emissivos = java.util.stream.IntStream.range(0, ossos.length).filter(i -> acesos[i].length > 0).toArray();
    }

    private static float[] maiores(float[] d, float corte) {
        var saida = new float[d.length];
        int n = 0;
        float minima = 4 * corte * corte * corte * corte; // compara o quadrado do dobro da área
        for (int q = 0; q < d.length; q += QUAD) {
            int a = q + 3, b = a + 5, c = b + 5, e = c + 5;
            float x = d[c] - d[a], y = d[c + 1] - d[a + 1], z = d[c + 2] - d[a + 2];
            float u = d[e] - d[b], v = d[e + 1] - d[b + 1], w = d[e + 2] - d[b + 2];
            float p = y * w - z * v, r = z * u - x * w, s = x * v - y * u;
            if (p * p + r * r + s * s < minima) continue;
            System.arraycopy(d, q, saida, n, QUAD);
            n += QUAD;
        }
        return n == d.length ? d : java.util.Arrays.copyOf(saida, n);
    }

    private final MalhaPano[] panosFlex,panosAcesos;
    private final int[] flexiveis;
    private final boolean[] pecaFlex = new boolean[4];

    Matrix4f[] rigidos(Matrix4f[] matrizes, int peca) {
        if(!pecaFlex[peca])return matrizes;
        Matrix4f[] solidos=matrizes.clone();
        for(int i:flexiveis)solidos[i]=null;
        return solidos;
    }

    void desenharPanos(PoseStack.Pose pose, VertexConsumer saida, Matrix4f[] m, int claridade, int camada) {
        for(int i:flexiveis)if(m[i]!=null){
            panosFlex[i].emitir(pose,saida,m[ossos[i].pai()],m[i],m[i+1],foscos[i],claridade,camada);
        }
    }

    void desenharBordados(PoseStack.Pose pose, VertexConsumer saida, Matrix4f[] m,int camada) {
        for(int i:flexiveis) if(m[i]!=null && panosAcesos[i]!=null)
            panosAcesos[i].emitir(pose,saida,m[ossos[i].pai()],m[i],m[i+1],acesos[i],LightCoordsUtil.FULL_BRIGHT,camada);
    }

    private Modelo(String id, DataInputStream d) throws IOException {
        this.id = id;
        movel = br.com.galaxico.cliente.armadura.movel.Movel.existe(id);
        textura = Identifier.fromNamespaceAndPath("galaxico", "textures/armaduras/" + id + ".png");
        if (!"GXA1".equals(texto(d))) throw new IOException("formato");
        ossos = new Osso[d.readShort()];
        for (int i = 0; i < ossos.length; i++) {
            String nome = texto(d);
            int pai = d.readShort(), peca = d.readUnsignedByte();
            float x = d.readFloat(), y = d.readFloat(), z = d.readFloat();
            if (pai >= i) throw new IOException("osso fora de ordem " + nome);
            var junta = Junta.NENHUMA;
            switch (nome) {
                case "rightForearm" -> junta = Junta.COTOVELO_D;
                case "leftForearm" -> junta = Junta.COTOVELO_E;
                case "rightShin", "rightBootShin" -> junta = Junta.JOELHO_D;
                case "leftShin", "leftBootShin" -> junta = Junta.JOELHO_E;
                case "rightFoot" -> junta = Junta.TORNOZELO_D;
                case "leftFoot" -> junta = Junta.TORNOZELO_E;
                case "rightAnkle" -> junta = Junta.MEIO_TORNOZELO_D;
                case "leftAnkle" -> junta = Junta.MEIO_TORNOZELO_E;
                // forro da dobra: gira metade do ângulo
                case "rightElbow" -> junta = Junta.MEIO_COTOVELO_D;
                case "leftElbow" -> junta = Junta.MEIO_COTOVELO_E;
                case "rightKnee" -> junta = Junta.MEIO_JOELHO_D;
                case "leftKnee" -> junta = Junta.MEIO_JOELHO_E;
                default -> { }
            }
            var ancora = pai >= 0 ? Ancora.FILHO : switch (nome) {
                case "armorHead" -> Ancora.CABECA;
                case "armorRightArm" -> Ancora.BRACO_D;
                case "armorLeftArm" -> Ancora.BRACO_E;
                case "armorRightLeg", "armorRightBoot" -> Ancora.PERNA_D;
                case "armorLeftLeg", "armorLeftBoot" -> Ancora.PERNA_E;
                default -> Ancora.CORPO;
            };
            ossos[i] = new Osso(nome, pai, peca, x, y, z, ancora, junta, pai < 0 ? i : ossos[pai].raiz);
        }
        tecidoDoOsso = new int[ossos.length];
        java.util.Arrays.fill(tecidoDoOsso, -1);
        tecidos = new Tecido[d.readShort()];
        for (int i = 0; i < tecidos.length; i++) {
            tecidos[i] = new Tecido(d.readShort(), d.readFloat(), d.readFloat(), d.readFloat(), d.readFloat(),
                d.readUnsignedByte() - 2, d.readFloat(), d.readFloat());
            tecidoDoOsso[tecidos[i].osso] = i;
        }
        brilhos = new int[d.readShort()];
        pulsa = new boolean[ossos.length];
        for (int i = 0; i < brilhos.length; i++) pulsa[brilhos[i] = d.readShort()] = true;
        foscos = new float[ossos.length][];
        acesos = new float[ossos.length][];
        for (int i = 0; i < ossos.length; i++) {
            int total = d.readInt(), f = 0, a = 0;
            var fosco = new float[total * QUAD];
            var aceso = new float[total * QUAD];
            for (int q = 0; q < total; q++) {
                boolean luz = d.readUnsignedByte() == 1;
                var destino = luz ? aceso : fosco;
                int em = luz ? a : f;
                for (int k = 0; k < QUAD; k++) destino[em + k] = d.readFloat();
                if (luz) a += QUAD; else f += QUAD;
            }
            foscos[i] = java.util.Arrays.copyOf(fosco, f);
            acesos[i] = java.util.Arrays.copyOf(aceso, a);
            if(a>0)comLuz[ossos[i].peca]=true;
        }
        for(int p=0;p<PECAS.length;p++){
            final int parte=p;
            porPeca[p]=java.util.stream.IntStream.range(0,ossos.length).filter(i->ossos[i].peca==parte).toArray();
        }
        comFaces=java.util.stream.IntStream.range(0,ossos.length).filter(i->foscos[i].length>0).toArray();
        panosFlex = new MalhaPano[ossos.length];
        panosAcesos = new MalhaPano[ossos.length];
        for(int i=0;i<ossos.length;i++)if(ossos[i].nome().startsWith(MalhaPano.PREFIXO)){
            if(i+1>=ossos.length || ossos[i+1].pai()!=i || !ossos[i+1].nome().endsWith("_tip")) throw new IllegalArgumentException(ossos[i].nome());
            panosFlex[i]=new MalhaPano(ossos[i],foscos[i]);
            if(acesos[i].length>0) panosAcesos[i]=new MalhaPano(ossos[i],acesos[i]);
            pecaFlex[ossos[i].peca()]=true;
        }
        flexiveis=java.util.stream.IntStream.range(0,ossos.length).filter(i->panosFlex[i]!=null).toArray();
        emissivos=java.util.stream.IntStream.range(0,ossos.length).filter(i->acesos[i].length>0).toArray();
    }

    /**
     * Matriz de cada osso da peça. partes: matrizes das 6 partes do boneco já descontado o pivô de repouso (ordem de Ancora);
     * juntas: cotovelo, joelho e tornozelo (D/E) em radianos (valor de xRot); pano: 4 valores por tecido (x, y, z, estufa).
     */
    public Matrix4f[] matrizes(int peca, Matrix4f[] partes, float[] juntas, float[] pano, float tempo) {
        return matrizes(peca, partes, juntas, pano, tempo, null);
    }

    /** No assento a dobra também tem rotação lateral e comprimentos próprios. */
    public Matrix4f[] matrizes(int peca, Matrix4f[] partes, float[] juntas, float[] pano, float tempo, Matrix4f[] articulacoes) {
        return matrizes(peca, partes, juntas, pano, tempo, articulacoes, null);
    }

    /** movel: pose própria dos ossos que não são parte do corpo nem junta. */
    public Matrix4f[] matrizes(int peca, Matrix4f[] partes, float[] juntas, float[] pano, float tempo, Matrix4f[] articulacoes, br.com.galaxico.cliente.armadura.movel.Movel movel) {
        var solto = new float[6];
        var saida = new Matrix4f[ossos.length];
        if(peca<0||peca>=porPeca.length)return saida;
        for (int i : porPeca[peca]) {
            var osso = ossos[i];
            Matrix4f base = osso.pai >= 0 ? saida[osso.pai] : partes[osso.ancora.ordinal()];
            if (base == null) continue;
            int t = tecidoDoOsso[i];
            float rx = 0, ry = 0, rz = 0, sx = 1, sy = 1;
            if (osso.junta != Junta.NENHUMA) {
                int j = osso.junta.ordinal() - 1;
                if (articulacoes != null) base = articulacoes[j];
                else rx = j < 6 ? juntas[j] : juntas[j - 6] / 2;
            }
            if (t >= 0 && pano != null) {
                rx += pano[t * 4];
                ry = pano[t * 4 + 1];
                rz = pano[t * 4 + 2];
                float e = pano[t * 4 + 3];
                sx = 1 + e;
                sy = 1 - e * .9f;
            }
            float mx = 0, my = 0, mz = 0;
            if (movel != null && osso.pai >= 0 && osso.junta == Junta.NENHUMA && movel.osso(i, solto)) {
                rx = solto[0]; ry = solto[1]; rz = solto[2]; mx = solto[3]; my = solto[4]; mz = solto[5];
            }
            if (pulsa[i]) sx = sy = 1 + .03f * (1 + (float) Math.sin(tempo * .08f));
            if (osso.junta != Junta.NENHUMA) sx = 1.004f;
            if (rx == 0 && ry == 0 && rz == 0 && sx == 1 && sy == 1 && mx == 0 && my == 0 && mz == 0) { saida[i] = base; continue; }
            saida[i] = new Matrix4f(base).translate(osso.x + mx, osso.y + my, osso.z + mz).rotateZYX(rz, ry, rx)
                .scale(sx, sy, osso.junta != Junta.NENHUMA ? 1 : sx).translate(-osso.x, -osso.y, -osso.z);
        }
        return saida;
    }

    /** Caixa da peça na pose recebida. */
    public void medir(int peca, Matrix4f[] matrizes, org.joml.Vector3f a, org.joml.Vector3f b) {
        var v = new org.joml.Vector3f();
        for (int i : porPeca[peca]) if (matrizes[i] != null) for (var d : new float[][]{foscos[i], acesos[i]})
            for (int q = 0; q < d.length; q += QUAD) for (int k = q + 3; k < q + QUAD; k += 5) {
                matrizes[i].transformPosition(d[k], d[k + 1], d[k + 2], v);
                a.min(v);
                b.max(v);
            }
    }

    public boolean temLuz(int peca) {
        return peca>=0&&peca<comLuz.length&&comLuz[peca];
    }

    public void desenhar(PoseStack.Pose pose, VertexConsumer saida, Matrix4f[] matrizes, boolean luz, int claridade, int camada) {
        if (soRigidos(matrizes) && EmBloco.desenhar(saida, pose.pose(), matrizes, luz ? emissivos : comFaces, luz ? acesos : foscos, luz ? LightCoordsUtil.FULL_BRIGHT : claridade, camada)) return;
        var m = new Matrix4f();
        for (int i : (luz?emissivos:comFaces)) {
            var dados = luz ? acesos[i] : foscos[i];
            if (matrizes[i] == null || dados.length == 0) continue;
            if(panosFlex[i]!=null){
                (luz?panosAcesos[i]:panosFlex[i]).emitir(pose,saida,matrizes[ossos[i].pai()],matrizes[i],matrizes[i+1],dados,luz?LightCoordsUtil.FULL_BRIGHT:claridade,camada);
                continue;
            }
            pose.pose().mul(matrizes[i], m);
            emitir(saida, m, dados, luz ? LightCoordsUtil.FULL_BRIGHT : claridade, camada);
        }
    }

    /** Os panos flexíveis têm emissor próprio. Sem eles na lista, só restam peças rígidas. */
    private boolean soRigidos(Matrix4f[] m) {
        for (int i : flexiveis) if (m[i] != null) return false;
        return true;
    }

    /** Malha da peça sem pose. A camada guarda o osso e, no bit 10, se a face tem luz própria. */
    void emRepouso(VertexConsumer saida, int peca) {
        var um = new Matrix4f();
        for (int i : porPeca[peca]) {
            if (panosFlex[i] != null) continue;
            if (foscos[i].length > 0) emitir(saida, um, foscos[i], 0, i);
            if (acesos[i].length > 0) emitir(saida, um, acesos[i], 0, i | 1024);
        }
    }

    private static void emitir(VertexConsumer saida, Matrix4f m, float[] d, int claridade, int camada) {
        float a = m.m00(), b = m.m01(), c = m.m02(), e = m.m10(), f = m.m11(), g = m.m12();
        float h = m.m20(), i = m.m21(), j = m.m22(), tx = m.m30(), ty = m.m31(), tz = m.m32();
        for (int q = 0; q < d.length; q += QUAD) {
            float nx = d[q], ny = d[q + 1], nz = d[q + 2];
            float x = a * nx + e * ny + h * nz, y = b * nx + f * ny + i * nz, z = c * nx + g * ny + j * nz;
            float n = 1 / (float) Math.sqrt(x * x + y * y + z * z + 1e-12f);
            x *= n; y *= n; z *= n;
            for (int v = q + 3; v < q + QUAD; v += 5) {
                float px = d[v], py = d[v + 1], pz = d[v + 2];
                saida.addVertex(a * px + e * py + h * pz + tx, b * px + f * py + i * pz + ty, c * px + g * py + j * pz + tz,
                    -1, d[v + 3], d[v + 4], camada, claridade, x, y, z);
            }
        }
    }
}