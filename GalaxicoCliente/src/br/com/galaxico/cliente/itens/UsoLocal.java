package br.com.galaxico.cliente.itens;

import net.minecraft.client.Minecraft;
import java.util.Map;

/** Um relógio por instância. Recebe o gesto do jogo inteiro, inclusive entre dois ciclos vanilla. */
final class UsoLocal {
    private static final Map<String,String[]> acoes=Map.ofEntries(Map.entry("kit_reparos", new String[]{"abrir_maleta"}),
Map.entry("enxada_semeadura", new String[]{"semear_p","golpe_p","golpe_p_duas","golpe_a","golpe_a_duas","semear_p_duas","semear_a","semear_a_duas","troca_p","troca_p_duas","troca_a","troca_a_duas"}),
Map.entry("machado_ressonancia", new String[]{"golpe_p","golpe_p_duas","golpe_a","golpe_a_duas","golpe_t","golpe_t_duas","troca_p","troca_p_duas","troca_a","troca_a_duas","troca_t","troca_t_duas"}),
Map.entry("picareta_fase", new String[]{"golpe_precisao","golpe_duas_precisao","golpe_area","golpe_duas_area","golpe_veio","golpe_duas_veio","golpe_esgotada","golpe_duas_esgotada"}),
Map.entry("pa_levitacao", new String[]{"golpe_p","golpe_p_duas","golpe_a","golpe_a_duas","troca_p","troca_p_duas","troca_a","troca_a_duas"}),
Map.entry("enxada_oficina", new String[]{"arar","golpe","golpe_duas","arar_duas"}),
Map.entry("enxada_liquens", new String[]{"arar","golpe","golpe_duas","arar_duas"}),
Map.entry("machado_oficina", new String[]{"golpe","golpe_duas"}),
Map.entry("machado_abissal", new String[]{"golpe","golpe_duas"}),
Map.entry("machado_liquens", new String[]{"golpe","golpe_duas"}),
Map.entry("pederneira_oficina", new String[]{"riscar","riscar_jogo"}),
Map.entry("picareta_ferrita_trancada", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_arco_seco", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_turno_ferrita", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_forja_cinerea", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_silex", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_vigia_da_queda", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_ressonancia_abissal", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_cartografo_das_fendas", new String[]{"golpe","golpe_duas"}),
Map.entry("picareta_liquens_de_vidro", new String[]{"golpe","golpe_duas"}),
Map.entry("pincel_oficina", new String[]{"escovar"}),
Map.entry("pa_arco_seco", new String[]{"achatar","cavada","cavada_duas","achatar_duas"}),
Map.entry("pa_oficina", new String[]{"achatar","cavada","cavada_duas","achatar_duas"}),
Map.entry("pa_abissal", new String[]{"caminho","golpe","golpe_duas","caminho_duas"}),
Map.entry("tesoura_oficina", new String[]{"corte"}),
Map.entry("tesoura_liquens", new String[]{"corte"}),
Map.entry("vara_oficina", new String[]{"lancar","recolher","fisgar","mordida"}),
Map.entry("vara_abissal", new String[]{"lancar","recolher","fisgar","mordida"}),
Map.entry("carga_galeria", new String[]{"pulso_das_placas"}),
Map.entry("injetor_campo", new String[]{"pressionar_ampola"}),
Map.entry("transmissor_fenda", new String[]{"sintonizar"}),
Map.entry("capacete_filtro", new String[]{"respirar"}),
Map.entry("viseira_resfriada", new String[]{"erguer_viseira"}),
Map.entry("capacete_oxigenador", new String[]{"ajustar_reserva"}),
Map.entry("nadadeiras_vau", new String[]{"flexionar"}),
Map.entry("peitoral_antidoto", new String[]{"conferir_frasco"}),
Map.entry("lanterna_termal", new String[]{"expor_luz"}),
Map.entry("bolsa_fria", new String[]{"ajustar_bolsa"}),
Map.entry("reserva_ar", new String[]{"conferir_reserva"}),
Map.entry("balde_oficina", new String[]{"verter","coletar_agua"}),
Map.entry("balde_abissal", new String[]{"verter","coletar_agua"}),
Map.entry("recuperacao", new String[]{"localizar"}),
Map.entry("bussola", new String[]{"consultar_bussola"}),
Map.entry("laco", new String[]{"abrir_gancho"}),
Map.entry("luneta", new String[]{"estender_luneta"}),
Map.entry("mapa", new String[]{"desdobrar"}),
Map.entry("relogio", new String[]{"acertar_hora"}),
Map.entry("trouxa", new String[]{"abrir_trouxa"}),
Map.entry("etiqueta", new String[]{"virar_etiqueta"}),
Map.entry("sela", new String[]{"assentar_sela"}),
Map.entry("vara_cenoura", new String[]{"balancar_isca"}),
Map.entry("vara_fungo", new String[]{"balancar_isca"}),
Map.entry("arco_de_paralaxe", new String[]{"carga","soltura","carga_apagada"}),
Map.entry("arco_oficina", new String[]{"carga","soltura"}),
Map.entry("crossbow_oficina", new String[]{"armar","carregada","carregada_foguete","disparo"}),
Map.entry("shield_turno_ferrita", new String[]{"guarda_1p","impacto_1p"}),
Map.entry("shield_oficina", new String[]{"guarda_1p","impacto_1p"}),
Map.entry("spear_naris_oficina", new String[]{"estocada","golpe","carga_1p","investida_1p","cansaco_1p"}),
Map.entry("mace_forja_ignea", new String[]{"golpe","preparar_queda","esmagamento"}),
Map.entry("anteparo_de_fase_v2", new String[]{"abrir","impacto","golpe"}),
Map.entry("besta_inducao", new String[]{"carga","carregada","disparo"}),
Map.entry("lanca_vetor_v2", new String[]{"estocada","carga","investida"}),
Map.entry("maca_inercial_v2", new String[]{"golpe","queda","impacto"}),
Map.entry("tridente_corrente_v2", new String[]{"carga","pronto","estocada"}),
Map.entry("trident_ressonancia_abissal", new String[]{"carga","estocada","carga_pronta"}),
Map.entry("escudo_de_ferrita", new String[]{"guarda_1p","impacto_1p"}));

    private long inicio;
    private int indice;
    private long ultimaAcao,ultimoQuadro;
    private boolean golpeAnterior;
    private float faseAnterior;
    private float ergueu;
    private long ultimoUso;
    private static float ciclo(int n){
        return switch(n){
            case 2,6,7 -> 1.09f;
            case 3,8,9,10 -> 1.15f;
            case 4 -> 1.07f;
            case 5 -> 1.22f;
            case 22,23,24 -> 1.1f;
            case 25,26 -> .81f;
            default -> 1.04f;
        };
    }
    private int ferramenta(Gxi g,Contexto c,int n,long agora,boolean local,boolean clicar,boolean segurar,boolean usar){
        // O golpe do jogo apenas dá partida. Vários blocos podem quebrar durante um único arco.
        boolean sinal=c.golpe&&(!golpeAnterior||c.progressoGolpe+.20f<faseAnterior);
        faseAnterior=c.progressoGolpe;golpeAnterior=c.golpe;
        if(sinal)ultimaAcao=agora;
        boolean repetir=local?segurar&&(c.golpe||agora-ultimaAcao<390000000L||Minecraft.getInstance().hitResult instanceof net.minecraft.world.phys.BlockHitResult hit&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK):c.golpe&&agora-ultimaAcao<390000000L;
        boolean iniciar=clicar||sinal||segurar&&c.golpe;
        if(inicio!=0){
            long periodo=(long)(duracao*1e9);
            if(agora-inicio>=periodo){
                // Ao soltar, concluir o retorno corrente. Nunca tocar golpes enfileirados nem recuperar tempo perdido.
                if(repetir||clicar||sinal){
                    long sobra=agora-inicio-periodo;
                    inicio=agora-(sobra<68000000L?sobra:0);
                    indice=selecionar(g,c,n,usar);
                    duracao=tempo(g,n,indice,usar,local);
                }else inicio=0;
            }
        }else if(iniciar){
            indice=selecionar(g,c,n,usar);
            duracao=tempo(g,n,indice,usar,local);
            inicio=agora;
        }
        c.golpe=inicio!=0;
        c.progressoGolpe=inicio==0?0:Math.clamp((agora-inicio)/(duracao*1e9f),0f,1f);
        if(inicio==0){c.recarga=false;return -1;}
        return g.estado("uso_"+indice);
    }
    private static float tempo(Gxi g,int n,int i,boolean usar,boolean local){
        int e=g.estado("uso_"+i);
        float d=usar&&e>=0?g.anims[g.estados[e].anim].comprimento*.83f:ciclo(n);
        return d;
    }
    private int luneta(Gxi g,Contexto c,long agora){
        float dt=ultimoUso==0?0:Math.clamp((agora-ultimoUso)*1e-9f,0,.1f);ultimoUso=agora;
        if(c.usando)ergueu=Math.clamp(Math.max(ergueu,c.tiquesUso/Luneta.TIQUES),0,1);
        else ergueu=Math.max(0,ergueu-dt/.30f);
        if(ergueu==0&&!c.usando){c.golpe=false;return -1;}
        c.golpe=true;
        c.progressoGolpe=c.usando?.4f*ergueu:1f-ergueu*(.30f/1.125f);
        return g.estado("uso_0");
    }
    private Gxi anterior;
    private boolean antes, direita, pendente, cheia, linha;
    private float duracao;
    static int numero(String id){
        return switch(id){
            case "kit_reparos" -> 1;
            case "enxada_semeadura" -> 2;
            case "machado_ressonancia" -> 3;
            case "picareta_fase" -> 4;
            case "pa_levitacao" -> 5;
            case "enxada_oficina" -> 6;
            case "enxada_liquens" -> 7;
            case "machado_oficina" -> 8;
            case "machado_abissal" -> 9;
            case "machado_liquens" -> 10;
            case "pederneira_oficina" -> 11;
            case "picareta_ferrita_trancada" -> 12;
            case "picareta_arco_seco" -> 13;
            case "picareta_turno_ferrita" -> 14;
            case "picareta_forja_cinerea" -> 15;
            case "picareta_silex" -> 16;
            case "picareta_vigia_da_queda" -> 17;
            case "picareta_ressonancia_abissal" -> 18;
            case "picareta_cartografo_das_fendas" -> 19;
            case "picareta_liquens_de_vidro" -> 20;
            case "pincel_oficina" -> 21;
            case "pa_arco_seco" -> 22;
            case "pa_oficina" -> 23;
            case "pa_abissal" -> 24;
            case "tesoura_oficina" -> 25;
            case "tesoura_liquens" -> 26;
            case "vara_oficina" -> 27;
            case "vara_abissal" -> 28;
            case "carga_galeria" -> 29;
            case "injetor_campo" -> 30;
            case "transmissor_fenda" -> 31;
            case "capacete_filtro" -> 32;
            case "viseira_resfriada" -> 33;
            case "capacete_oxigenador" -> 34;
            case "nadadeiras_vau" -> 35;
            case "peitoral_antidoto" -> 36;
            case "lanterna_termal" -> 37;
            case "bolsa_fria" -> 38;
            case "reserva_ar" -> 39;
            case "balde_oficina" -> 40;
            case "balde_abissal" -> 41;
            case "recuperacao" -> 42;
            case "bussola" -> 43;
            case "laco" -> 44;
            case "luneta" -> 45;
            case "mapa" -> 46;
            case "relogio" -> 47;
            case "trouxa" -> 48;
            case "etiqueta" -> 49;
            case "sela" -> 50;
            case "vara_cenoura" -> 51;
            case "vara_fungo" -> 52;
            case "arco_de_paralaxe" -> 53;
            case "arco_oficina" -> 54;
            case "crossbow_oficina" -> 55;
            case "shield_turno_ferrita" -> 56;
            case "shield_oficina" -> 57;
            case "spear_naris_oficina" -> 58;
            case "mace_forja_ignea" -> 59;
            case "anteparo_de_fase_v2" -> 60;
            case "besta_inducao" -> 61;
            case "lanca_vetor_v2" -> 62;
            case "maca_inercial_v2" -> 63;
            case "tridente_corrente_v2" -> 64;
            case "trident_ressonancia_abissal" -> 65;
            case "escudo_de_ferrita" -> 66;
            default -> -1;
        };
    }
    private static int selecionar(Gxi g,Contexto c,int n,boolean usar) {
        var lista=acoes.get(g.id);
        if(lista==null)return -1;
        String preferida=switch(n) {
            case 2 -> usar?"semear_p":"golpe_p";
            case 6,7 -> usar?"arar":"golpe";
            case 22,23 -> usar?lista[0]:"cavada";
            case 24 -> usar?lista[0]:"golpe";
            case 27,28 -> c.pescando?"lancar":"recolher";
            case 58,62,64,65 -> "estocada";
            default -> lista[0];
        };
        for(int i=0;i<lista.length;i++)if(lista[i].contains("_duas")&&preferida.equals(lista[i].replace("_duas","")))return i;
        for(int i=0;i<lista.length;i++)if(preferida.equals(lista[i]))return i;
        return 0;
    }
    int avancar(Gxi g,Contexto c,long agora,boolean previa) {
        if(!c.comCorpo||c.vestido||c.voo||!c.maoPrincipal||c.dono==null)return -1;
        boolean novaPilha=anterior!=g || agora-ultimoQuadro>320000000L;
        ultimoQuadro=agora;
        if(novaPilha){golpeAnterior=false;ultimaAcao=0;ergueu=0;ultimoUso=0;}
        boolean agua=c.pilha.is(net.minecraft.world.item.Items.WATER_BUCKET);
        if(novaPilha){anterior=g;antes=direita=pendente=false;inicio=0;cheia=agua;linha=c.pescando;}
        var mc=Minecraft.getInstance();
        int n=numero(g.id);
        if(n<1||g.estado("uso_0")<0)return -1;
        boolean local=c.dono==mc.player;
        boolean use=local&&mc.gui.screen()==null&&mc.options.keyUse.isDown();
        boolean apertou=use&&!direita;
        boolean tocar=c.golpe&&!antes;
        boolean continuar=local&&mc.gui.screen()==null&&mc.options.keyAttack.isDown()&&c.golpe;
        direita=use;antes=c.golpe;
        if(previa||c.usando&&!(n==21||n>=29&&n<=52||n==1)||c.dono.isUsingItem()&&!c.usando){
            inicio=0;pendente=false;ergueu=0;golpeAnterior=c.golpe;return -1;
        }
        if(n==45)return luneta(g,c,agora);
        if(n>=2&&n<=26){
            boolean atacar=local&&mc.gui.screen()==null&&mc.options.keyAttack.isDown();
            return ferramenta(g,c,n,agora,local,apertou&&(n==2||n==6||n==7||n==11||n>=21),atacar,use&&!atacar);
        }
        boolean objeto=n==1||n>=29&&n<=52;
        boolean pescar=n==27||n==28,balde=n==40||n==41;
        boolean mudou=balde&&cheia!=agua||pescar&&linha!=c.pescando;
        boolean animar=tocar||apertou&&(objeto||n==2||n==6||n==7||n==11||n>=21&&n<=26);
        int escolha=selecionar(g,c,n,use);
        if(balde||pescar){
            animar=mudou||apertou||tocar&&inicio==0;
            escolha=balde?((mudou?agua:!agua)?1:0):((mudou?c.pescando:!c.pescando)?0:1);
            if(mudou||apertou){
                if(inicio!=0&&indice==escolha&&agora-inicio<320000000L)animar=false;
                else{inicio=0;pendente=false;}
            }
            cheia=agua;linha=c.pescando;
        }
        if(inicio!=0&&agora-inicio>=(long)(duracao*1e9)){
            inicio=0;
            if(pendente&&continuar)animar=true;
            pendente=false;
        }
        if(n==58 && tocar && agora-inicio>175000000L)inicio=0;
        if(animar&&inicio!=0){
            if(agora-inicio>=duracao*820000000L && !continuar)inicio=0;
            else pendente=true;
        }
        if(inicio==0&&animar){
            indice=escolha;
            int e=g.estado("uso_"+indice);
            if(e<0)return -1;
            float tempo=g.anims[g.estados[e].anim].comprimento;
            duracao=tempo*(n==58||pescar||objeto?1f:n>=58?.78f:.83f);
            inicio=agora;
        }
        if(inicio==0)return -1;
        c.golpe=true;
        c.progressoGolpe=Math.clamp((agora-inicio)/(duracao*1e9f),0f,1f);
        return g.estado("uso_"+indice);
    }
}
