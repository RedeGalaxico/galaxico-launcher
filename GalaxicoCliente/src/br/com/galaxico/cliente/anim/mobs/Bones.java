package br.com.galaxico.cliente.anim.mobs;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.anim.Esqueleto;
import br.com.galaxico.cliente.anim.PassosMobs;
import br.com.galaxico.cliente.mixin.MalhaAccessor;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import java.util.*;
import static br.com.galaxico.cliente.anim.mobs.Recorte.*;
import static br.com.galaxico.cliente.anim.PassosMobs.seno;

/** Uma árvore por camada, montada durante o bake. Nada é compartilhado entre
 * entidades além da geometria e dos coeficientes imutáveis da espécie. */
public final class Bones {
    public interface Dados {
        Bones galaxico$ossos();
        void galaxico$ossos(Bones rig);
    }

    private enum Tipo { JOELHO, COTOVELO, CINTURA, MANDIBULA, CAUDA, ASA, REMO, ANTENA,
        TENTACULO, HASTE, GUELRA, BOCA, COLUNA, GEL, ANEL, TAMPA, CASCO, ESPINHO, LOMBO }
    private record Junta(Tipo tipo,ModelPart osso,ModelPart ponta,int lado,int ordem,boolean frente,int eixo) {}
    private final List<Junta> juntas=new ArrayList<>();
    private record Articulacao(ModelPart distal,ModelPart miolo) {}
    private final List<Articulacao> articulacoes=new ArrayList<>();
    private final Map<String,ModelPart> partes=new HashMap<>();
    private final Perfil base;
    private final String camada;
    private Bones(Perfil p,String camada) { this.base=p; this.camada=camada; }
    private static final int X=0,Y=1,Z=2;
    private static final float[] ZERO={0,0,0};

    public static ModelPart preparar(ModelLayerLocation id, ModelPart original) {
        if (!id.model().getNamespace().equals("minecraft")) return original;
        String nome=id.model().getPath();
        String especie=switch (nome) {
            case "cold_pig","warm_pig" -> "pig";
            case "cold_chicken","warm_chicken" -> "chicken";
            case "cold_cow","warm_cow" -> "cow";
            case "salmon_small","salmon_large" -> "salmon";
            case "pufferfish_small","pufferfish_medium","pufferfish_big" -> "pufferfish";
            case "tropical_fish_small","tropical_fish_large" -> "tropical_fish";
            case "zombie_nautilus_coral" -> "zombie_nautilus";
            case "sulfur_cube_small" -> "sulfur_cube";
            case "villager_no_hat" -> "villager";
            case "wolf_armor" -> "wolf";
            case "horse_armor" -> "horse";
            case "nautilus_armor" -> "nautilus";
            default -> nome;
        };
        Perfil p=Perfil.de(especie);
        if (p==null) return original;
        var rig=new Bones(p,id.layer());
        ModelPart raiz=rig.montar("",original);
        if (rig.juntas.isEmpty()) return original;
        ((Dados)(Object)raiz).galaxico$ossos(rig);
        // Alguns construtores, como FrogModel e AllayModel, descartam a raiz
        // externa do bake e passam o grupo único diretamente a EntityModel.
        var filhos=((MalhaAccessor)(Object)raiz).galaxico$filhos();
        if (filhos.size()==1)
            ((Dados)(Object)filhos.values().iterator().next()).galaxico$ossos(rig);
        return raiz;
    }

    static ModelPart osso(ModelPart raiz,String nome) {
        if (!raiz.hasChild(nome)) return null;
        ModelPart pai=raiz.getChild(nome);
        String id=switch (nome) {
            case "body" -> "gx_cintura";
            case "head" -> "gx_mandibula";
            case "right_arm","left_arm" -> "gx_cotovelo";
            default -> "gx_joelho";
        };
        return pai.hasChild(id)?pai.getChild(id):null;
    }

    private Tipo tipo(String n) {
        String id=base.especie();
        if (n.endsWith("_leg") || n.endsWith("_pants")) {
            if (camada.equals("wool")) return null;
            return id.equals("turtle")?Tipo.REMO:Tipo.JOELHO;
        }
        if (n.endsWith("_arm") || n.endsWith("_sleeve")) return Tipo.COTOVELO;
        if (n.startsWith("tentacle")) return Tipo.TENTACULO;
        if (n.startsWith("part") && id.equals("blaze")) return Tipo.HASTE;
        if (n.startsWith("spike")) return Tipo.ESPINHO;
        if (n.startsWith("segment")) return Tipo.ANEL;
        if (n.startsWith("cube") && id.equals("magma_cube")) return Tipo.ANEL;
        if (n.equals("cube") && (id.equals("slime") || id.equals("sulfur_cube"))) return Tipo.GEL;
        if (n.endsWith("_wing") || n.endsWith("_wing_tip")) return Tipo.ASA;
        if (n.endsWith("_tendril") || n.endsWith("_antenna") || n.endsWith("_ear")
                || n.endsWith("_ear_cube") || n.endsWith("_bristle") || n.equals("feather")) return Tipo.ANTENA;
        if (n.endsWith("_gills")) return Tipo.GUELRA;
        if (n.startsWith("tail") || n.equals("real_tail") || n.equals("back_fin")) return Tipo.CAUDA;
        if (n.endsWith("_fin") || n.endsWith("_haunch") || n.endsWith("_foot") || n.endsWith("_hand")) return Tipo.REMO;
        if (n.equals("lid")) return Tipo.TAMPA;
        if (n.equals("base") && id.equals("shulker")) return Tipo.CASCO;
        if (n.endsWith("_mouth") || n.equals("beak") || n.equals("red_thing")) return Tipo.BOCA;
        if (n.equals("nose") && (id.equals("witch") || id.equals("villager"))) return Tipo.BOCA;
        // Focinhos salientes, olhos, chapéus e orelhas não podem ser cortados com a face.
        if (n.equals("head") || n.equals("hat")) return switch (id) {
            case "skeleton","stray","wither_skeleton","parched","zombie","husk","drowned","warden" -> Tipo.MANDIBULA;
            default -> null;
        };
        if (n.equals("body") || n.equals("jacket") || n.equals("body1") || n.equals("body_back")) return switch (id) {
            case "cod","salmon","dolphin","tropical_fish","axolotl","phantom","bee","nautilus","zombie_nautilus" -> Tipo.COLUNA;
            case "turtle","pufferfish","strider","ghast","squid","glow_squid","warden" -> null;
            case "creeper","skeleton","stray","parched","wither_skeleton","zombie","drowned",
                 "husk","piglin","piglin_brute","zombified_piglin","enderman","villager","witch","pillager","vindicator" -> Tipo.CINTURA;
            default -> Tipo.LOMBO;
        };
        return null;
    }

    private static ModelPart construir(List<Cube> cubos,Map<String,ModelPart> filhos,PartPose pose) {
        ModelPart m=new ModelPart(cubos,filhos);
        m.setInitialPose(pose);
        m.loadPose(pose);
        return m;
    }

    private ModelPart montar(String n,ModelPart original) {
        if (n.startsWith("galaxico_") || n.startsWith("gx_")) return original;
        MalhaAccessor dados=(MalhaAccessor)(Object)original;
        var filhos=new LinkedHashMap<String,ModelPart>();
        dados.galaxico$filhos().forEach((k,v)->filhos.put(k,montar(k,v)));
        List<Cube> cubos=dados.galaxico$cubos();
        Tipo t=tipo(n);
        if (t!=null && !cubos.isEmpty() && !original.hasChild(Esqueleto.DOBRA)) {
            cubos=separar(n,t,cubos,filhos);
        }
        var m=construir(cubos,filhos,original.getInitialPose());
        m.visible=original.visible;
        m.skipDraw=original.skipDraw;
        partes.put(n,m);
        return m;
    }

    static void terreno(ModelPart raiz,Passada trilha,net.minecraft.world.entity.LivingEntity e,
                        LivingEntityRenderState s,Passada.Quadro q,float px) {
        var rig=((Dados)(Object)raiz).galaxico$ossos();
        if (rig!=null) Marcha.terreno(rig.partes,rig.base,trilha,e,s,q,px);
    }

    public static void finalizar(ModelPart raiz,LivingEntityRenderState s) {
        var rig=((Dados)(Object)raiz).galaxico$ossos();
        if (rig==null) return;
        if (Passada.de(s).ativa && PassosMobs.ativo(s))
            Marcha.aplicar(rig.partes,rig.base,s,Passada.de(s));
        // Como no jogador, o miolo acompanha metade da rotação entre segmentos.
        for (int i=0;i<rig.articulacoes.size();i++) {
            var a=rig.articulacoes.get(i);
            a.miolo.xRot=-.5f*a.distal.xRot;
            a.miolo.yRot=-.5f*a.distal.yRot;
            a.miolo.zRot=-.5f*a.distal.zRot;
            a.miolo.visible=Math.abs(a.distal.xRot)+Math.abs(a.distal.yRot)+Math.abs(a.distal.zRot)>.001f;
        }
    }

    private ModelPart articular(List<Cube> cubos,Map<String,ModelPart> filhos,float[] p,
                               List<Cube> originais,boolean juntar) {
        ModelPart miolo=null;
        if (juntar) {
            var fatias=new ArrayList<Cube>();
            for (Cube c:originais) {
                float altura=Math.min((c.maxZ-c.minZ)*.43f,Math.min(p[Y]-c.minY,c.maxY-p[Y])*.92f);
                if (altura<.12f || c.maxX-c.minX<.1f) continue;
                Cube faixa=parte(c,Y,p[Y]-altura,true,p);
                fatias.add(parte(faixa,Y,altura,false,ZERO));
            }
            if (!fatias.isEmpty()) {
                miolo=construir(fatias,Map.of(),new PartPose(0,0,0,0,0,0,.995f,.99f,.985f));
                filhos.put("gx_junta",miolo);
            }
        }
        var m=construir(cubos,filhos,PartPose.offset(p[X],p[Y],p[Z]));
        if (miolo!=null) articulacoes.add(new Articulacao(m,miolo));
        return m;
    }

    private List<Cube> separar(String n,Tipo t,List<Cube> cubos,Map<String,ModelPart> filhos) {
        String id=base.especie();
        Cube c=cubos.getFirst();
        int eixo=switch (t) {
            case JOELHO -> id.endsWith("spider")?X:Y;
            case CAUDA -> switch (id) {
                case "wolf","horse","donkey","mule","fox","ocelot","camel","camel_husk","armadillo","parrot" -> Y;
                default -> Z;
            };
            case ASA -> switch (id) { case "bee","phantom" -> X; case "allay","chicken" -> Z; default -> Y; };
            case COLUNA -> Z;
            case LOMBO -> c.maxZ-c.minZ>c.maxY-c.minY?Z:Y;
            case REMO -> c.maxX-c.minX>c.maxZ-c.minZ?X:Z;
            case ANTENA -> n.endsWith("_bristle")?X:(c.maxZ-c.minZ>c.maxY-c.minY?Z:Y);
            case GUELRA -> n.startsWith("top")?Y:X;
            default -> Y;
        };
        float a=min(c,eixo),b=max(c,eixo);
        boolean inteiro=t==Tipo.GEL || t==Tipo.ANEL || t==Tipo.TAMPA || t==Tipo.CASCO || t==Tipo.BOCA || t==Tipo.ESPINHO;
        if (!inteiro && b-a<1.5f) return cubos;
        int lado=n.startsWith("right")?-1:1;
        boolean frente=n.contains("front");
        int ordem=0;
        for (char ch:n.toCharArray()) if (ch>='0' && ch<='9') ordem=ordem*10+ch-'0';
        if (n.startsWith("lower") || n.equals("red_thing")) lado=-1;
        boolean positivo=eixo==X?lado>0:t==Tipo.ANTENA||t==Tipo.GUELRA?Math.abs(b)>=Math.abs(a):true;
        float f=switch (t) {
            case MANDIBULA -> .75f;
            case TENTACULO -> .36f;
            case CAUDA -> .48f;
            case JOELHO -> id.endsWith("spider")?.54f:.5f;
            default -> .5f;
        };
        float[] p={centro(c,X),centro(c,Y),centro(c,Z)};
        if (!inteiro) p[eixo]=a+(b-a)*(positivo?f:1-f);
        var resto=new ArrayList<Cube>();
        var parte=new ArrayList<Cube>();
        if (inteiro) {
            for (Cube q:cubos) parte.add(parte(q,eixo,min(q,eixo)-8,true,p));
        } else cortar(cubos,resto,parte,eixo,positivo,p);
        var sub=new LinkedHashMap<String,ModelPart>();
        ModelPart ponta=null;
        if (t==Tipo.GEL) {
            // O plano de encontro permanece fixo. Sem tampas internas visíveis
            // através da superfície translúcida do slime.
            var superior=new ArrayList<Cube>();
            var inferior=new ArrayList<Cube>();
            for (Cube q:parte) {
                superior.add(Recorte.gel(q,false));
                inferior.add(Recorte.gel(q,true));
            }
            ponta=construir(superior,Map.of(),PartPose.ZERO);
            sub.put("gx_coroa",ponta);
            parte=inferior;
        }
        if (b-a>=6 && (t==Tipo.TENTACULO || t==Tipo.CAUDA || t==Tipo.ASA)
                || t==Tipo.JOELHO && b-a>=2 && !id.equals("frog") && !id.equals("axolotl")) {
            float[] q={0,0,0};
            q[eixo]=(positivo?b-p[eixo]:a-p[eixo])*(t==Tipo.TENTACULO?.51f:.64f);
            var meio=new ArrayList<Cube>();
            var fim=new ArrayList<Cube>();
            cortar(parte,meio,fim,eixo,positivo,q);
            ponta=articular(fim,new LinkedHashMap<>(),q,parte,t==Tipo.JOELHO && eixo==Y);
            sub.put("gx_ponta",ponta);
            parte=meio;
        }
        ModelPart osso=articular(parte,sub,p,cubos,(t==Tipo.JOELHO || t==Tipo.COTOVELO
                || t==Tipo.LOMBO && switch (id) {
                    case "cow","sheep","pig","goat","hoglin","horse","donkey","mule","llama",
                         "wolf","panda","polar_bear","fox","ocelot","armadillo","camel","camel_husk" -> true;
                    default -> false;
                }) && eixo==Y);
        filhos.put("gx_"+t.name().toLowerCase(Locale.ROOT),osso);
        juntas.add(new Junta(t,osso,ponta,lado,ordem,frente,eixo));
        return resto;
    }

    private static void cortar(List<Cube> cubos,List<Cube> cima,List<Cube> baixo,int eixo,boolean positivo,float[] p) {
        float plano=p[eixo];
        for (Cube q:cubos) {
            float a=min(q,eixo), b=max(q,eixo);
            if (positivo?b<=plano:a>=plano) cima.add(q);
            else {
                if (positivo?a<plano:b>plano) cima.add(parte(q,eixo,plano,!positivo,ZERO));
                baixo.add(parte(q,eixo,plano,positivo,p));
            }
        }
    }

    public void animar(ModelPart raiz,LivingEntityRenderState s) {
        if (!Opcoes.animacoes || s.isBaby || s.isFullyFrozen || s.deathTime>0 || s.pose==Pose.SLEEPING
                || s.isInvisibleToPlayer || s instanceof HumanoidRenderState h && (h.isPassenger || h.isFallFlying
                || h.isVisuallySwimming || h.isAutoSpinAttack || h.isCrouching)
                || s instanceof ArmadilloRenderState a && a.isHidingInShell
                || s instanceof FoxRenderState fox && (fox.isSleeping || fox.isFaceplanted)
                || s instanceof AxolotlRenderState ax && ax.playingDeadFactor>.1f) return;
        Perfil p=s.entityType==EntityTypes.CAMEL_HUSK?Perfil.de("camel_husk"):base;
        String id=p.especie();
        float t=s.ageInTicks*p.ritmo();
        float v=PassosMobs.velocidade(s);
        if (s.pose==Pose.SITTING || s instanceof WolfRenderState w && w.isSitting
                || s instanceof FoxRenderState f && f.isSitting
                || s instanceof PandaRenderState panda && (panda.isSitting || panda.rollAmount>0)) v=0;
        float fase=s.walkAnimationPos*.6662f;
        boolean especial=PassosMobs.ativo(s);
        if (especial) switch (id) {
            case "creeper" -> Creeper.aplicar(raiz,s);
            case "zombie" -> Zombie.aplicar(raiz,s);
            case "spider","cave_spider" -> Spider.aplicar(raiz,s);
        }
        boolean ocupado=s instanceof ArmedEntityRenderState a && (!a.rightHandItemState.isEmpty()
                || !a.leftHandItemState.isEmpty() || !a.rightHandItemStack.isEmpty() || !a.leftHandItemStack.isEmpty());
        boolean osseo=s instanceof SkeletonRenderState;
        float pulso=seno(t), passo=v*seno(fase);
        for (int i=0;i<juntas.size();i++) {
            Junta j=juntas.get(i);
            ModelPart m=j.osso, fim=j.ponta;
            int lado=j.lado;
            float atraso=p.atraso();
            switch (j.tipo) {
                case JOELHO -> {
                    if (j.eixo==X) {
                        if (id.equals("cave_spider")) m.zRot*=1.17f;
                        if (fim!=null) fim.zRot=.43f*m.zRot+lado*p.repouso()*seno(t-j.ordem);
                    } else {
                        if (!osseo && !(especial && (id.equals("zombie") || id.equals("creeper")))) {
                            float sobe=Math.max(0,-lado*(j.frente?-1:1)*seno(fase-(j.frente?atraso:0)));
                            float dobra=v*sobe*sobe;
                            if (s instanceof RabbitRenderState r) dobra=seno(r.jumpCompletion*3.141593f);
                            if (s instanceof FrogRenderState r && r.jumpAnimationState.isStarted()) dobra=.55f;
                            if (s instanceof AxolotlRenderState && s.isInWater) dobra=.32f+.24f*seno(t+lado);
                            m.xRot+=(j.frente?-.75f:1)*Math.min(.94f,p.flexao())*dobra;
                        }
                        if (fim!=null) fim.xRot=-.67f*m.xRot;
                    }
                }
                case COTOVELO -> {
                    if (osseo || especial && id.equals("zombie") || ocupado ||
                            s instanceof EndermanRenderState e && !e.carriedBlock.isEmpty()) break;
                    float golpe=s instanceof ArmedEntityRenderState a?seno(a.swingAnimation*3.141593f):0;
                    m.xRot-=Math.min(.20f,p.flexao()*.38f)+.036f*seno(t-lado*atraso)
                        +.42f*p.flexao()*Math.max(0,lado*v*seno(fase-atraso))+.11f*golpe;
                }
                case CINTURA -> {
                    if (id.equals("skeleton") || especial && (id.equals("zombie") || id.equals("creeper"))) break;
                    if (s instanceof HumanoidRenderState h && (!h.legsEquipment.isEmpty() || !h.chestEquipment.isEmpty())) break;
                    m.yRot-=p.giro()*v*seno(fase+1.57f)+.014f*pulso;
                    m.xRot+=Math.min(p.repouso(),.035f)*seno(t-atraso);
                }
                case MANDIBULA -> {
                    if (id.equals("skeleton") || especial && (id.equals("zombie") || id.equals("creeper"))) break;
                    if (!s.headItem.isEmpty() || s instanceof HumanoidRenderState h && !h.headEquipment.isEmpty()) break;
                    float abre=Math.max(0,seno(t-atraso));
                    if (s instanceof WardenRenderState w && w.roarAnimationState.isStarted()) abre=1.5f;
                    if (s instanceof GhastRenderState g && g.isCharging) abre=1;
                    m.xRot+=Math.min(.075f,p.detalhe())*(.7f*abre*abre+.33f*Math.abs(passo));
                    m.y+=1.8f*m.xRot;
                }
                case LOMBO -> {
                    float ar=Math.min(.035f,p.repouso())*seno(t-atraso)*(1-.55f*v);
                    m.xRot+=ar+.018f*v*seno(fase*2-atraso);
                    if (j.eixo==Z) m.yRot+=.48f*p.giro()*passo;
                    else m.zRot-=.48f*p.giro()*passo;
                }
                case COLUNA -> {
                    float onda=(.05f+.6f*p.repouso())*seno(t-atraso);
                    if (id.equals("dolphin") || id.equals("phantom") || id.equals("bee") || id.endsWith("nautilus")) m.xRot+=onda*.56f;
                    else m.yRot+=onda;
                }
                case CAUDA -> {
                    float amp=Math.min(.23f,p.flexao()*.48f);
                    float onda=t-atraso*(1+j.ordem);
                    if (j.eixo==Y) {
                        m.zRot+=amp*(.65f*seno(onda)+.75f*v*seno(fase-atraso));
                        m.xRot+=.07f*seno(onda*.74f);
                        if (fim!=null) fim.zRot+=amp*seno(onda-.76f);
                    } else if (id.equals("dolphin") || id.equals("phantom")) {
                        m.xRot+=amp*seno(onda);
                        if (fim!=null) fim.xRot+=.8f*amp*seno(onda-atraso);
                    } else {
                        if (id.endsWith("guardian")) amp*=.45f;
                        m.yRot+=amp*seno(onda);
                        if (fim!=null) fim.yRot+=amp*seno(onda-.66f);
                    }
                }
                case ASA -> {
                    float onda=t;
                    if (s instanceof PhantomRenderState ph) onda=ph.flapTime*.13f;
                    if (s instanceof ParrotRenderState pa) onda+=.45f*pa.flapAngle;
                    float amp=s instanceof BeeRenderState ab && ab.isOnGround?.044f:p.flexao()*.62f;
                    if (id.equals("chicken")) amp*=.25f+.75f*v;
                    if (id.equals("allay")) {
                        m.yRot+=lado*amp*seno(onda-atraso);
                        if (fim!=null) fim.yRot+=lado*.65f*amp*seno(onda-atraso-.48f);
                    } else {
                        m.zRot+=lado*amp*seno(onda-atraso);
                        if (fim!=null) fim.zRot+=lado*.7f*amp*seno(onda-atraso-.58f);
                    }
                }
                case ANTENA, GUELRA -> {
                    float escuta=s instanceof WardenRenderState w?w.tendrilAnimation:0;
                    m.zRot+=lado*(.055f+.52f*p.detalhe()+.12f*escuta)*seno(t-lado*atraso);
                    m.xRot+=.09f*v*seno(2*fase-atraso);
                }
                case REMO -> {
                    float onda=t-lado*atraso;
                    if (s instanceof RabbitRenderState r) m.xRot-=.42f*seno(r.jumpCompletion*3.141593f);
                    else if (s instanceof FrogRenderState f) m.xRot+=f.isSwimming?.26f*seno(onda):.19f*passo;
                    else if (j.eixo==X) m.zRot+=lado*Math.min(.3f,p.detalhe()+v*.17f)*seno(onda);
                    else m.xRot+=Math.min(.26f,p.detalhe()+v*.12f)*seno(onda);
                }
                case TENTACULO -> {
                    float onda=t-j.ordem*atraso;
                    float curva=s instanceof SquidRenderState q?q.tentacleAngle*.21f:0;
                    m.xRot+=p.flexao()*seno(onda)-curva;
                    m.zRot+=p.giro()*seno(onda+.9f);
                    if (fim!=null) {
                        fim.xRot+=p.flexao()*seno(onda-.82f)-.66f*curva;
                        fim.zRot+=p.giro()*seno(onda);
                    }
                }
                case HASTE -> {
                    float onda=t-j.ordem*atraso;
                    m.zRot+=p.repouso()*seno(onda);
                    m.xRot+=p.giro()*seno(onda+1.57f);
                }
                case BOCA -> {
                    float mastiga=.5f+.5f*seno(t);
                    m.xRot-=lado*.64f*p.detalhe()*mastiga;
                    if (id.endsWith("nautilus")) m.y-=lado*.52f*mastiga;
                }
                case ESPINHO -> m.xRot+=p.repouso()*seno(t+.52f*j.ordem);
                case ANEL -> {
                    float onda=t-j.ordem*atraso;
                    if (s instanceof SlimeRenderState l) {
                        m.yRot+=(p.giro()+.08f*l.squish)*seno(onda);
                        m.xScale=m.zScale=1+.036f*seno(onda);
                    } else {
                        m.zRot+=p.giro()*seno(onda);
                        m.y+=.21f*seno(onda);
                    }
                }
                case GEL -> {
                    float salto=s instanceof SlimeRenderState l?Math.clamp(l.squish,-1,1):0;
                    float k=p.repouso()*pulso-p.flexao()*salto*.32f;
                    m.xScale=m.zScale=1-.5f*k;
                    m.yScale=1+k;
                    m.y-=k*Math.max(0,24-m.getInitialPose().y());
                    m.yRot+=p.giro()*seno(t-atraso);
                    fim.yScale=(1+p.repouso()*seno(t-atraso)-p.flexao()*salto*.5f)/m.yScale;
                }
                case TAMPA,CASCO -> {
                    float aberto=s instanceof ShulkerRenderState sh?sh.peekAmount:0;
                    if (j.tipo==Tipo.TAMPA) {
                        m.yRot+=p.giro()*(.23f+aberto)*pulso;
                        m.y-=.18f*(1+pulso)*aberto;
                    } else m.yRot-=p.repouso()*pulso;
                }
            }
        }
    }
}
