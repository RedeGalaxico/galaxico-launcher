package br.com.galaxico.cliente.jei;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;

/**
 * Dá ao Jade o nome e o ícone dos blocos do servidor. Os veios são estados do bloco musical e as bancadas são barreiras
 * com um modelo por cima. O estado vira modelo pelo próprio pacote de texturas; o modelo vira item pelo catálogo do JEI.
 */
public final class JadeGalaxico implements IWailaPlugin {
    private static final double ALCANCE = 2.5;
    private static ResourceManager lido;
    private static Resource origem;
    private static Map<String, String> modelos = Map.of();
    private static Receitas.Catalogo indexado;
    private static Map<String, ItemStack> porId = Map.of(), porModelo = Map.of();

    @Override public void registerClient(IWailaClientRegistration r) {
        // Antes das regras do próprio Jade, que escondem as barreiras.
        r.addRayTraceCallback(-20000, (alvo, atual, original) -> {
            try {
                return trocar(r, alvo, atual);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Galaxico").warn("O Jade não reconheceu o alvo", e);
                return atual;
            }
        });
        // Um veio não é um instrumento: tira a linha da nota.
        r.registerBlockComponent(new IBlockComponentProvider() {
            @Override public void appendTooltip(ITooltip texto, BlockAccessor b, IPluginConfig config) {
                if (b.isServersideContent()) texto.remove(JadeIds.MC_NOTE_BLOCK);
            }
            @Override public Identifier getUid() { return Identifier.fromNamespaceAndPath("galaxico", "veio"); }
            @Override public boolean isRequired() { return true; }
            @Override public int getDefaultPriority() { return 9000; }
        }, NoteBlock.class);
        r.registerEntityIcon(MOB, LivingEntity.class);
        r.registerEntityComponent(MOB, LivingEntity.class);
        r.addItemModNameCallback(s -> Receitas.id(s) != null || capsula(s) != null ? "Galáxico" : null);
    }

    private static Accessor<?> trocar(IWailaClientRegistration r, HitResult alvo, Accessor<?> atual) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return atual;
        // Marcos e bancadas têm uma área de clique, que o Jade atravessa.
        if (mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof Interaction area) {
            var dono = movel(area.getBoundingBox().getCenter());
            if (dono != null) return r.blockAccessor().level(mc.level).player(mc.player).blockState(Blocks.BARRIER.defaultBlockState())
                .hit(new BlockHitResult(e.getLocation(), Direction.UP, area.blockPosition(), false)).serversideRep(dono.item).build();
        }
        var maquina = noCaminho(mc);
        if (maquina != null) return r.blockAccessor().level(mc.level).player(mc.player).blockState(Blocks.BARRIER.defaultBlockState())
            .hit(new BlockHitResult(Vec3.atCenterOf(maquina.barril), Direction.UP, maquina.barril, false)).serversideRep(maquina.item).build();
        // A criatura de verdade fica invisível por baixo do modelo, e o Jade ignora entidades invisíveis.
        if (mc.hitResult instanceof EntityHitResult e) {
            var vivo = criatura(e.getEntity());
            if (vivo != null) return r.entityAccessor().level(mc.level).player(mc.player).hit(e).entity(vivo).build();
        }
        if (!(atual instanceof BlockAccessor b)) return atual;
        BlockState estado = b.getBlockState();
        // A colisão do hangar mistura barreiras, lajes e degraus de rampa invisíveis: para o Jade são todos a mesma peça.
        if (degrau(estado)) {
            if (mc.hitResult instanceof EntityHitResult) return null;
            var dono = movel(Vec3.atCenterOf(b.getPosition()));
            return dono == null ? null : r.blockAccessor().from(b).blockState(Blocks.BARRIER.defaultBlockState()).serversideRep(dono.item).build();
        }
        // Um morador ou uma nave na frente da bancada: o nome dela não vale para quem está na mira.
        if (estado.is(Blocks.BARRIER) && mc.hitResult instanceof EntityHitResult) return null;
        ItemStack item = null;
        if (estado.is(Blocks.NOTE_BLOCK)) item = bloco(estado);
        else if (estado.is(Blocks.BARRIER)) {
            var dono = movel(Vec3.atCenterOf(b.getPosition()));
            if (dono != null) item = inteira(dono.item);
        }
        return item == null ? atual : r.blockAccessor().from(b).serversideRep(item).build();
    }

    /** Modelo das cápsulas de prêmio, que são papéis com desenho próprio; null para qualquer outro item. */
    private static Identifier capsula(ItemStack s) {
        var m = s.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
        return m != null && m.getNamespace().equals("galaxico_capsulas") ? m : null;
    }
    /** O posto desenha a cápsula em duas peças. O ícone mostra a inteira. */
    private static ItemStack inteira(ItemStack s) {
        var m = capsula(s);
        if (m == null) return s;
        var c = s.copy(); c.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, m.withPath(m.getPath().replaceFirst("_(corpo|tampa)$", "")));
        return c;
    }

    private record Maquina(net.minecraft.core.BlockPos barril, ItemStack item) {}
    /** A mineradora é um barril com o corpo desenhado no bloco de cima, onde não há nada para a mira acertar: segue o olhar até o primeiro alvo. */
    private static Maquina noCaminho(Minecraft mc) {
        var olho = mc.player.getEyePosition(1);
        var rumo = mc.player.getViewVector(1);
        double fim = Math.min(4.6, mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS ? 4.6 : mc.hitResult.getLocation().distanceTo(olho) + .05);
        net.minecraft.core.BlockPos antes = null;
        for (double d = 0; d <= fim; d += .1) {
            var p = net.minecraft.core.BlockPos.containing(olho.add(rumo.scale(d)));
            if (p.equals(antes)) continue;
            antes = p;
            var barril = mc.level.getBlockState(p).is(Blocks.BARREL) ? p : mc.level.getBlockState(p.below()).is(Blocks.BARREL) ? p.below() : null;
            var item = barril == null ? null : mineradora(barril);
            if (item != null) return new Maquina(barril, item);
        }
        // O último passo pode parar antes da face mirada: o bloco que a mira acertou vale sempre.
        if (!(mc.hitResult instanceof BlockHitResult b) || b.getType() == HitResult.Type.MISS) return null;
        var mirado = mc.level.getBlockState(b.getBlockPos()).is(Blocks.BARRIER) ? b.getBlockPos().below() : b.getBlockPos();
        var item = mc.level.getBlockState(mirado).is(Blocks.BARREL) ? mineradora(mirado) : null;
        return item == null ? null : new Maquina(mirado, item);
    }

    /** O Jade desiste quando a mira não encosta em nada; o corpo da mineradora precisa contar como alvo. */
    public static HitResult alvo(HitResult atual) {
        var mc = Minecraft.getInstance();
        if (atual != null || mc.level == null || mc.player == null) return atual;
        var maquina = noCaminho(mc);
        return maquina == null ? null : new BlockHitResult(Vec3.atCenterOf(maquina.barril), Direction.UP, maquina.barril, false);
    }

    private static final String[] NIVEIS = {"", "I", "II", "III", "IV", "V"};
    /** O corpo da máquina fica no bloco de cima do barril e traz o nível no nome do modelo: corpo_3. */
    private static ItemStack mineradora(net.minecraft.core.BlockPos barril) {
        for (var peca : Minecraft.getInstance().level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(barril.above()))) {
            if (peca.itemRenderState() == null) continue;
            var modelo = peca.itemRenderState().itemStack().get(DataComponents.ITEM_MODEL);
            if (modelo == null || !modelo.getNamespace().equals("galaxico_mineradora") || !modelo.getPath().matches("corpo_[1-5]")) continue;
            int nivel = modelo.getPath().charAt(6) - '0';
            indexar();
            var item = porId.containsKey("mineradora") ? porId.get("mineradora").copy() : new ItemStack(Items.PAPER);
            item.set(DataComponents.CUSTOM_NAME, Component.literal("Mineradora Automática · nível " + NIVEIS[nivel]).withStyle(e -> e.withItalic(false)));
            item.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("galaxico_mineradora", "maquina_" + nivel));
            return item;
        }
        return null;
    }

    /** Meio bloco invisível do hangar. O jogador não consegue a laje petrificada, e a fogueira de almas só é nossa apagada. */
    private static boolean degrau(BlockState e) {
        return e.is(Blocks.PETRIFIED_OAK_SLAB) || e.is(Blocks.SOUL_CAMPFIRE) && !e.getValue(net.minecraft.world.level.block.CampfireBlock.LIT);
    }

    private static final IEntityComponentProvider MOB = new IEntityComponentProvider() {
        @Override public void appendTooltip(ITooltip texto, EntityAccessor a, IPluginConfig config) {
            // O HUD do Galáxico deixa transparentes os corações e escudos do jogo, que o Jade usaria aqui.
            if (a.getEntity() instanceof LivingEntity vivo) {
                texto.replace(JadeIds.MC_ENTITY_HEALTH, Component.literal("❤ " + (int) Math.ceil(vivo.getHealth()) + "/" + (int) Math.ceil(vivo.getMaxHealth())).withColor(0xFF6B6B));
                texto.replace(JadeIds.MC_ENTITY_ARMOR, Component.literal("Armadura " + vivo.getArmorValue()).withColor(0xB8C4D6));
            }
            var nome = nomeDoMob(a.getEntity());
            if (nome == null) return;
            texto.replace(JadeIds.CORE_OBJECT_NAME, IThemeHelper.get().title(nome));
            texto.replace(JadeIds.CORE_MOD_NAME, IThemeHelper.get().modName("Galáxico"));
        }
        /** Sem isto apareceria o ovo da criatura que serve de base. */
        @Override public Element getIcon(EntityAccessor a, IPluginConfig config, Element atual) {
            return nomeDoMob(a.getEntity()) == null ? null : JadeUI.spacer(0, 0);
        }
        @Override public Identifier getUid() { return Identifier.fromNamespaceAndPath("galaxico", "mob"); }
        @Override public boolean isRequired() { return true; }
        @Override public int getDefaultPriority() { return 10001; }
    };
    private static Map<String, String> mobs;

    /** A criatura por baixo do modelo; a mira pode encostar nela ou na área de acerto que o modelo cria em volta. */
    private static LivingEntity criatura(Entity e) {
        if (e instanceof LivingEntity vivo && nomeDoMob(vivo) != null) return vivo;
        if (!(e instanceof Interaction) && !e.isInvisible()) return null;
        LivingEntity melhor = null;
        double perto = 16;
        var centro = e.getBoundingBox().getCenter();
        for (var vivo : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(2))) {
            double d = vivo.getBoundingBox().getCenter().distanceToSqr(centro);
            if (d >= perto || nomeDoMob(vivo) == null) continue;
            perto = d;
            melhor = vivo;
        }
        return melhor;
    }

    /** Nome do bicho ou chefe, pelo modelo que ele carrega. */
    private static String nomeDoMob(Entity e) {
        if (!e.isInvisible() || e instanceof Player) return null;
        for (var p : e.getPassengers()) {
            var nome = nomeDaPeca(p);
            if (nome != null) return nome;
        }
        String melhor = null;
        double perto = 4;
        for (var p : e.level().getEntitiesOfClass(Display.ItemDisplay.class, e.getBoundingBox().inflate(2))) {
            double d = p.position().distanceToSqr(e.position());
            if (d >= perto) continue;
            var nome = nomeDaPeca(p);
            if (nome == null) continue;
            perto = d;
            melhor = nome;
        }
        return melhor;
    }

    private static String nomeDaPeca(Entity e) {
        if (!(e instanceof Display.ItemDisplay peca) || peca.itemRenderState() == null) return null;
        var modelo = peca.itemRenderState().itemStack().get(DataComponents.ITEM_MODEL);
        if (modelo == null || !modelo.getNamespace().equals("bettermodel")) return null;
        for (String p : modelo.getPath().split("/")) {
            if (!p.startsWith("galaxico_")) continue;
            String id = p.substring(9);
            var nome = mobs().get(id);
            // Montarias com sela têm um modelo próprio, terminado em _s.
            return nome == null && id.endsWith("_s") ? mobs().get(id.substring(0, id.length() - 2)) : nome;
        }
        return null;
    }

    private static Map<String, String> mobs() {
        if (mobs != null) return mobs;
        var novo = new HashMap<String, String>();
        try (var in = JadeGalaxico.class.getResourceAsStream("/assets/galaxico/mobs.tsv")) {
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                var c = l.split("\t");
                if (c.length == 2) novo.put(c[0], c[1].strip());
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("Os nomes dos mobs não puderam ser lidos", e);
        }
        return mobs = novo;
    }

    private record Movel(ItemStack item) {}

    /** Móveis de 3 por 2 blocos, todos com a peça no bloco do meio da frente. */
    private static final Set<String> BANCADAS = Set.of("bancada_sabres", "bancada_ferramentas", "bancada_armamentos", "forja_de_trajes",
        "oficina_de_propulsao", "atelie_de_acabamentos", "bancada_de_montagem");
    /** Distância entre o centro da plataforma de pouso e o painel de clique dela. */
    private static final double PAINEL = Math.hypot(168 / 16.0, 58 / 16.0);

    /** O dono do bloco ou da área de clique: só vale se o alvo estiver dentro do espaço que ele ocupa. */
    private static Movel movel(Vec3 centro) {
        Movel melhor = null;
        double perto = Double.MAX_VALUE;
        for (var peca : Minecraft.getInstance().level.getEntitiesOfClass(Display.ItemDisplay.class, AABB.ofSize(centro, 25, 8, 25))) {
            if (peca.itemRenderState() == null) continue;
            var exibido = peca.itemRenderState().itemStack();
            double dx = centro.x - peca.getX(), dy = centro.y - peca.getY(), dz = centro.z - peca.getZ(), plano = Math.hypot(dx, dz);
            String hangar = hangar(exibido);
            if (hangar == null && plano > ALCANCE) continue;
            var item = hangar == null ? item(exibido) : porId(hangar);
            if (item == null) continue;
            var id = Receitas.id(item);
            boolean dentro;
            if (hangar != null) dentro = dy > -1 && dy < 3.5 && (hangar.equals("bancada_hangar") ? plano < 2.2 : Math.abs(plano - PAINEL) < 0.6);
            else if (id != null && BANCADAS.contains(nome(id))) {
                double giro = Math.toRadians(peca.getYRot()), lado = dx * Math.cos(giro) + dz * Math.sin(giro), fundo = dx * Math.sin(giro) - dz * Math.cos(giro);
                dentro = Math.abs(lado) < 1.4 && fundo > -0.4 && fundo < 1.4 && dy > -1 && dy < 2.5;
            } else dentro = plano < 0.9 && Math.abs(dy) < 1.5;
            double d = dx * dx + dy * dy + dz * dz;
            if (!dentro || d >= perto) continue;
            perto = d;
            melhor = new Movel(item);
        }
        return melhor;
    }

    /** A Bancada de Hangar e a plataforma são modelos animados, sem o item na peça. */
    private static String hangar(ItemStack exibido) {
        var modelo = exibido.get(DataComponents.ITEM_MODEL);
        if (modelo == null || !modelo.getNamespace().equals("bettermodel")) return null;
        for (String p : modelo.getPath().split("/")) {
            if (p.startsWith("galaxico_bancada_hangar")) return "bancada_hangar";
            if (p.startsWith("galaxico_plataforma_pouso")) return "plataforma_pouso";
        }
        return null;
    }
    private static ItemStack porId(String id) {
        indexar();
        var achado = porId.get(id);
        if (achado != null) return achado;
        var feito = new ItemStack(Items.PAPER);
        feito.set(DataComponents.ITEM_NAME, Component.literal(id.equals("bancada_hangar") ? "Bancada de Hangar" : "Plataforma de Pouso"));
        feito.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("ecoitems", id));
        return feito;
    }

    private static ItemStack item(ItemStack exibido) {
        indexar();
        var id = Receitas.id(exibido);
        var achado = id == null ? null : porId.get(nome(id));
        if (achado != null) return achado;
        var modelo = exibido.get(DataComponents.ITEM_MODEL);
        return modelo == null ? null : porModelo.get(modelo.toString());
    }

    private static ItemStack bloco(BlockState estado) {
        String modelo = modelos().get(chave(estado.toString()));
        if (modelo == null) return null;
        indexar();
        String id = nome(modelo);
        // Um veio em outra rocha é o mesmo item: veio_de_abissita_tuff usa o nome de veio_de_abissita.
        for (String s = id; ; s = s.substring(0, s.lastIndexOf('_'))) {
            var achado = porId.get(s);
            if (achado != null) return achado;
            if (s.lastIndexOf('_') <= 0 || s.chars().filter(c -> c == '_').count() <= 2) break;
        }
        var feito = new ItemStack(Items.PAPER);
        var titulo = new StringBuilder();
        for (String p : id.split("_")) titulo.append(titulo.isEmpty() ? "" : " ").append(p.length() < 3 ? p : Character.toUpperCase(p.charAt(0)) + p.substring(1));
        feito.set(DataComponents.ITEM_NAME, Component.literal(titulo.toString()));
        feito.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("ecoitems", id));
        return feito;
    }

    private static String nome(String id) {
        return id.substring(Math.max(id.lastIndexOf(':'), id.lastIndexOf('/')) + 1);
    }

    private static void indexar() {
        var c = Receitas.atual;
        if (c == indexado) return;
        var ids = new HashMap<String, ItemStack>();
        var ms = new HashMap<String, ItemStack>();
        if (c != null) for (var s : c.itens()) {
            var id = Receitas.id(s);
            if (id != null) ids.putIfAbsent(nome(id), s);
            var m = s.get(DataComponents.ITEM_MODEL);
            if (id != null && m != null) ms.putIfAbsent(m.toString(), s);
        }
        porId = ids;
        porModelo = ms;
        indexado = c;
    }

    /** "Block{minecraft:note_block}[instrument=basedrum,note=4,powered=false]" e "instrument=basedrum,note=4" dão a mesma chave. */
    private static String chave(String texto) {
        String instrumento = "", nota = "0";
        for (String p : texto.substring(texto.indexOf('[') + 1).replace("]", "").split(",")) {
            if (p.startsWith("instrument=")) instrumento = p.substring(11);
            else if (p.startsWith("note=")) nota = p.substring(5);
        }
        return instrumento + "/" + nota;
    }

    private static Map<String, String> modelos() {
        var recursos = Minecraft.getInstance().getResourceManager();
        var atual = recursos.getResource(Identifier.withDefaultNamespace("blockstates/note_block.json")).orElse(null);
        if (recursos == lido && origem != null && atual != null && atual.source() == origem.source()) return modelos;
        lido = recursos;
        origem = atual;
        var novo = new HashMap<String, String>();
        if (atual != null) try (var leitor = atual.openAsReader()) {
            var variantes = JsonParser.parseReader(leitor).getAsJsonObject().getAsJsonObject("variants");
            if (variantes != null) for (var e : variantes.entrySet()) {
                var v = e.getValue().isJsonArray() ? e.getValue().getAsJsonArray().get(0) : e.getValue();
                String modelo = v.getAsJsonObject().get("model").getAsString();
                if (e.getKey().contains("note=") && !modelo.startsWith("minecraft:")) novo.put(chave(e.getKey()), modelo);
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("Os blocos do servidor não puderam ser lidos", e);
        }
        return modelos = novo;
    }
}
