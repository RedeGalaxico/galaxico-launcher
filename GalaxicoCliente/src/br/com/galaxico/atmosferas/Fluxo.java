package br.com.galaxico.atmosferas;

/** Apenas movimento aparente. Nunca escreve na câmera, na velocidade ou nos controles. */
public final class Fluxo {
    private Fluxo() {}
    public record Quadro(double x,double y,double z,double vx,double vy,double vz,double intensidade) {}
    private static long geracao,ultimoPacote,ultimoQuadro;
    private static double tx,ty,tz,vx,vy,vz,x,y,z,velocidade;
    private static final long NS=1_000_000_000L;

    static synchronized void reiniciar(long id){
        geracao=id;
        ultimoQuadro=ultimoPacote=0;
        tx=ty=tz=vx=vy=vz=x=y=z=velocidade=0;
    }

    // Mesma escala da leitura do velocímetro. A direção vem do servidor, incluindo a marcha a ré.
    static synchronized void receber(long id,double dx,double dy,double dz,double velocidade,long agora){
        if(id==0||geracao!=id||!Double.isFinite(velocidade))return;
        double norma=Math.sqrt(dx*dx+dy*dy+dz*dz);
        double fator=norma>1e-9?ritmo(velocidade)/norma:0;
        tx=dx*fator;ty=dy*fator;tz=dz*fator;
        Fluxo.velocidade=velocidade;
        ultimoPacote=agora;
    }
    public static synchronized double velocidadeRecente(long agora){
        if(geracao==0||ultimoPacote==0)return 0;
        double atraso=(agora-ultimoPacote)/(double)NS;
        return velocidade*(1-suave((atraso-.15)/.25));
    }
    static double ritmo(double v){
        if(v<=1.8)return 0;
        // Mais contraste no voo comum e ganho contínuo até o teto do supercruzeiro.
        return 93*(-Math.expm1(-(v-1.8)/48))+42*Math.log1p((Math.min(v,12000)-1.8)/150);
    }
    static double suave(double x){
        x=Math.clamp(x,0d,1d);
        return x*x*(3-2*x);
    }
    public static synchronized Quadro quadro(long agora){
        if(geracao==0||ultimoPacote==0)return null;
        double dt=ultimoQuadro==0?0:Math.clamp((agora-ultimoQuadro)/(double)NS,0.,.065);
        ultimoQuadro=agora;
        double atraso=(agora-ultimoPacote)/(double)NS;
        double ganho=1-suave((atraso-.15)/.15);
        // Integração analítica do filtro exponencial. A mesma curva a 30, 60 e 144 FPS.
        double tau=.071,k=-Math.expm1(-dt/tau);
        double ax=tx*ganho,ay=ty*ganho,az=tz*ganho;
        x+=ax*dt+(vx-ax)*(tau*k);
        y+=ay*dt+(vy-ay)*(tau*k);
        z+=az*dt+(vz-az)*(tau*k);
        vx+=k*(ax-vx);vy+=k*(ay-vy);vz+=k*(az-vz);
        double v=Math.sqrt(vx*vx+vy*vy+vz*vz);
        if(v<1)return null;
        return new Quadro(x,y,z,vx,vy,vz,suave(v/75));
    }
}
