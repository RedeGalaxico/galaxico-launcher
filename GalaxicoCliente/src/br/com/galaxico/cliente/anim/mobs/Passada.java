package br.com.galaxico.cliente.anim.mobs;

import br.com.galaxico.cliente.anim.PassosMobs;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Odômetro da criatura. A fase é a distância interpolada, não o tempo do renderizador.
 * O estado enviado ao desenho é uma cópia, comum a corpo, roupa e equipamento. */
public final class Passada {
    public interface Dono { Passada galaxico$trilha(); }
    public interface Dados { Quadro galaxico$passada(); }
    public static final class Quadro {
        public float fase, peso, corrida, comprimento, frente, lateral;
        public float ar, progresso, pouso, rampa, velocidade, vertical;
        public boolean guiaDireita, noSolo;
        public boolean ativa;
        private float duracaoApoio=.5f;
        // Na corrida a sola percorre a mesma distância em menos tempo.
        // O intervalo restante é de suspensão, sobretudo em patas curtas.
        float fasePerna(float f) {
            return f<duracaoApoio?.5f*f/duracaoApoio:.5f+.5f*(f-duracaoApoio)/(1-duracaoApoio);
        }
        final Apoio[] apoios={new Apoio(),new Apoio(),new Apoio(),new Apoio()};
    }
    /** Transformação do ponto de contato do mundo para a orientação atual do corpo. */
    static final class Apoio {
        float x,z,sen,cos,altura,bordaX,bordaZ;
    }
    private static final class Contato {
        double x,z,yaw;
        boolean firme;
        float sobraX,sobraZ,sobraSen,sobraCos;
        void atualizar(Apoio saida,double cx,double cz,double ang,float px,float f,float avanco,float frente,float lado,float comprimento) {
            // Uma queda de FPS pode pular a fase aérea inteira. Nesse caso a pata
            // já pertence a outro ciclo e não pode reutilizar a marca anterior.
            if (avanco>f) {
                firme=false;
                sobraX=sobraZ=sobraSen=sobraCos=0;
            }
            if (f>=.5f) {
                // Soltar o contato progressivamente quando o pé sai do chão em curva.
                firme=false;
                float u=Math.min(1,(f-.5f)*3);
                float k=1-u*u*(3-2*u);
                saida.x=sobraX*k;
                saida.z=sobraZ*k;
                saida.sen=sobraSen*k;
                saida.cos=1+sobraCos*k;
                return;
            }
            if (!firme) {
                // A fração após o contato evita arredondar a passada ao quadro mais próximo.
                float curso=(f-.25f)*comprimento/px;
                double localX=-curso*lado, localZ=curso*frente;
                yaw=ang;
                x=cx+Math.cos(ang)*localX+Math.sin(ang)*localZ;
                z=cz+Math.sin(ang)*localX-Math.cos(ang)*localZ;
            }
            firme=true;
            saida.sen=(float)Math.sin(ang-yaw);
            saida.cos=(float)Math.cos(ang-yaw);
            saida.x=(float)(((x-cx)*Math.cos(ang)+(z-cz)*Math.sin(ang))*px);
            saida.z=(float)(((x-cx)*Math.sin(ang)-(z-cz)*Math.cos(ang))*px);
            sobraX=saida.x+(f-.25f)*comprimento*lado;
            sobraZ=saida.z-(f-.25f)*comprimento*frente;
            sobraSen=saida.sen;
            sobraCos=saida.cos-1;
        }
    }
    private final Contato[] contatos={new Contato(),new Contato(),new Contato(),new Contato()};
    private double x,y,z;
    private final BlockPos.MutableBlockPos bloco=new BlockPos.MutableBlockPos();
    private float vertical, ar, progresso, impacto, queda, rampa, tempoAr, repouso, descida;
    private float desdePouso=20;
    private boolean saltando, guiaDireita;
    private float tempo=Float.NaN, fase, velocidade, peso, frente=1, lado, orientacao;
    private final float comprimento;
    private final float faseDianteira;
    private final float grausPorCiclo;

    public Passada(Mob mob) {
        String id=EntityType.getKey(mob.getType()).getPath();
        var perfil=Perfil.de(id);
        grausPorCiclo=switch (id) {
            case "cow","sheep","horse","donkey","mule","llama","camel","camel_husk",
                 "hoglin","goat","polar_bear","panda","fox","pig","creeper","ocelot",
                 "wolf","armadillo" -> 85;
            default -> 140;
        };
        faseDianteira=(id.startsWith("camel")?1:.5f)-(perfil==null?0:Math.min(.07f,.13f*perfil.atraso()));
        comprimento=switch (id) {
            case "horse","donkey","mule" -> 17;
            case "cow","sheep" -> 16.8f;
            case "goat","polar_bear","panda" -> 13;
            case "hoglin","llama" -> 18;
            case "camel","camel_husk" -> 27;
            case "fox","pig","creeper","ocelot" -> 8.6f;
            case "wolf" -> 11.8f;
            case "armadillo","frog" -> 4.3f;
            case "chicken" -> 6.8f;
            case "parrot" -> 3.1f;
            case "enderman" -> 27;
            case "warden","strider" -> 20;
            case "spider","cave_spider" -> 13;
            case "skeleton","stray","parched","wither_skeleton","zombie","husk","drowned","piglin",
                 "piglin_brute","zombified_piglin","villager","witch","pillager","vindicator" -> 19;
            default -> 0;
        };
    }

    public static Quadro de(LivingEntityRenderState s) {
        return ((Dados)(Object)s).galaxico$passada();
    }
    public static void extrair(LivingEntity e,LivingEntityRenderState s,ModelPart raiz) {
        var q=de(s);
        q.ativa=false;
        if (!(e instanceof Mob) || !(e instanceof Dono dono)) return;
        var p=dono.galaxico$trilha();
        if (p.comprimento==0) return;
        if (!PassosMobs.ativo(s) || e.isPassenger() || e.onClimbable()
                || s instanceof net.minecraft.client.renderer.entity.state.ParrotRenderState && !e.onGround()) {
            p.tempo=Float.NaN;
            return;
        }
        boolean chao=e.onGround() || e.isNoGravity() || e.isInLava();
        float escala=raiz.getInitialPose().zScale();
        p.atualizar(s,q,escala,chao);
        if (q.ativa) {
            for (Apoio a:q.apoios) a.altura=a.bordaX=a.bordaZ=0;
            if (q.ar<.98f && !e.isInLava() && s.distanceToCameraSq<48*48)
                Bones.terreno(raiz,p,e,s,q,16/Math.max(.1f,s.scale*escala));
        }
    }

    // Consulta só durante a extração da pose, nunca na fila de desenho.
    float piso(LivingEntity e,double x,double y,double z) {
        var mundo=e.level();
        bloco.set(x,y+.6,z);
        if (!mundo.hasChunkAt(bloco)) return 0;
        int fim=(int)Math.floor(y-.95);
        for (int i=bloco.getY();i>=fim;i--) {
            bloco.setY(i);
            var estado=mundo.getBlockState(bloco);
            if (estado.isAir()) continue;
            var forma=estado.getCollisionShape(mundo,bloco);
            if (forma.isEmpty()) continue;
            // Para a face Y, VoxelShape consulta as outras coordenadas em ordem Z,X.
            double topo=i+forma.max(Direction.Axis.Y,z-bloco.getZ(),x-bloco.getX());
            if (Double.isFinite(topo)) return topo>y+.64?0:(float)(topo-y);
        }
        return 0;
    }

    private void atualizar(LivingEntityRenderState s,Quadro q,float escala,boolean chao) {
        float dt=s.ageInTicks-tempo;
        double dx=s.x-x,dz=s.z-z;
        float px=16/Math.max(.1f,s.scale*escala);
        float curso=(float)Math.hypot(dx,dz)*px;
        float avanco=0;
        double dy=s.y-y;
        if (!Float.isFinite(dt) || dt<0 || dt>4 || Math.abs(dy)>Math.max(1.6,dt*2) || curso>Math.max(10,dt*10)) {
            fase=.25f;
            peso=velocidade=0;
            frente=1;
            lado=0;
            vertical=ar=impacto=queda=rampa=tempoAr=repouso=descida=0;
            desdePouso=20;
            progresso=.5f;
            saltando=false;
        } else if (dt>0) {
            float fator=1-(float)Math.exp(-dt*1.1f);
            velocidade+=fator*(curso/dt-velocidade);
            float vy=(float)(dy/dt);
            vertical+=fator*(vy-vertical);
            repouso=Math.abs(vy)<.006f?repouso+dt:0;
            // O pacote de chão pode chegar antes do final da interpolação vertical.
            // No ápice, a interpolação pode manter Y quase invariável por três
            // ticks. Só a altura estável por mais tempo substitui o sinal do chão.
            boolean apoiado=chao && vy>-.065f && (!saltando || vy<.065f) || repouso>5;
            tempoAr=apoiado?0:tempoAr+dt;
            descida=apoiado?0:Math.max(0,descida-(float)dy);
            boolean salto=!apoiado && (saltando || vertical>.105f || descida>.52f && tempoAr>2);
            boolean emendou=saltando && queda>.06f && vy>.1f && progresso>.52f;
            if (salto && (!saltando || emendou)) {
                guiaDireita=emendou?!guiaDireita:fase>=.5f;
                progresso=vertical>0?0:.55f;
                if (emendou) {
                    progresso=0;
                    queda=0;
                    ar=Math.min(.48f,ar);
                }
            }
            desdePouso+=dt;
            if (salto) {
                queda=Math.max(queda,Math.max(-vertical,-vy));
                progresso=Math.max(progresso,Math.clamp((.38f-vertical)/.76f,0,1));
            } else if (saltando) {
                impacto=Math.clamp((queda-.025f)*3.6f,0,1);
                desdePouso=queda=0;
                fase=guiaDireita?0:.5f;
            }
            saltando=salto;
            ar=Math.clamp(ar+(salto?dt/2.1f:-dt/1.8f),0,1);
            rampa+=fator*((salto?0:Math.clamp(vy*4,-1,1))-rampa);
            if (curso>.00001f) {
                double yaw=Math.toRadians(s.bodyRot), sen=Math.sin(yaw), cos=Math.cos(yaw);
                // Em uma meia-volta o quadril percorre um arco mesmo se o centro
                // quase não saiu do lugar. Trocar o apoio antes de cruzar as pernas.
                float giro=Math.abs((float)Math.IEEEremainder(s.bodyRot-orientacao,360));
                // A passada lateral tem alcance menor. Somar a rotação, pois o
                // pé de fora também faz a curva enquanto a criatura avança.
                float lateral=(float)Math.abs((dx*cos+dz*sen)*px/curso);
                float re=(float)Math.max(0,(dx*sen-dz*cos)*px/curso);
                float linear=curso/ciclo();
                float deslocamento=linear*(1+.68f*lateral+.32f*re);
                float arco=giro/grausPorCiclo;
                avanco=Math.min(Math.max(linear,.28f*dt),deslocamento+arco);
                double d=avanco*ciclo()/px;
                float f=(float)((dz*cos-dx*sen)/d), l=(float)((dx*cos+dz*sen)/d);
                float dir=peso<.1f?1:1-(float)Math.exp(-dt*2);
                frente+=dir*(f-frente);
                lado+=dir*(l-lado);
                // A passada não continua pedalando durante o voo.
                if (salto) avanco*=1-ar;
                fase+=avanco;
                fase-=(float)Math.floor(fase);
            }
            float alvo=Math.clamp((velocidade-.025f)/.38f,0,1);
            peso+=Math.min(1,dt*(alvo>peso?.82f:.39f))*(alvo-peso);
        }
        x=s.x; y=s.y; z=s.z; tempo=s.ageInTicks; orientacao=s.bodyRot;
        q.noSolo=chao;
        q.velocidade=velocidade;
        q.vertical=vertical;
        q.progresso=progresso;
        q.guiaDireita=guiaDireita;
        q.ar=ar*ar*(3-2*ar);
        float t=desdePouso/1.25f;
        q.pouso=t<7?impacto*t*(float)Math.exp(1-t):0;
        q.rampa=rampa;
        q.peso=Math.max(peso,Math.max(q.ar,q.pouso));
        q.ativa=q.peso>.005f;
        q.fase=fase;
        q.comprimento=comprimento;
        q.frente=frente;
        q.lateral=lado;
        q.corrida=Math.clamp((velocidade-2.55f)/2.6f,0,1);
        q.duracaoApoio=.5f*comprimento/ciclo();
        double ang=Math.toRadians(s.bodyRot);
        for (int i=0;i<4;i++) {
            float passo=fase+(i>=2?faseDianteira:0)+.5f*(i%2);
            float original=passo-(float)Math.floor(passo);
            float f=q.fasePerna(original);
            if (!q.ativa || saltando) {
                var c=contatos[i];
                c.firme=false;
                c.sobraX=c.sobraZ=c.sobraSen=c.sobraCos=0;
                var apoio=q.apoios[i];
                apoio.sen=0; apoio.cos=1;
                apoio.x=f<.5f?-(f-.25f)*comprimento*lado:0;
                apoio.z=f<.5f?(f-.25f)*comprimento*frente:0;
            }
            else contatos[i].atualizar(q.apoios[i],x,z,ang,px,f,avanco>original?1:0,frente,lado,comprimento);
        }
    }

    private float ciclo() {
        float corre=Math.clamp((velocidade-2.55f)/2.6f,0,1);
        return Math.max(comprimento*(1+.26f*corre),Math.min(24,velocidade*4.6f*corre));
    }
}
