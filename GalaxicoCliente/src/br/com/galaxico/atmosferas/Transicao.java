package br.com.galaxico.atmosferas;

/** Estado apenas da thread de desenho. Nunca dispara uma viagem nem controla a nave. */
public final class Transicao {
    private static Planeta alvo;
    private static float nevoa,pico;
    private static long ultimo,inicio;
    private static boolean entrando,atmosferaOrbital;
    public static float intensidade(){return nevoa;}
    public static Planeta atmosferaVisivel(){return atmosferaOrbital&&nevoa>0?alvo:null;}
    public static void limpar(){alvo=null;nevoa=pico=0;entrando=atmosferaOrbital=false;}
    private static float suave(double t){
        float x=(float)Math.clamp(t,0,1);
        return x*x*(3-2*x);
    }
    static float nevoaNaAproximacao(double distancia,int espessura){
        if(espessura==0)return suave((91-distancia)/61);
        return (float)Math.sqrt(Math.clamp(1-distancia/espessura,0,1));
    }
    public static void atualizar(Orbita.Vista vista,Planeta planeta){
        long agora=System.nanoTime();
        if(vista!=null&&vista.mundo()!=null){
            entrando=false;
            alvo=vista.mundo();
            int espessura=Orbita.espessuraAtmosfera();
            atmosferaOrbital=espessura>0;
            nevoa=nevoaNaAproximacao(vista.distancia(),espessura);
            ultimo=agora;
        }else if(alvo!=null&&planeta==alvo&&nevoa>0){
            if(!entrando){
                if(agora-ultimo>8_000_000_000L){limpar();return;}
                entrando=true;
                inicio=agora;
                pico=atmosferaOrbital?1:nevoa;
            }
            nevoa=pico*(1-suave((agora-inicio-120_000_000L)/1_650_000_000.));
            if(nevoa==0)limpar();
        }else if(vista==null||entrando||agora-ultimo>400_000_000L){
            limpar();
        }
    }
}
