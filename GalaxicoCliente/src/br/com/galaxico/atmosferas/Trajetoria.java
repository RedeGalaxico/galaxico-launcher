package br.com.galaxico.atmosferas;

import java.nio.ByteBuffer;

/** Posição virtual menos posição física. Cada troca de rota começa outra série. */
final class Trajetoria {
    record Vetor(double x,double y,double z) {
        boolean valido(){return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z);}
        double distancia(Vetor b){return Math.hypot(Math.hypot(x-b.x,y-b.y),z-b.z);}
    }
    private static final Vetor ZERO=new Vetor(0,0,0);
    private long geracao,tick;
    private Vetor anterior=ZERO,atual=ZERO,ultimo=ZERO;
    private double velocidade=-1;

    synchronized void limpar(){
        geracao=tick=0; Fluxo.reiniciar(0);
        anterior=atual=ultimo=ZERO;
        velocidade=-1;
    }
    synchronized void receber(byte[] msg,int escalaHorizontal){
        if(msg.length!=40)return;
        ByteBuffer b=ByteBuffer.wrap(msg);
        long g=b.getLong(),t=b.getLong();
        Vetor v=new Vetor(b.getDouble(),b.getDouble(),b.getDouble());
        if(g<0||t<0||!v.valido())return;
        if(g==0){limpar();return;}
        if(g!=geracao){
            geracao=g; Fluxo.reiniciar(g);
            anterior=atual=v;
            velocidade=0;
        }else{
            if(t<=tick)return;
            double nova=v.distancia(ultimo)*20/(t-tick)/(1.0-1.0/escalaHorizontal);
            if(!Double.isFinite(nova))return;
            velocidade=nova;
            Fluxo.receber(g,v.x()-ultimo.x(),v.y()-ultimo.y(),v.z()-ultimo.z(),nova,System.nanoTime());
        }
        tick=t;
        ultimo=v;
    }
    synchronized double velocidade(){return velocidade;}
    synchronized void avancar(){anterior=atual;atual=ultimo;}
    synchronized Vetor interpolar(double fracao){
        double t=Math.clamp(fracao,0.,1.);
        return new Vetor(anterior.x+(atual.x-anterior.x)*t,
                         anterior.y+(atual.y-anterior.y)*t,
                         anterior.z+(atual.z-anterior.z)*t);
    }
}
