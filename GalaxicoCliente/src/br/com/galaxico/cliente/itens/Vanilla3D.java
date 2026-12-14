package br.com.galaxico.cliente.itens;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.google.gson.JsonObject;

/** Mantém o modelo individual na troca, compartilhando os movimentos de cada família. */
final class Vanilla3D {
    private Vanilla3D(){}
    static String perfil(String nome){
        return switch(nome){
            case "vanilla_wooden_spear", "vanilla_stone_spear", "vanilla_copper_spear", "vanilla_iron_spear", "vanilla_golden_spear", "vanilla_diamond_spear", "vanilla_netherite_spear" -> "spear_naris_oficina";
            case "vanilla_wooden_pickaxe", "vanilla_stone_pickaxe", "vanilla_copper_pickaxe", "vanilla_iron_pickaxe", "vanilla_golden_pickaxe", "vanilla_diamond_pickaxe", "vanilla_netherite_pickaxe" -> "picareta_vigia_da_queda";
            case "vanilla_wooden_axe", "vanilla_stone_axe", "vanilla_copper_axe", "vanilla_iron_axe", "vanilla_golden_axe", "vanilla_diamond_axe", "vanilla_netherite_axe" -> "machado_oficina";
            case "vanilla_wooden_hoe", "vanilla_stone_hoe", "vanilla_copper_hoe", "vanilla_iron_hoe", "vanilla_golden_hoe", "vanilla_diamond_hoe", "vanilla_netherite_hoe" -> "enxada_oficina";
            case "vanilla_wooden_shovel", "vanilla_stone_shovel", "vanilla_copper_shovel", "vanilla_iron_shovel", "vanilla_golden_shovel", "vanilla_diamond_shovel", "vanilla_netherite_shovel" -> "pa_oficina";
            case "vanilla_bow" -> "arco_oficina";
            case "vanilla_crossbow" -> "crossbow_oficina";
            case "vanilla_wooden_sword", "vanilla_stone_sword", "vanilla_copper_sword", "vanilla_iron_sword",
                 "vanilla_golden_sword", "vanilla_diamond_sword", "vanilla_netherite_sword" -> "espada_vanilla";
            case "vanilla_mace" -> "mace_forja_ignea";
            case "vanilla_trident" -> "trident_ressonancia_abissal";
            case "vanilla_shield" -> "shield_oficina";
            case "vanilla_shears" -> "tesoura_oficina";
            case "vanilla_brush" -> "pincel_oficina";
            case "vanilla_fishing_rod" -> "vara_oficina";
            case "vanilla_carrot_on_a_stick" -> "vara_cenoura";
            case "vanilla_warped_fungus_on_a_stick" -> "vara_fungo";
            case "vanilla_flint_and_steel" -> "pederneira_oficina";
            case "vanilla_spyglass" -> "luneta";
            case "vanilla_compass" -> "bussola";
            case "vanilla_recovery_compass" -> "recuperacao";
            case "vanilla_clock" -> "relogio";
            case "vanilla_lead" -> "laco";
            case "vanilla_bucket", "vanilla_water_bucket", "vanilla_lava_bucket", "vanilla_milk_bucket", "vanilla_powder_snow_bucket", "vanilla_axolotl_bucket", "vanilla_cod_bucket", "vanilla_salmon_bucket", "vanilla_pufferfish_bucket", "vanilla_tropical_fish_bucket", "vanilla_tadpole_bucket" -> "balde_oficina";
            case "vanilla_map" -> "mapa";
            case "vanilla_bundle", "vanilla_white_bundle", "vanilla_orange_bundle", "vanilla_magenta_bundle", "vanilla_light_blue_bundle", "vanilla_yellow_bundle", "vanilla_lime_bundle", "vanilla_pink_bundle", "vanilla_gray_bundle", "vanilla_light_gray_bundle", "vanilla_cyan_bundle", "vanilla_purple_bundle", "vanilla_blue_bundle", "vanilla_brown_bundle", "vanilla_green_bundle", "vanilla_red_bundle", "vanilla_black_bundle" -> "trouxa";
            case "vanilla_saddle" -> "sela";
            default -> nome;
        };
    }
    static boolean balde(Gxi g){
        return g!=null && "balde_oficina".equals(g.id) && g.modelo.startsWith("vanilla_");
    }
    static boolean cheio(Gxi g, ItemStack pilha){
        return balde(g) ? !g.modelo.equals("vanilla_bucket") : pilha.is(Items.WATER_BUCKET);
    }
    static boolean outraVariante(Identifier a, Identifier b, String perfil){
        if(a==null||b==null||a.equals(b))return false;
        boolean va="minecraft".equals(a.getNamespace()), vb="minecraft".equals(b.getNamespace());
        if(va!=vb)return true;
        return va && !"balde_oficina".equals(perfil) && !"mapa".equals(perfil);
    }
    static Identifier espada(Identifier original){
        if(original==null||!"minecraft".equals(original.getNamespace()))return null;
        return switch(original.getPath()){
            case "wooden_sword", "stone_sword", "copper_sword", "iron_sword", "golden_sword", "diamond_sword", "netherite_sword" -> Identifier.fromNamespaceAndPath("galaxico","vanilla_3d/"+original.getPath());
            default -> null;
        };
    }
    // A cópia do pacote de servidor também pode carregar a mira circular da versão anterior.
    static void reticula(JsonObject j){
        var fx=j.getAsJsonObject("fx");
        if(fx==null||!fx.has("mira"))return;
        var mira=fx.getAsJsonObject("mira");
        mira.addProperty("style","parallax");
        mira.addProperty("projectile","trident");
        mira.addProperty("color","#7FF3F5");
        mira.addProperty("color2","#FF796C");
        mira.addProperty("max_distance",112);
    }
}
