package br.com.galaxico.cliente.armadura;

import static br.com.galaxico.cliente.armadura.EfeitosNaris.cor;
import static br.com.galaxico.cliente.armadura.EfeitosNaris.ciclo;

/** Projeções pontuais na junta que carrega a lente, o farol ou o projetor de fase. */
final class OpticaUmbra {
    private OpticaUmbra() {}

    private static final float[] ALCANCE = {.18f, 2.55f, 3.85f, 2.95f, 1.67f};
    private static final float[] ALTURA = {-.025f, -.89f, -.33f, .45f, .58f};

    static void desenhar(EfeitosNaris.Bocal b, float tempo, float energia, EfeitosNaris.Ponto out) {
        switch (b.tipo()) {
            case 18 -> constelacao(b, tempo, energia, out);
            case 19 -> farol(b, tempo, energia, out);
            case 20 -> fase(b, tempo, energia, out);
        }
    }

    private static void constelacao(EfeitosNaris.Bocal b, float t, float energia, EfeitosNaris.Ponto out) {
        float lado = Math.signum(b.x());
        float giro = .18f * (float)Math.sin(t * .064f + lado);
        float escala = 1 + energia * .22f;
        float ca = (float)Math.cos(giro), sa = (float)Math.sin(giro);
        for (int i=0; i<ALCANCE.length; i++) {
            int proximo = (i+1) % ALCANCE.length;
            float a=ALCANCE[i], h=ALTURA[i];
            float x=b.x()+lado*escala*(a*ca-h*sa), y=b.y()+h*ca+a*sa, z=b.z()-.34f*a;
            float pulso=.65f+.35f*(float)Math.cos(t*.14f-i);
            out.emitir(x,y,z,.15f,.032f,cor(0xf4dcff,pulso));
            out.emitir(x,y,z,.035f,.13f,cor(0xe3bfff,pulso));
            out.emitir(x,y,z,.20f,.20f,cor(b.rgb(),.14f*pulso));
            for(int j=1;j<8;j++){
                float f=j/8f, u=a+(ALCANCE[proximo]-a)*f, v=h+(ALTURA[proximo]-h)*f;
                out.emitir(b.x()+lado*escala*(u*ca-v*sa),b.y()+v*ca+u*sa,b.z()-.34f*u,
                    .045f,.036f,cor(0xd59cff,.43f*pulso));
            }
        }
    }

    private static void farol(EfeitosNaris.Bocal b, float t, float energia, EfeitosNaris.Ponto out) {
        // As três venezianas emitem em alturas diferentes; cada fresta tem seu próprio raio.
        float curso = b.y()+4.84f;
        float pulso = .56f+.44f*(float)Math.cos(t*.09f);
        for(int i=1;i<15;i++){
            float f=i/15f, dist=f*(3.5f+.65f*energia);
            float y=b.y()+curso*.49f*f;
            float z=b.z()+f*.48f*(float)Math.sin(t*.073f);
            out.emitir(b.x()-dist,y,z,.14f,.027f,cor(0xffd073,(1-f)*(.42f+.45f*pulso)));
        }
        for(int i=0;i<5;i++){
            float f=ciclo(t*.025f+i*.217f+b.y()*.11f);
            float s=.044f+.065f*(1-f);
            out.emitir(b.x()-.45f-3.7f*f,b.y()+curso*.58f*f-.68f*f*f,
                b.z()+.72f*f*(float)Math.sin(i*3.2f),s,s,cor(0xffbf57,(1-f)*pulso));
        }
    }

    private static void fase(EfeitosNaris.Bocal b, float t, float energia, EfeitosNaris.Ponto out) {
        float lado=Math.signum(b.x());
        for(int k=0;k<2;k++){
            float f=ciclo(t*.038f+k*.5f);
            float x=b.x()+lado*(.32f+1.03f*f), y=b.y()+.15f+f*(.93f+.45f*energia);
            float r=.82f-.15f*f, brilho=(1-f)*.78f;
            for(int j=0;j<8;j++){
                float d=r*(j/4f-1);
                for(int sinal=-1;sinal<=1;sinal+=2){
                    out.emitir(x,y+d,b.z()+sinal*r,.045f,.11f,cor(0xdca8ff,brilho));
                    out.emitir(x,y+sinal*r,b.z()+d,.06f,.055f,cor(b.rgb(),brilho));
                }
            }
        }
        for(int i=0;i<9;i++){
            float f=ciclo(t*.046f+i*.38197f);
            float tamanho=.045f+.09f*(1-f);
            out.emitir(b.x()+lado*(.31f+.91f*f),b.y()+.62f+2.95f*f*f,
                b.z()+f*.8f*(float)Math.cos(i*3.8f),tamanho,tamanho,cor(b.rgb(),.78f*(1-f)));
        }
    }
}
