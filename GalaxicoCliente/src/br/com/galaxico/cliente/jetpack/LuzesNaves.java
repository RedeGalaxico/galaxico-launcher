package br.com.galaxico.cliente.jetpack;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.*;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Iluminação das malhas e das superfícies próximas. Não coloca blocos nem altera o servidor. */
public final class LuzesNaves {
    private static final int ALCANCE=48, MAX_NAVES=4;
    private record Fonte(int osso,int encaixe,Vector3f centro,int nivel,boolean pintavel) {}
    private record Celulas(short[] face,Vector3f[] pontos) {}
    static final class Malha {
        private final Celulas[][] grupos;
        private final int[] slot;
        private final int id;
        private final List<Fonte> fontes=new ArrayList<>();

        Malha(int id,float[][][] skin,IntUnaryOperator encaixe,boolean vaga){
            this.id=id;
            int n=skin[0].length;
            grupos=new Celulas[3][n];
            slot=new int[n];
            for(int b=0;b<n;b++){
                slot[b]=encaixe.applyAsInt(b);
                for(int lado=0;lado<=2;lado+=2){
                    float[] d=skin[lado][b];
                    if(d.length==0)continue;
                    // Uma consulta de luz por região de ~1 bloco, compartilhada pelas faces do osso.
                    Map<Long,Short> indices=new HashMap<>();
                    var pontos=new ArrayList<Vector3f>();
                    var faces=new short[d.length/24];
                    float passo=vaga?6:8;
                    for(int j=0;j<d.length;j+=24){
                        var p=centro(d,j);
                        long k=BlockPos.asLong(Math.round(p.x/passo),Math.round(p.y/passo),Math.round(p.z/passo));
                        Short index=indices.get(k);
                        if(index==null){
                            index=(short)pontos.size();
                            pontos.add(p);
                            indices.put(k,index);
                        }
                        faces[j/24]=index;
                    }
                    grupos[lado][b]=new Celulas(faces,pontos.toArray(Vector3f[]::new));
                }
            }
            // Fontes extraídas da passagem emissiva do próprio módulo. Separar boca e escape.
            if(vaga){
                fonte(skin,2,-100,-27,10); fonte(skin,1,8,100,9); fonte(skin,13,-100,100,6);
                fonte(skin,9,-100,100,7); fonte(skin,16,-100,100,6);
                for(int b=50;b<=59;b+=3)fonte(skin,b,-100,100,7);
                for(int b:new int[]{27,42}){
                    fonte(skin,b,-100,10,9); fonte(skin,b,10,100,12);
                }
            }else{
                fonte(skin,1,-120,-32,9); fonte(skin,2,-100,100,6); fonte(skin,4,-100,100,8);
                fonte(skin,8,-100,100,6); fonte(skin,12,-100,100,6);
                for(int b:new int[]{5,9}){
                    fonte(skin,b,-100,9,9); fonte(skin,b,9,100,11);
                }
            }
        }

        private static Vector3f centro(float[] d,int j){
            return new Vector3f((d[j+4]+d[j+9]+d[j+14]+d[j+19])*.25f,
                                (d[j+5]+d[j+10]+d[j+15]+d[j+20])*.25f,
                                (d[j+6]+d[j+11]+d[j+16]+d[j+21])*.25f);
        }
        private void fonte(float[][][] skin,int b,float inicio,float fim,int nivel){
            var d=skin[1][b];
            var soma=new Vector3f();
            float peso=0,pintado=0;
            for(int j=0;j<d.length;j+=24){
                var p=centro(d,j);
                if(p.z<inicio||p.z>=fim)continue;
                var u=new Vector3f(d[j+9]-d[j+4],d[j+10]-d[j+5],d[j+11]-d[j+6]);
                float area=u.cross(d[j+19]-d[j+4],d[j+20]-d[j+5],d[j+21]-d[j+6]).length();
                soma.fma(area,p);
                peso+=area;
                if(d[j+3]==2)pintado+=area;
            }
            if(peso>.25f)fontes.add(new Fonte(b,slot[b],soma.div(peso),nivel,pintado>peso*.5f));
        }
        // Amostras de uma única extração. Nunca conservar luz entre quadros ou mundos.
        private static final Long2IntOpenHashMap amostras=new Long2IntOpenHashMap();
        static void novoQuadro(){amostras.clear();}
        Quadro amostrar(Matrix4f[] ossos,Vec3 camera,int[] pecas,boolean longe){
            var luz=new int[3][][];
            luz[0]=new int[ossos.length][];
            luz[2]=new int[ossos.length][];
            var local=new BlockPos.MutableBlockPos();
            var p=new Vector3f();
            var mundo=Minecraft.getInstance().level;
            for(int b=0;b<ossos.length;b++)if(pecas[slot[b]]==id){
                for(int lado=0;lado<=2;lado+=2){
                    var g=grupos[lado][b];
                    if(g==null)continue;
                    int[] valores=luz[lado][b]=new int[longe?1:g.pontos.length];
                    for(int i=0;i<valores.length;i++){
                        ossos[b].transformPosition(g.pontos[i],p);
                        local.set(camera.x+p.x,camera.y+p.y,camera.z+p.z);
                        long pos=local.asLong();
                        int valor=amostras.getOrDefault(pos,-1);
                        if(valor==-1){valor=ambiente(mundo,local);amostras.put(pos,valor);}
                        valores[i]=valor;
                    }
                }
            }
            return new Quadro(grupos,luz);
        }
    }

    record Quadro(Celulas[][] grupos,int[][][] luz){
        int amostras(int osso){return grupos[0][osso].pontos.length;}
        int celula(int osso,int f){return grupos[0][osso].face[f];}
        int face(int lado,int osso,int indice){
            if(lado==1)return LightCoordsUtil.FULL_BRIGHT;
            int[] valores=luz[lado][osso];
            return valores[valores.length==1?0:grupos[lado][osso].face[indice]];
        }
    }

    static int ambiente(ClientLevel mundo,BlockPos p){
        // O mapa de luz do Minecraft aplica a hora, o clima e a dimensão a esses dois canais.
        int bloco=mundo.getBrightness(LightLayer.BLOCK,p);
        // O metal protege o lado oposto da luminária. Atenuar apenas a parcela da luz que
        // coincide com a queda de intensidade de uma fonte móvel, preservando fontes mais fortes.
        var atual=campo;
        if(atual!=null&&bloco>3&&bloco<=12){
            for(var ponto:atual.pontos){
                if(ponto.nivel>=bloco&&ponto.nivel-ponto.pos.distManhattan(p)==bloco){
                    bloco-=Math.min(3,bloco-3);
                    break;
                }
            }
        }
        return LightCoordsUtil.pack(bloco,mundo.getBrightness(LightLayer.SKY,p));
    }
    static int ocupante(Matrix4f raiz,Vec3 cam,Vector3f corpo){
        var p=raiz.transformPosition(corpo);
        return ambiente(Minecraft.getInstance().level,BlockPos.containing(cam.x+p.x,cam.y+p.y,cam.z+p.z));
    }

    // A última pose desenhada já contém escala, correção da cabine e inclinação dos motores.
    private Matrix4f[] ossos;
    private Vec3 camera;
    private float distancia;
    private long instante;
    private final ArrayList<Fonte> fontes=new ArrayList<>(13);
    private int[][] pintura;
    void iniciar(Matrix4f[] ossos,Vec3 camera,int[][] pintura,float distancia,long agora){
        this.ossos=ossos;
        this.camera=camera;
        this.pintura=pintura;
        this.distancia=distancia;
        instante=agora;
        fontes.clear();
    }
    void incluir(Malha malha,int[] pecas){
        if(distancia>ALCANCE*ALCANCE)return;
        for(var fonte:malha.fontes)if(pecas[fonte.encaixe]==malha.id)fontes.add(fonte);
    }
    private void projetar(ClientLevel mundo,Long2IntOpenHashMap mapa){
        var p=new Vector3f();
        for(var f:fontes){
            int nivel=f.nivel;
            int cor=pintura[f.encaixe][2];
            if(f.pintavel&&cor!=-1){
                int valor=Math.max((cor>>>16)&255,Math.max((cor>>>8)&255,cor&255));
                nivel=Math.round(nivel*valor/255f);
            }
            if(nivel<2)continue;
            ossos[f.osso].transformPosition(f.centro,p);
            var bloco=BlockPos.containing(camera.x+p.x,camera.y+p.y,camera.z+p.z);
            if(!mundo.hasChunkAt(bloco)||mundo.isOutsideBuildHeight(bloco)||mundo.getBlockState(bloco).isSolidRender())continue;
            long k=bloco.asLong();
            if(nivel>mapa.get(k))mapa.put(k,nivel);
        }
    }

    private record Ponto(BlockPos pos,int nivel){}
    private record Campo(LayerLightEventListener motor,Long2IntOpenHashMap fontes,Ponto[] pontos){}
    private static volatile Campo campo;
    private static int ciclo;
    public static int emissao(Object motor,long local,int original){
        var atual=campo;
        if(atual==null||atual.motor!=motor)return original;
        return Math.max(original,atual.fontes.get(local));
    }
    static void tick(Minecraft mc){
        var mundo=mc.level;
        if(mundo==null){campo=null;return;}
        if(campo==null&&!AgulhaCliente.live()&&!VagaLumeCliente.live())return;
        var motor=mundo.getChunkSource().getLightEngine().getLayerListener(LightLayer.BLOCK);
        if(campo!=null&&campo.motor!=motor)campo=null;
        if((++ciclo&1)!=0)return;
        var candidatas=new ArrayList<LuzesNaves>();
        if(AgulhaCliente.live())for(var nave:AgulhaCliente.fleet.values())candidatas.add(nave.luzes);
        if(VagaLumeCliente.live())for(var nave:VagaLumeCliente.fleet.values())candidatas.add(nave.luzes);
        long agora=System.nanoTime();
        candidatas.removeIf(n->n.fontes.isEmpty()||agora-n.instante>600_000_000L);
        candidatas.sort(Comparator.comparingDouble(n->n.distancia));
        var novas=new Long2IntOpenHashMap(56);
        for(int i=0;i<Math.min(MAX_NAVES,candidatas.size());i++)candidatas.get(i).projetar(mundo,novas);
        var antes=campo;
        // Publicar primeiro. Ao remover/atenuar, a propagação precisa enxergar as fontes restantes.
        if(novas.isEmpty())campo=null;
        else if(antes==null||!antes.fontes.equals(novas)){
            var pontos=new Ponto[novas.size()];
            int i=0;
            for(long k:novas.keySet())pontos[i++]=new Ponto(BlockPos.of(k),novas.get(k));
            campo=new Campo(motor,novas,pontos);
        }
        if(antes!=null)for(long k:antes.fontes.keySet())if(!novas.containsKey(k))motor.checkBlock(BlockPos.of(k));
        for(long k:novas.keySet()){
            var p=BlockPos.of(k);
            if(antes==null||antes.fontes.get(k)!=novas.get(k)||
                    (ciclo%10==0&&motor.getLightValue(p)<novas.get(k)))motor.checkBlock(p);
        }
    }
}
