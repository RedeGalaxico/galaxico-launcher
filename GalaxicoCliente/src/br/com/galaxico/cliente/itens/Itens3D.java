package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.mixin.ItemLayerAccessor;
import br.com.galaxico.cliente.mixin.ItemStateAccessor;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Itens 3D (.gxi): carrega assets/galaxico/itens3d/*.gxi.json de todos os pacotes, resolve o item pelo item_model + when e
 * troca as camadas do ItemStackRenderState por uma camada especial desenhada pelo Desenhista.
 */
public final class Itens3D {
    private static final Map<Identifier, List<Entrada>> POR_MODELO = new HashMap<>();
    private static final List<Gxi> TODOS = new ArrayList<>();
    private static final Map<Long, Instancia> INSTANCIAS = new HashMap<>();
    private static final Map<Gxi, Instancia[]> ESTATICAS = new IdentityHashMap<>();
    private static final Contexto CTX = new Contexto();
    private static ItemStack desvio;
    private static long inicio = System.nanoTime();
    static int erros;

    record Entrada(Gxi g, Gxi.Regra regra, int especificidade, int ordem) {}

    private Itens3D() {}

    public static void registrar() {
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Identifier.fromNamespaceAndPath("galaxico", "itens3d"),
            (ResourceManagerReloadListener) Itens3D::recarregar);
        ClientTickEvents.END_CLIENT_TICK.register(Efeitos::tick);
        // O pacote da flecha pode chegar antes do fim do uso sincronizado pelo servidor.
        ClientEntityEvents.ENTITY_LOAD.register((entidade, mundo) -> {
            if (!(entidade instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow flecha)
                    || !(flecha.getOwner() instanceof net.minecraft.world.entity.monster.skeleton.AbstractSkeleton dono)) return;
            var i=naMao(dono.getId());
            if (i!=null && i.emUso && i.g!=null && Pegada.arco(i.g.id)) i.soltarFlechaMob(dono.tickCount);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((rede, cliente) -> cliente.execute(Itens3D::limpar));
        LevelRenderEvents.COLLECT_SUBMITS.register(Efeitos::coletar);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("galaxico", "mira_itens"), Efeitos::hud);
    }

    public static void limpar() { INSTANCIAS.clear(); ESTATICAS.clear(); IconesGuardados.limpar(); Faisca.vivas = 0; }

    public static boolean efeitosLigados() { return Opcoes.efeitosItens; }

    static Iterable<Instancia> instancias() { return INSTANCIAS.values(); }

    public static void varrer() {
        long agora = System.nanoTime();
        INSTANCIAS.values().removeIf(i -> agora - i.visto > 4_000_000_000L);
    }

    // ------------------------------------------------------------------ carga

    private static Gxi modeloCompativel(ResourceManager rm, Identifier id, Gxi topo) throws java.io.IOException {
        if(Pegada.compativel(topo))return topo;
        // Respeita a prioridade dos pacotes válidos. Só recua neste recurso, sem
        // misturar os índices dos ossos de uma versão com os locators de outra.
        var pilha=rm.getResourceStack(id);
        for(int i=pilha.size()-2;i>=0;i--){
            try(Reader leitor=pilha.get(i).openAsReader()){
                var g=new Gxi(JsonParser.parseReader(leitor).getAsJsonObject(),id.toString());
                if(g.id.equals(topo.id) && Pegada.compativel(g)){
                    System.out.println("[Galáxico] "+g.id+" usa o modelo compatível de "+pilha.get(i).sourcePackId());
                    return g;
                }
            }catch(RuntimeException | java.io.IOException falha){
                System.err.println("[Galáxico] Falha ao ler variante de "+id+": "+falha);
            }
        }
        // Sem âncoras compatíveis, o próprio jogo resolve as camadas deste item.
        throw new IllegalArgumentException("sem modelo com as âncoras da animação");
    }

    static void recarregar(ResourceManager rm) {
        POR_MODELO.clear();
        SabreModelo.esquecer();
        TODOS.clear();
        limpar();
        erros = 0; CacheGxi.acertos=0;
        var achados = rm.listResources("itens3d", id -> id.getNamespace().equals("galaxico") && id.getPath().endsWith(".gxi.json"));
        int ordem = 0;
        for (var e : achados.entrySet()) {
            try (var fluxo = e.getValue().open()) {
                byte[] fonte=fluxo.readAllBytes();
                var leitor=new java.io.InputStreamReader(new java.io.ByteArrayInputStream(fonte),java.nio.charset.StandardCharsets.UTF_8);
                var g = new Gxi(JsonParser.parseReader(leitor).getAsJsonObject(), e.getKey().toString(),CacheGxi.chave(fonte));
                g=modeloCompativel(rm,e.getKey(),g);
                TODOS.add(g);
                for (var r : g.regras) POR_MODELO.computeIfAbsent(r.itemModel(), k -> new ArrayList<>())
                    .add(new Entrada(g, r, r.quando().testes.length, ordem++));
            } catch (Exception erro) {
                erros++;
                System.err.println("[Galáxico] .gxi ignorado " + e.getKey() + ": " + erro);
            }
        }
        // regras com mais condições primeiro; empate pelo id
        for (var l : POR_MODELO.values()) l.sort((a, b) -> a.especificidade != b.especificidade ? b.especificidade - a.especificidade : a.g.id.compareTo(b.g.id));
        System.out.println("[GX_CACHE] Malhas lidas do cache "+CacheGxi.acertos);
        System.out.println("[Galáxico] itens 3D: " + TODOS.size() + " .gxi, " + POR_MODELO.size() + " item_model" + (erros > 0 ? ", " + erros + " com erro" : ""));
    }

    public static int carregados() { return TODOS.size(); }

    /** O item tem .gxi: a 1ª pessoa dele (e as mãos presas aos locators) fica com o Desenhista. */
    // O Escudo de Ferrita compartilha o item_model vanilla. Consultar os dados do
    // EcoItems em contexto separado, pois a consulta também ocorre durante a extração.
    private static final Contexto consulta = new Contexto();
    public static boolean temModelo(ItemStack pilha) { return !idModelo(pilha).isEmpty(); }
    public static String idModelo(ItemStack pilha) {
        if (!Opcoes.itens3d || pilha == null || pilha.isEmpty()) return "";
        var modelo = pilha.get(DataComponents.ITEM_MODEL);
        if (modelo == null) return "";
        var lista = POR_MODELO.get(modelo);
        if (lista == null) return "";
        if (lista.size()==1 && !modelo.getNamespace().equals("minecraft")) return lista.getFirst().g.id;
        var g = achar(modelo, consulta.preparar(pilha, ItemDisplayContext.GUI, null, false, false, 0));
        return g==null ? "" : g.id;
    }

    private static Gxi achar(Identifier modelo, Contexto c) {
        var l = POR_MODELO.get(modelo);
        if (l == null) return null;
        for (var e : l) if (e.regra.quando().ok(c)) return e.g;
        return null;
    }

    static float parcial() { return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false); }

    // ------------------------------------------------------------------ ganchos

    /** ItemModelResolver.appendItemLayers: devolve true quando a camada do .gxi substituiu o modelo do pacote. */
    /** O mod pode trocar o desenho deste item conforme o momento ou as opções. */
    public static boolean proprio(net.minecraft.resources.Identifier modelo) {
        return modelo == null || POR_MODELO.containsKey(modelo) || Vanilla3D.espada(modelo) != null;
    }

    public static boolean substituir(ItemModelResolver resolvedor, ItemStackRenderState estado, ItemStack pilha, ItemDisplayContext ctx,
                                     Level mundo, ItemOwner dono, int semente) {
        if (!Opcoes.itens3d || POR_MODELO.isEmpty() || pilha == desvio || pilha.isEmpty()) return false;
        var modelo = pilha.get(DataComponents.ITEM_MODEL);
        if(SabreParado.desenhar(estado,pilha,ctx,modelo))return true;
        var espada = Vanilla3D.espada(modelo);
        boolean naMao = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (espada != null && (!naMao || dono == null || !POR_MODELO.containsKey(modelo))) {
            // Conserva o modelo estático da 2.8.0 na interface, nas molduras e no chão.
            var visual = pilha.copy();
            visual.set(DataComponents.ITEM_MODEL, espada);
            resolvedor.appendItemLayers(estado, visual, ctx, mundo, dono, semente);
            return true;
        }
        if (modelo == null || !POR_MODELO.containsKey(modelo)) return false;
        Entity ent = dono instanceof Entity e ? e : dono != null ? dono.asLivingEntity() : null;
        boolean voo = ctx == ItemDisplayContext.NONE && modelo.getPath().startsWith("voo/");
        int ctxIdx = voo ? Gxi.VOO : ctx.ordinal();
        boolean semDono = ctx == ItemDisplayContext.GUI || ctx == ItemDisplayContext.ON_SHELF || ent == null;
        var c = CTX.preparar(pilha, ctx, ent, voo, false, parcial());
        if (semDono || ctx == ItemDisplayContext.GROUND || ctx == ItemDisplayContext.FIXED || ctx == ItemDisplayContext.HEAD) c.semCorpo();
        var g = achar(modelo, c);
        if (g == null || g.vanilla[ctxIdx]) return false;
        boolean ion=g.id.equals("corte_ion");
        if(ion && (!c.comCorpo||c.vestido))return false;

        Quadro q;
        long agora = System.nanoTime();
        if (semDono) {
            q = estatico(g, c, agora);
        } else {
            int lugar = c.comCorpo ? (c.maoPrincipal ? 0 : 1) : ctx == ItemDisplayContext.HEAD ? 2 : 3;
            long chave = (long) ent.getId() * 8 + lugar;
            var inst = INSTANCIAS.computeIfAbsent(chave, Instancia::new);
            // sombra dos shaders: reaproveita a pose desta vez e não registra locators (o espaço é o da luz, não o da câmera)
            boolean sombra = Shaders.sombra() && inst.g == g;
            if (!sombra) {
                inst.entidade = ent.getId();
                inst.ladoDireito = c.maoDireita;
                inst.maoPrincipal = c.maoPrincipal;
                inst.avancar(g, c, agora, Minecraft.getInstance().isPaused());
            }
            q = sombra ? inst.quadroSombra : c.primeira ? inst.quadroFp : inst.quadro;
            q.registrar = !sombra;
        }
        q.primeira = c.primeira;
        q.terceira = !semDono && (ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        q.maoDireita = c.maoDireita;
        q.maoPrincipal = c.maoPrincipal;
        q.canhoto = ctx.leftHand();
        Folha.extrair(q,pilha,mundo);
        var transformacao = g.display[ctxIdx];
        q.manual = c.primeira ? (transformacao == null ? ItemTransform.NO_TRANSFORM : transformacao) : null;

        // roda o modelo do pacote só para herdar a partícula de quebra e o tamanho na GUI, e descarta as camadas
        var acesso = (ItemStateAccessor) estado;
        int antes = acesso.galaxico$camadas();
        // NONE conserva os seletores da empunhadura, cristal e cor do pacote.
        // Exclui a luva e os quadros de mão que o pack fornece a clientes sem mod.
        ItemStackRenderState base=estado;
        if(ion){
            if(q.modeloIon==null){
                q.modeloIon=new ItemStackRenderState();
                q.rastro=new CorteIon.Rastro();
            }
            base=q.modeloIon;
            base.clear();
        }
        desvio = pilha;
        try {
            resolvedor.appendItemLayers(base,pilha,ion?ItemDisplayContext.NONE:ctx,mundo,dono,semente);
        } finally {
            desvio = null;
        }
        var origem=(ItemStateAccessor)base;
        int inicioCamada=ion?0:antes;
        var particula=origem.galaxico$camadas()>inicioCamada?((ItemLayerAccessor)origem.galaxico$lista()[inicioCamada]).galaxico$particula():null;
        acesso.galaxico$camadas(antes);
        var camada = estado.newLayer();
        camada.clear();
        camada.setParticleMaterial(particula);
        camada.setUsesBlockLight(true);
        boolean arco = q.terceira && q.maoPrincipal && Pegada.arco(g.id);
        q.usarArcoMob = arco && Opcoes.animacoes && ent instanceof net.minecraft.world.entity.monster.skeleton.AbstractSkeleton
            && c.dono.getOffhandItem().isEmpty() && g.ossoBracoD >= 0;
        if (q.usarArcoMob && q.arcoMob == null) q.arcoMob = new ArcoVisual();
        boolean poseArco = q.usarArcoMob || arco && ent instanceof net.minecraft.world.entity.player.Player;
        camada.setItemTransform(c.primeira || poseArco || (q.terceira&&((q.maoPrincipal&&g.id.equals("luneta"))||g.id.equals("mapa")||Folha.instrumento(pilha))) || transformacao == null ? ItemTransform.NO_TRANSFORM : transformacao);
        camada.setExtents(() -> g.extremos);
        if (pilha.hasFoil()) camada.setFoilType(ItemStackRenderState.FoilType.STANDARD);
        camada.setupSpecialModel(Desenhista.INSTANCIA, q);
        estado.appendModelIdentityElement(g);
        estado.appendModelIdentityElement(q);
        // Só pede desenho contínuo na interface quem de fato se mexe ali. O brilho do encantamento também anda.
        boolean encantado = pilha.hasFoil();
        if (encantado) estado.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
        if (semDono && (encantado || q.inst.vivo || Boolean.getBoolean("galaxico.otimizacao.iconesOriginais"))) estado.setAnimated();
        return true;
    }

    private static Quadro estatico(Gxi g, Contexto c, long agora) {
        int qual = Instancia.escolher(g, c);
        var arr = ESTATICAS.computeIfAbsent(g, k -> new Instancia[2*(k.estados.length + 1)]);
        int indice=qual+1+(c.pilha.is(net.minecraft.world.item.Items.WATER_BUCKET)?g.estados.length+1:0);
        var inst = arr[indice];
        if (inst == null) inst = arr[indice] = new Instancia(-1);
        if (inst.g != g || inst.vivo && agora - inst.visto > 3_000_000L) {
            inst.estatico(g, qual, (agora - inicio) / 1e9f,c);
            inst.visto = agora;
        }
        inst.quadro.registrar = false;
        return inst.quadro;
    }

    /** Peça vestida: .gxi com bloco `worn` para o lugar (0 cabeça, 1 peito, 2 pernas, 3 pés). */
    public static Quadro vestivel(ItemStack pilha, int lugar, LivingEntity dono) {
        if (!Opcoes.itens3d || pilha == null || pilha.isEmpty() || POR_MODELO.isEmpty()) return null;
        var modelo = pilha.get(DataComponents.ITEM_MODEL);
        if (modelo == null || !POR_MODELO.containsKey(modelo)) return null;
        var c = CTX.preparar(pilha, ItemDisplayContext.NONE, dono, false, true, parcial());
        Gxi g = null;
        for (var e : POR_MODELO.get(modelo)) if (e.g.vestir != null && e.g.vestir.lugar() == lugar && e.regra.quando().ok(c)) { g = e.g; break; }
        if (g == null) return null;
        var inst = INSTANCIAS.computeIfAbsent((long) dono.getId() * 8 + 4 + lugar, Instancia::new);
        inst.entidade = dono.getId();
        inst.avancar(g, c, System.nanoTime(), Minecraft.getInstance().isPaused());
        inst.quadro.registrar = false;
        inst.quadro.primeira = false;
        inst.quadro.manual = null;
        return inst.quadro;
    }

    /**
     * Pose de braços pedida pelos itens na mão da entidade, para o Esqueleto. saida: [peso D, x, y, z, peso E, x, y, z,
     * giro do corpo, mira D, mira E]; graus de ModelPart, já espelhados para a mão em que o item está.
     */
    public static net.minecraft.world.phys.Vec3 pontaDaVara(net.minecraft.world.entity.player.Player p){
        var inst=INSTANCIAS.get((long)p.getId()*8);
        if(inst==null||!inst.locValido||inst.g==null||System.nanoTime()-inst.locQuando>225000000L)return null;
        if(!inst.g.id.equals("vara_oficina")&&!inst.g.id.equals("vara_abissal"))return null;
        int off=inst.g.locator("ponta")*3;
        if(off<0)return null;
        var mc=Minecraft.getInstance();
        if(p==mc.player&&mc.options.getCameraType().isFirstPerson()){
            var v=inst.linhaLocal;
            if(v.z>-.05f)return null;
            var frente=p.getLookAngle().normalize();
            double angulo=Math.toRadians(p.getYRot());
            var lateral=new net.minecraft.world.phys.Vec3(-Math.cos(angulo),0,-Math.sin(angulo));
            var cima=lateral.cross(frente);
            return mc.gameRenderer.mainCamera().position().add(lateral.scale(v.x)).add(cima.scale(v.y)).add(frente.scale(-v.z));
        }
        return new net.minecraft.world.phys.Vec3(inst.locMundo[off],inst.locMundo[off+1],inst.locMundo[off+2]);
    }
    public static boolean ferramenta(net.minecraft.world.item.ItemStack pilha){
        int n=UsoLocal.numero(idModelo(pilha));return n>=2&&n<=26;
    }
    static Instancia naMao(int id){return INSTANCIAS.get((long)id*8);}
    static float consulta(int id,boolean outra){
        var a=INSTANCIAS.get((long)id*8+(outra?1:0));
        if(a==null||a.g==null||a.g.ossoBracoD<0)return 0;
        return Math.clamp((-36-a.fim[9*a.g.ossoBracoD])/40,0,1);
    }
    static org.joml.Vector3f palmaLeitura(int id,org.joml.Vector3f destino,boolean outra){
        var a=INSTANCIAS.get((long)id*8+(outra?1:0));
        if(a==null||a.g==null||a.g.locator("mao_principal")<0)return destino.set(2.5f,-3,0);
        int k=a.g.locator("mao_principal")*3;
        return destino.set(a.g.locPos[k]-8,a.g.locPos[k+1]-8,a.g.locPos[k+2]-8);
    }
    public static float aberturaMapa(int id){
        var i=INSTANCIAS.get((long)id*8);
        return i==null||i.g==null||!i.g.id.equals("mapa")||i.outraOcupada?0:i.apoio;
    }
    public static float faseLuneta(int id){
        var i=INSTANCIAS.get((long)id*8);
        if(i==null||i.g==null||!"luneta".equals(i.g.id)||!i.duasMaos)return 0;
        return Math.clamp(Math.min(i.progresso/.4f,(1-i.progresso)*3.75f),0,1);
    }
    public static boolean ocupaOutra(int id,net.minecraft.world.item.ItemStack item){
        var i=INSTANCIAS.get((long)id*8);
        if(i==null||i.g==null||!i.duasMaos||System.nanoTime()-i.visto>240000000L)return false;
        return i.g.id.equals(idModelo(item));
    }

    public static org.joml.Vector4fc maoLivreIon(int id){
        if(!Opcoes.itens3d||!Opcoes.animacoes)return null;
        var inst=naMao(id);
        if(inst==null||inst.g==null||inst.outraOcupada||System.nanoTime()-inst.visto>160_000_000L)return null;
        var livre=switch(inst.g.id){
            case "espada_vanilla" -> inst.espada.livre;
            case "corte_ion" -> inst.corte.livre;
            default -> null;
        };
        return livre==null||livre.w<.0001f?null:livre;
    }
    public static float pesoLivreIon(int id){
        var i=naMao(id);
        var p=net.minecraft.client.Minecraft.getInstance().player;
        float peso=i.g.id.equals("espada_vanilla")?i.espada.disponivel:i.corte.disponibilidade();
        return peso*(p!=null&&id==p.getId()?1-Troca.principal.baixa:1);
    }
    public static boolean bracos(int entidade, HumanoidArm mestra, float[] saida) {
        java.util.Arrays.fill(saida, 0);
        if (!Opcoes.itens3d || INSTANCIAS.isEmpty()) return false;
        long agora = System.nanoTime();
        boolean algum = false;
        for (int lugar = 1; lugar >= 0; lugar--) { // a mão principal tem a palavra final
            var inst = INSTANCIAS.get((long) entidade * 8 + lugar);
            if (inst == null || agora - inst.visto > 250_000_000L || inst.braco[7] <= 0) continue;
            boolean direita = (lugar == 0) == (mestra == HumanoidArm.RIGHT);
            if(inst.g!=null&&(inst.g.id.equals("arco_de_paralaxe")||inst.g.id.equals("arco_oficina")))direita=lugar!=0;
            float w = inst.braco[7];
            // a mão que segura usa right_arm; a outra, left_arm (ambos escritos para destro)
            if (inst.bracoDireitoTem) por(saida, direita ? 0 : 4, inst.braco, 0, !direita, w, inst.mira);
            if(lugar==0 && inst.bracoEsquerdoTem && inst.duasMaos)
                por(saida,direita?4:0,inst.braco,3,!direita,w*inst.apoio,inst.mira);
            boolean arco=inst.g!=null&&(inst.g.id.equals("arco_de_paralaxe")||inst.g.id.equals("arco_oficina"));
            saida[8] += (direita ? 1 : -1) * inst.braco[6] * w*(arco?1.94f:1f);
            algum = true;
        }
        return algum;
    }

    private static void por(float[] saida, int o, float[] v, int i, boolean espelha, float w, boolean mira) {
        saida[o] = w;
        saida[o + 1] = v[i];
        saida[o + 2] = espelha ? -v[i + 1] : v[i + 1];
        saida[o + 3] = espelha ? -v[i + 2] : v[i + 2];
        saida[9 + o / 4] = mira ? 1 : 0;
    }
}
