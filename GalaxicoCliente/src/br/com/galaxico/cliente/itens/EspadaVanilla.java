package br.com.galaxico.cliente.itens;

import org.joml.Vector4f;

/** Sequência visual por mão e por jogador. O relógio e o dano continuam a cargo do jogo. */
final class EspadaVanilla {
    private static final String[] CORTES={"diagonal","retorno","alto","ascendente"};
    private int proximo,livreIdx,repouso;
    private float anterior,intervalo;
    private boolean balancando,pendente;
    final Vector4f livre=new Vector4f();
    float gesto,disponivel;

    void reiniciar(Gxi g){
        proximo=0;
        anterior=intervalo=gesto=disponivel=0;
        livre.zero();
        livreIdx=repouso=-1;
        pendente=balancando=false;
        if(!g.id.equals("espada_vanilla"))return;
        repouso=g.estado("repouso");
        for(int j=0;j<g.ossoNome.length;j++)if("__livre".equals(g.ossoNome[j]))livreIdx=j*9+3;
    }

    int escolher(Instancia i,Contexto c,float dt){
        boolean inicio=c.golpe&&(!balancando||c.progressoGolpe+.20f<anterior);
        anterior=c.progressoGolpe;
        balancando=c.golpe;
        intervalo+=dt;
        if(intervalo>1.44f)proximo=0;
        // Um único pedido em espera. O gesto precisa atravessar o ponto de contato
        // antes de ceder ao seguinte, inclusive quando se mantém o botão pressionado.
        if(inicio)pendente=true;
        boolean ativo=i.alvo>=0&&i.alvo!=repouso&&i.animAtual>=0;
        float u=ativo?i.t/i.g.anims[i.animAtual].comprimento:1;
        if(pendente&&u>=.66f){
            pendente=false;
            intervalo=0;
            int novo=i.g.estado(CORTES[proximo]);
            proximo=(proximo+1)%CORTES.length;
            return novo>=0?novo:repouso;
        }
        return ativo&&u<1?i.alvo:repouso;
    }

    void pose(Instancia i,float dt){
        float alvo=i.alvo==repouso?0:1;
        gesto+=Math.clamp(alvo-gesto,-4.7f*dt,9*dt);
        disponivel=Math.clamp(disponivel+(i.outraOcupada?-14:8)*dt,0,1);
        if(livreIdx<0)return;
        float[] v=i.fim;
        float x=v[livreIdx],y=v[livreIdx+1],z=v[livreIdx+2];
        livre.set(x,y,z,Pegada.curva((Math.abs(x)+Math.abs(y)+Math.abs(z))*1.42f));
    }
}
