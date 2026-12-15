package br.com.galaxico.cliente.anim.mobs;

import java.util.HashMap;
import java.util.Map;

/** Frequência em radianos por tick. Ângulos e defasagens em radianos. */
record Perfil(String especie,float ritmo,float repouso,float flexao,float atraso,float detalhe,float giro) {
    private static final Map<String,Perfil> TODOS=new HashMap<>();
    static {
        registrar("allay", .55f, .18f, .42f, .35f, .07f, .09f);
        registrar("armadillo", .12f, .08f, .55f, .15f, .08f, .05f);
        registrar("axolotl", .28f, .12f, .48f, 1.10f, .16f, .07f);
        registrar("bee", 2.1f, .08f, .34f, .42f, .09f, .06f);
        registrar("blaze", .12f, .18f, .32f, 1.57f, .08f, .24f);
        registrar("camel", .105f, .035f, 1.22f, .28f, .085f, .045f);
        registrar("camel_husk", .045f, .09f, 1.35f, .42f, .12f, .065f);
        registrar("cave_spider", .42f, .035f, .52f, 1.57f, .065f, .09f);
        registrar("chicken", .025f, .087f, .314f, 1.571f, .175f, .052f);
        registrar("cod", .32f, .08f, .38f, .85f, .16f, .035f);
        registrar("cow", .078f, .021f, .46f, .34f, .087f, .068f);
        registrar("creeper", .095f, .016f, .32f, .09f, .135f, .082f);
        registrar("dolphin", .30f, .10f, .32f, .85f, .12f, .06f);
        registrar("donkey", .105f, .035f, .72f, .18f, .065f, .045f);
        registrar("drowned", .065f, .19f, .36f, .42f, .12f, .15f);
        registrar("elder_guardian", .085f, .035f, .25f, .65f, .09f, .025f);
        registrar("enderman", .13f, .03f, .14f, .18f, .05f, .08f);
        registrar("endermite", .62f, .045f, .32f, .78f, .055f, .12f);
        registrar("fox", .12f, .08f, .95f, .35f, .09f, .14f);
        registrar("frog", .075f, .12f, 1.05f, 1.57f, .09f, .14f);
        registrar("ghast", .10f, .06f, .20f, 1f, .12f, .04f);
        registrar("glow_squid", .12f, .09f, .32f, .7854f, .48f, .07f);
        registrar("goat", .095f, .055f, 1.12f, .24f, .085f, .065f);
        registrar("guardian", .18f, .06f, .42f, .85f, .10f, .05f);
        registrar("hoglin", .085f, .12f, .78f, .31f, .09f, .065f);
        registrar("horse", .045f, .025f, 1.15f, .32f, .085f, .055f);
        registrar("husk", .065f, .22f, .32f, .18f, .12f, .09f);
        registrar("llama", .075f, .035f, .52f, .18f, .065f, .045f);
        registrar("magma_cube", .12f, .035f, .32f, .65f, .055f, .025f);
        registrar("mule", .085f, .025f, .82f, .42f, .055f, .035f);
        registrar("nautilus", .12f, .05f, .32f, .65f, .18f, .07f);
        registrar("ocelot", .105f, .087f, 1.396f, .35f, .052f, .14f);
        registrar("panda", .065f, .035f, .52f, .18f, .075f, .055f);
        registrar("parched", .062f, .028f, .015f, 3f, .045f, .022f);
        registrar("parrot", .80f, .49f, .38f, .24f, .12f, .09f);
        registrar("phantom", .13f, .05f, .38f, .42f, .06f, .08f);
        registrar("pig", .105f, .018f, .58f, .24f, .065f, .055f);
        registrar("piglin", .085f, .055f, .32f, .24f, .11f, .14f);
        registrar("piglin_brute", .085f, .14f, .20f, .16f, .055f, .12f);
        registrar("pillager", .10f, .035f, .42f, .32f, .060f, .12f);
        registrar("polar_bear", .075f, .045f, .72f, .32f, .085f, .055f);
        registrar("pufferfish", .18f, .055f, .08f, 1.57f, .42f, .045f);
        registrar("rabbit", .085f, .18f, .72f, .42f, .09f, .045f);
        registrar("salmon", .60f, .12f, .35f, .80f, .18f, .04f);
        registrar("sheep", .105f, .014f, .52f, .16f, .055f, .032f);
        registrar("shulker", .065f, .018f, .14f, 1.57f, .085f, .09f);
        registrar("skeleton", .108f, .012f, .016f, .55f, .067f, .128f);
        registrar("slime", .18f, .055f, .28f, .65f, .09f, .045f);
        registrar("spider", .095f, .023f, .18f, .45f, .045f, .09f);
        registrar("squid", .095f, .065f, .34f, .785398f, .52f, .085f);
        registrar("stray", .085f, .028f, .014f, 3f, .022f, .018f);
        registrar("strider", .085f, .055f, .32f, .65f, .14f, .09f);
        registrar("sulfur_cube", .16f, .035f, .22f, .45f, .055f, .04f);
        registrar("tropical_fish", .42f, .085f, .38f, .85f, .22f, .035f);
        registrar("turtle", .095f, .04f, .52f, .72f, .07f, .055f);
        registrar("villager", .075f, .045f, .32f, .08f, .065f, .12f);
        registrar("vindicator", .065f, .075f, .24f, .18f, .12f, .14f);
        registrar("warden", .045f, .085f, .32f, .28f, .16f, .12f);
        registrar("witch", .075f, .055f, .09f, .12f, .32f, .14f);
        registrar("wither_skeleton", .072f, .018f, .009f, .32f, .026f, .014f);
        registrar("wolf", .105f, .055f, 1.18f, .18f, .065f, .09f);
        registrar("zombie", .082f, .018f, .43f, .65f, .105f, .055f);
        registrar("zombie_nautilus", .12f, .08f, .32f, .65f, .18f, .06f);
        registrar("zombified_piglin", .065f, .16f, .38f, .24f, .09f, .13f);
    }
    private static void registrar(String id,float r,float ar,float f,float d,float b,float g) {
        TODOS.put(id,new Perfil(id,r,ar,f,d,b,g));
    }
    static Perfil de(String id) { return TODOS.get(id); }
}
