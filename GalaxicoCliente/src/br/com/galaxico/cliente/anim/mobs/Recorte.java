package br.com.galaxico.cliente.anim.mobs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart.*;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import java.util.EnumSet;

/** Recorta os quadriláteros já mapeados pelo jogo. Funciona também em planos
 * de espessura zero, em faces espelhadas e nas sobreposições com folga. */
final class Recorte {
    private Recorte() {}

    // Sodium guarda as UV do construtor. As faces recortadas só ficam prontas
    // depois dele. Ler os polígonos finais apenas nestas peças, preservando
    // o caminho otimizado dos cubos originais e dos outros modelos.
    private static final class Segmento extends Cube {
        Segmento(float[] a,float[] b,float[] p,EnumSet<Direction> faces) {
            super(0,0,a[0]-p[0],a[1]-p[1],a[2]-p[2],b[0]-a[0],b[1]-a[1],b[2]-a[2],
                    0,0,0,false,64,64,faces);
        }

        @Override
        public void compile(PoseStack.Pose pose,VertexConsumer destino,int luz,int camada,int cor) {
            var matriz=pose.pose();
            var ponto=new Vector3f();
            for (var face:polygons) {
                pose.transformNormal(face.normal(),ponto);
                float nx=ponto.x,ny=ponto.y,nz=ponto.z;
                for (var v:face.vertices()) {
                    matriz.transformPosition(v.worldX(),v.worldY(),v.worldZ(),ponto);
                    destino.addVertex(ponto.x,ponto.y,ponto.z,cor,v.u(),v.v(),camada,luz,nx,ny,nz);
                }
            }
        }
    }
    static float min(Cube c,int eixo) { return eixo==0?c.minX:eixo==1?c.minY:c.minZ; }
    static float max(Cube c,int eixo) { return eixo==0?c.maxX:eixo==1?c.maxY:c.maxZ; }
    static float centro(Cube c,int eixo) { return (min(c,eixo)+max(c,eixo))*.5f; }
    private static float coord(Vertex v,int eixo) { return eixo==0?v.x():eixo==1?v.y():v.z(); }
    private static float limitar(float a,float plano,boolean maior) {
        return maior?Math.max(a,plano):Math.min(a,plano);
    }

    static Cube parte(Cube c,int eixo,float plano,boolean maior,float[] p) {
        return recortar(c,eixo,plano,maior,p,false);
    }

    static Cube gel(Cube c,boolean inferior) {
        return recortar(c,1,0,inferior,new float[3],true);
    }

    private static Cube recortar(Cube c,int eixo,float plano,boolean maior,float[] p,boolean gel) {
        float[] a={c.minX,c.minY,c.minZ}, b={c.maxX,c.maxY,c.maxZ};
        a[eixo]=limitar(a[eixo],plano,maior);
        b[eixo]=limitar(b[eixo],plano,maior);
        var faces=EnumSet.noneOf(Direction.class);
        int quantidade=c.polygons.length;
        if (gel) for (Polygon face:c.polygons)
            if (maior?face.normal().y()<0:face.normal().y()>0) quantidade--;
        for (Direction dir:Direction.values()) if (faces.size()<quantidade) faces.add(dir);
        Cube nova=new Segmento(a,b,p,faces);
        int i=0;
        for (Polygon face:c.polygons) {
            if (gel && (maior?face.normal().y()<0:face.normal().y()>0)) continue;
            Vertex[] vs=face.vertices(), saida=new Vertex[vs.length];
            for (int k=0;k<vs.length;k++) {
                Vertex v=vs[k];
                float q=coord(v,eixo), r=limitar(q,plano,maior);
                float u=v.u(), w=v.v();
                if (q!=r) {
                    // Interpola ao longo da aresta. A tampa mantém a UV original.
                    Vertex outro=vs[(k+1)%vs.length];
                    if (coord(outro,eixo)==q) outro=vs[(k+vs.length-1)%vs.length];
                    if (coord(outro,eixo)!=q) {
                        float t=Math.clamp((r-q)/(coord(outro,eixo)-q),0,1);
                        u+=t*(outro.u()-u);
                        w+=t*(outro.v()-w);
                    }
                }
                saida[k]=new Vertex((eixo==0?r:v.x())-p[0],(eixo==1?r:v.y())-p[1],
                        (eixo==2?r:v.z())-p[2],u,w);
            }
            nova.polygons[i++]=new Polygon(saida,face.normal());
        }
        return nova;
    }
}
