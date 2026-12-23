package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.armadura.Modelo;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Balanço dos tecidos de uma peça: cada osso é um pêndulo amortecido puxado pelo vento do movimento, pela gravidade e pelas pernas. */
final class Tecidos {
    final Modelo modelo;
    /** Peça que este balanço move; -1 = o modelo inteiro (armaduras com peças móveis, que olham umas às outras). */
    private final int peca;
    final br.com.galaxico.cliente.armadura.movel.Movel movel;
    private float relogio;
    private final boolean novo, especial;
    private float corrida, flutua, inercia, descida, pouso;
    // A resposta depende da peça equipada e do jogador. Não há relógio global compartilhado.
    private static float aproxima(float atual,float alvo,float taxa,float dt) {
        return atual+(alvo-atual)*(1-(float)Math.exp(-taxa*dt));
    }
    private final float[] x, z, vx, vz, estufa, torce;

    Tecidos(Modelo modelo, int peca) {
        this.modelo = modelo;
        int skin=Integer.parseInt(modelo.id.substring(modelo.id.lastIndexOf('_')+1));
        novo=skin>=5; especial=skin>=8;
        movel = modelo.movel ? br.com.galaxico.cliente.armadura.movel.Movel.criar(modelo) : null;
        this.peca = movel != null ? -1 : peca;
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
        }
        float agita = .9f + Math.min(rapido, 7) * .55f + queda * .12f, inclina = pose.v[Pose.INCLINA] * (1 - deitado);
        relogio += dt * (1.5f + Math.min(rapido, 7) * 1.25f + queda * .1f); // somado aos poucos: a ondulação não salta quando o vento muda
        if (br.com.galaxico.cliente.Opcoes.tecidos) for (int i = 0; i < x.length; i++) {
            var t = modelo.tecidos[i];
            if (peca >= 0 && modelo.ossos[t.osso()].peca() != peca) continue;
            String nome=modelo.ossos[t.osso()].nome();
            double fase = relogio + t.fase() * 2 * Math.PI;
            float s = (float) (.8 * Math.sin(fase) + .2 * Math.sin(fase * 2.3 + 1.3));
            // a inclinação do tronco leva o pano junto; a gravidade o traz de volta à vertical
            float tz = ventoZ - inclina, tx = ventoX;
            float fora = tx * t.dx() + tz * t.dz();
            float aberto = Math.max(1.2f + agita * .5f * (s + 1), fora + queda - sobe + agita * s);
            aberto = Math.max(aberto, perna(t, pose));
            float ladoX = tx - fora * t.dx(), ladoZ = tz - fora * t.dz();
            float alvoX = (aberto * t.dx() + ladoX * .45f) * t.peso(), alvoZ = (aberto * t.dz() + ladoZ * .45f) * t.peso();
            boolean ponta=nome.endsWith("_tip")||!especial&&nome.endsWith("Tail");
            if(novo && t.peso()>=.25f){
                // O vento levanta as abas a partir da cintura. As pontas recebem a onda depois da raiz.
                float ondula=(float)Math.sin(fase*(ponta?1.21:1.0)-(ponta?1.4:0));
                float vento=(especial?1f:.62f)*(ponta?1.06f:.78f);
                float sobePano=vento*(flutua*(ponta?8:4)+ondula*(.5f+2*corrida+3*flutua)-pouso*6);
                float lado=vento*(inercia*9+ondula*(ponta?3.5f:1.6f)*corrida);
                alvoX+=(sobePano*t.dx()+lado*t.dz())*t.peso();
                alvoZ+=(sobePano*t.dz()-lado*t.dx())*t.peso();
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
        if (movel != null) a.mover(movel, dt, relogio, corrida, flutua, inercia, descida, pouso);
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