package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.anim.PrimeiraPessoa;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/** O centro de rotação é o ponto que toca a palma. O deslocamento do passo
 * entra antes da peça, e o braço lê o mesmo ponto depois da transformação. */
final class Pegada {
    static boolean arco(String id){return id.equals("arco_de_paralaxe")||id.equals("arco_oficina");}
    static boolean besta(String id){return id.equals("besta_inducao")||id.equals("crossbow_oficina");}
    static boolean propria(String id){return arco(id)||besta(id)||id.equals("corte_ion")||id.equals("espada_vanilla");}
    static float curva(float x){x=Math.clamp(x,0,1);return x*x*(3-2*x);}

    private static int palma(Gxi g){
        return g.locator(g.id.equals("crossbow_oficina") ? "palma" : "mao_principal");
    }

    // Pacotes mais antigos podem fornecer o mesmo id sem as âncoras da animação.
    static boolean compativel(Gxi g){
        return !propria(g.id) || g.ossoFp>=0 && palma(g)>=0
            && (!arco(g.id) || g.locator("mao_secundaria")>=0);
    }

    static boolean aplicar(Quadro q,PoseStack p){
        var g=q.g;
        var i=q.inst;
        int loc=palma(g);
        int fp=g.ossoFp*9;
        float[] f=i.fim;
        if(loc<0 || 3*loc+2>=g.locPos.length || fp<0 || fp+5>=f.length)return false;
        String id=g.id;
        float baixa=(q.maoPrincipal?Troca.principal:Troca.outra).baixa;
        boolean outro=!q.maoPrincipal&&Troca.principal.mostraArco();
        float lado=q.maoDireita||outro?1:-1;
        p.last().set(PrimeiraPessoa.poseBase());
        float escala;
        var rot=new Quaternionf();
        if(arco(id)){
            boolean tec=id.equals("arco_de_paralaxe");
            float u=curva(i.levantar)*(1-baixa);
            PrimeiraPessoa.passo(p,-1,(1-u)*.92f*(1-baixa));
            // O arco viaja rente ao quadril, no sentido da passada, com a corda por cima.
            float passoArco=PrimeiraPessoa.passoArco();
            float aberto=curva((i.levantar-.06f)/.88f)*(1-baixa);
            float x=(-.546f-.082f*passoArco)*(1-aberto)+.134f*aberto-.08f*baixa;
            float y=(-.442f-.09f*passoArco)*(1-u)-.244f*u+.07f*4*u*(1-u)-.59f*baixa;
            float z=-1.024f-(tec?.351f:.261f)*u+.11f*baixa;
            p.translate(x,y+.004f*f[fp+4],z);
            rot.rotationXYZ(-.57f-.91f*passoArco-.54f*baixa,-.33f+.25f*passoArco,.31f-.29f*passoArco+.27f*baixa)
               .slerp(new Quaternionf().rotationXYZ(0,0,0),u)
               .rotateXYZ((1+f[fp])*Gxi.RAD,(tec?-85:-84)*Gxi.RAD,0);
            escala=tec?.65f:.635f;
        }else if(besta(id)){
            boolean tec=id.equals("besta_inducao");
            // O deslocamento do eixo é comum ao corpo e à palma, inclusive durante a soltura.
            float a=curva(f[fp+4]/(tec?4.08605f:4.65331f));
            PrimeiraPessoa.passo(p,lado,(1-.82f*a)*(1-baixa));
            p.translate(lado*(.342f+.024f*4*a*(1-a)+.067f*baixa+f[fp+3]*.063f),
                -.354f+(g.modelo.equals("vanilla_crossbow")?.031f:.069f)*a-.46f*baixa,-.845f+.018f*a+.037f*f[fp+5]+.108f*baixa);
            rot.rotationXYZ(f[fp]*Gxi.RAD-.81f*baixa,lado*f[fp+1]*Gxi.RAD,lado*(f[fp+2]*Gxi.RAD+.17f*baixa))
               .rotateXYZ(-86.909f*Gxi.RAD,lado*16.676f*Gxi.RAD,lado*12.872f*Gxi.RAD);
            escala=tec?.78f:.822f;
        }else{
            float gesto=id.equals("espada_vanilla")?i.espada.gesto:i.corte.gesto;
            PrimeiraPessoa.passo(p,lado,(1-gesto)*(1-baixa));
            p.translate(lado*(.375f+f[fp+3]/16+.11f*baixa),-.316f+f[fp+4]/16-.57f*baixa,-.83f+f[fp+5]/16+.12f*baixa);
            rot.rotationZYX(lado*(f[fp+2]*Gxi.RAD-.77f*baixa),lado*f[fp+1]*Gxi.RAD,f[fp]*Gxi.RAD-.95f*baixa);
            escala=.89f;
        }
        p.last().rotate(rot);
        p.scale(escala,escala,escala);
        p.translate(-g.locPos[3*loc]/16,-g.locPos[3*loc+1]/16,-g.locPos[3*loc+2]/16);
        return true;
    }
}

