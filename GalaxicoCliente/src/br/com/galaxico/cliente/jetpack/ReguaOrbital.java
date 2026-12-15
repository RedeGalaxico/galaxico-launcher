package br.com.galaxico.cliente.jetpack;

/** A régua do servidor usa 58 pixels. A cabine e o HUD têm 18 segmentos cada. */
final class ReguaOrbital {
    private static final String PREFIXO="galaxico.cockpit.regua.velocidade.";
    private static volatile int segmentos=-1;
    private static volatile long instante;
    private ReguaOrbital(){}
    static void atualizar(String estado,String chave,long agora){
        int n=-1;
        if(estado.startsWith("Orb") && chave.startsWith(PREFIXO)){
            try {
                int pixels=Integer.parseInt(chave,PREFIXO.length(),chave.length(),10);
                if(pixels>=0&&pixels<=58)
                    n=pixels==0?0:pixels==58?18:Math.clamp(Math.round(pixels*18f/58f),1,17);
            } catch(NumberFormatException ignored){}
        }
        segmentos=n;
        instante=agora;
    }
    static int segmentos(int kmh,long agora){
        long idade=agora-instante;
        int n=segmentos;
        if(n>=0 && idade>=0 && idade<500_000_000L)return n;
        return Math.clamp((kmh+11)/12,0,18);
    }
}