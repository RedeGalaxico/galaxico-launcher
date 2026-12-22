package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.armadura.Modelo;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Balanço dos tecidos de uma peça: cada osso é um pêndulo amortecido puxado pelo vento do movimento, pela gravidade e pelas pernas. */
final class Tecidos {
    final Modelo modelo;
    private final int peca;
    private float relogio;
    private final boolean novo, especial;
    private float faseEngrenagem,corrida, flutua, inercia, giroRotor, descida, pouso;
    // A resposta depende da peça equipada e do jogador. Não há relógio global compartilhado.
    private static float aproxima(float atual,float alvo,float taxa,float dt) {
        return atual+(alvo-atual)*(1-(float)Math.exp(-taxa*dt));
    }
    private final float[] x, z, vx, vz, estufa, torce;

    Tecidos(Modelo modelo, int peca) {
        this.modelo = modelo;
        int skin=Integer.parseInt(modelo.id.substring(modelo.id.lastIndexOf('_')+1));
        novo=skin>=5; especial=skin>=8;
        this.peca = peca;
        int n = modelo.tecidos.length;
        x = new float[n]; z = new float[n]; vx = new float[n]; vz = new float[n]; estufa = new float[n]; torce = new float[n];
    }

    /** rotX, rotY, rotZ (radianos, eixos do ModelPart) e estufa de cada tecido. */
    float[] valores() {
        var s = new float[x.length * 4 + (especial?3:0)];
        float rad = (float) Math.PI / 180;
        for (int i = 0; i < x.length; i++) {
            s[i * 4] = z[i] * rad;
            s[i * 4 + 1] = torce[i] * rad;
            s[i * 4 + 2] = -x[i] * rad;
            s[i * 4 + 3] = estufa[i];
        }
        if(especial){s[s.length-3]=corrida;s[s.length-2]=flutua;s[s.length-1]=pouso;}
        return s;
    }

    void mover(float dt, float tempo, Animador a, Pose pose, AvatarRenderState estado) {
        float deitado = a.deitado(), rapido = (float) Math.hypot(a.frente(), a.direita());
        // vento do movimento no corpo: frente do boneco é -Z e a direita dele é -X
        float ventoZ = Math.clamp(a.frente() * 5.6f, -26, 34) * (1 - deitado), ventoX = Math.clamp(a.direita() * 5f + a.giro() * .05f, -26, 26) * (1 - deitado);
        float queda = Math.clamp(-a.subida() - 1, 0, 20) * 2.4f * (1 - deitado), sobe = Math.clamp(a.subida(), 0, 9) * .5f;
        if(novo){
            corrida=aproxima(corrida,Math.min(1,rapido/5.6f),7,dt);
            float desce=Math.clamp(queda/24f,0,1);
            pouso=aproxima(pouso,0,8,dt);
            if(descida>desce+.08f) pouso=Math.min(1,pouso+descida-desce);
            descida=desce;
            flutua=aproxima(flutua,desce,desce>flutua?6:9,dt);
            inercia=aproxima(inercia,Math.clamp(a.giro()/185f,-1,1),8,dt);
            // A rotação acumula fase em vez de saltar ao iniciar e interromper a corrida.
            faseEngrenagem=(faseEngrenagem+dt*(.42f+.55f*corrida+.31f*flutua))%6.2831855f;
            giroRotor=(giroRotor+dt*(5.5f*corrida*corrida+7.3f*flutua+1.1f*pouso))%6.2831855f;
        }
        float agita = .9f + Math.min(rapido, 7) * .55f + queda * .12f, inclina = pose.v[Pose.INCLINA] * (1 - deitado);
        relogio += dt * (1.5f + Math.min(rapido, 7) * 1.25f + queda * .1f); // somado aos poucos: a ondulação não salta quando o vento muda
        for (int i = 0; i < x.length; i++) {
            var t = modelo.tecidos[i];
            if (modelo.ossos[t.osso()].peca() != peca) continue;
            String nome=modelo.ossos[t.osso()].nome();
            if(especial && t.peso()==0f) {
                if(nome.startsWith("rotor")){
                    float giro=(nome.endsWith("-1")?-1:1)*giroRotor*57.29578f;
                    if(nome.startsWith("rotorX")) z[i]=giro; else x[i]=-giro;
                    continue;
                }
                if(nome.startsWith("orbita")){
                    int j=nome.charAt(6)-'0';
                    torce[i]=faseEngrenagem*57.29578f*(j==0?-2:j==1?1:-1);
                    continue;
                }
                if(nome.equals("arvore")){x[i]=4.6f*(float)Math.sin(relogio*.8f)+2*inercia;continue;}
                if(nome.equals("rodaAgua")){x[i]=faseEngrenagem*57.29578f;continue;}
                if(nome.startsWith("copa")){
                    int j=nome.charAt(4)-'0';
                    float s=nome.endsWith("D")?-1:1;
                    float abrir=(float)Math.sin(relogio*1.61f-j*.43f);
                    x[i]=aproxima(x[i],s*((j-2.5f)*(corrida*1.25f-flutua*2.1f)+abrir*3.1f),9,dt);
                    torce[i]=s*(3*abrir+8*corrida);
                    continue;
                }
                if(nome.startsWith("vela")){
                    float k=nome.charAt(4)-'0'-3;
                    float vento=(float)Math.sin(relogio*1.34f-k*.31f);
                    float abertura=k*(.52f+2.3f*flutua-1.32f*corrida)+vento*(.5f+corrida)+inercia*5;
                    x[i]=aproxima(x[i],-abertura,10,dt);
                    z[i]=aproxima(z[i],3.5f+17*corrida+34*flutua+vento*1.6f,7,dt);
                    continue;
                }
                if(nome.equals("espelhos")||nome.equals("irisUmbra")){
                    x[i]=(float)Math.sin(relogio*.69f)*(nome.equals("espelhos")?9:17)+inercia*3;
                    continue;
                }
            }
            double fase = relogio + t.fase() * 2 * Math.PI;
            float s = (float) (.8 * Math.sin(fase) + .2 * Math.sin(fase * 2.3 + 1.3));
            // a inclinação do tronco leva o pano junto; a gravidade o traz de volta à vertical
            float tz = ventoZ - inclina, tx = ventoX;
            float fora = tx * t.dx() + tz * t.dz();
            float aberto = Math.max(1.2f + agita * .5f * (s + 1), fora + queda - sobe + agita * s);
            aberto = Math.max(aberto, perna(t, pose));
            float ladoX = tx - fora * t.dx(), ladoZ = tz - fora * t.dz();
            float alvoX = (aberto * t.dx() + ladoX * .45f) * t.peso(), alvoZ = (aberto * t.dz() + ladoZ * .45f) * t.peso();
            boolean ponta=nome.endsWith("_tip")||nome.endsWith("Tail")||nome.startsWith("duna");
            if(novo && t.peso()>=.25f){
                // O vento levanta as abas a partir da cintura. As pontas recebem a onda depois da raiz.
                float ondula=(float)Math.sin(fase*(ponta?1.21:1.0)-(ponta?1.4:0));
                float vento=(especial?1f:.62f)*(ponta?1.06f:.78f);
                float sobePano=vento*(flutua*(ponta?8:4)+ondula*(.5f+2*corrida+3*flutua)-pouso*6);
                float lado=vento*(inercia*9+ondula*(ponta?3.5f:1.6f)*corrida);
                alvoX+=(sobePano*t.dx()+lado*t.dz())*t.peso();
                alvoZ+=(sobePano*t.dz()-lado*t.dx())*t.peso();
                if(modelo.id.equals("aurea_8") && nome.startsWith("skirt_") && t.dz()>.3f) alvoZ=Math.min(alvoZ,ponta?12:26);
                if(nome.startsWith("duna")){
                    // O manto cai a partir do ombro, separado do movimento rígido do braço.
                    float braco=pose.v[Pose.BRACO];
                    alvoZ=Math.clamp(alvoZ+(-Math.min(0,braco)*.58f+5+6*ondula*corrida)*t.peso(),0,39);
                }
            }
            float forca = t.peso() < .2f ? 260 : 130, atrito = t.peso() < .2f ? 26 : 13;
            if(novo && ponta && t.peso()>=.25f){forca=especial?83:102;atrito=especial?10.8f:12;}
            for (int k = 0; k < 3; k++) {
                float h = dt / 3;
                vx[i] += ((alvoX - x[i]) * forca - vx[i] * atrito) * h;
                vz[i] += ((alvoZ - z[i]) * forca - vz[i] * atrito) * h;
                x[i] += vx[i] * h;
                z[i] += vz[i] * h;
            }
            // nunca entra no corpo
            float dentro = x[i] * t.dx() + z[i] * t.dz(), minimo = perna(t, pose) * t.peso() * .9f;
            if (dentro < minimo) { x[i] += (minimo - dentro) * t.dx(); z[i] += (minimo - dentro) * t.dz(); }
            torce[i] = (float) Math.cos(fase) * t.peso() * t.torcao() * Math.min(agita * .6f, 3);
            estufa[i] = t.estufa() * Math.min(.14f, .012f * (s + 1) * .5f + rapido * .006f + queda * .004f);
        }
    }

    /** A coxa empurra o painel que está na frente ou atrás dela. */
    private static float perna(Modelo.Tecido t, Pose pose) {
        if (t.perna() == 0) return 0;
        float maior = 0;
        for (int l = 0; l < 2; l++) {
            if (t.perna() == 1 && l == 1 || t.perna() == -1 && l == 0) continue;
            float frente = pose.v[Pose.PERNA + l * 4] , dobra = pose.v[Pose.PERNA + l * 4 + 3], fora = pose.v[Pose.PERNA + l * 4 + 1];
            float inclina = pose.v[Pose.INCLINA];
            float empurra = t.dz() < -.3f ? frente + inclina * .6f : t.dz() > .3f ? Math.max(-frente - inclina, (dobra - frente) * .35f) : fora;
            maior = Math.max(maior, empurra);
        }
        return Math.clamp(maior * .9f, 0, 88);
    }
}