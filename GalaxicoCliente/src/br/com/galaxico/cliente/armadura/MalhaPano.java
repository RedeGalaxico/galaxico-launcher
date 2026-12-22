package br.com.galaxico.cliente.armadura;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A costura segue a peça equipada. A barra responde à mola do tecido. */
final class MalhaPano {
    static final String PREFIXO = "tecidoFlex:";
    private final float[] pesos, pontas;

    MalhaPano(Modelo.Osso osso, float[] faces) {
        float comprimento = Float.parseFloat(osso.nome().split(":", 3)[1]);
        if (!(comprimento > 0) || !Float.isFinite(comprimento) || osso.pai() < 0)
            throw new IllegalArgumentException(osso.nome());
        pesos = new float[faces.length / 23 * 4];
        pontas = new float[pesos.length];
        for (int f=0, i=0; f<faces.length; f+=23) {
            for (int v=f+3; v<f+23; v+=5) {
                float t = Math.clamp((faces[v+1]-osso.y())/comprimento,0f,1f);
                pesos[i] = t*t*(3-2*t);
                float u=Math.clamp((t-.54f)/.46f,0f,1f);
                pontas[i++] = u*u*(3-2*u);
            }
        }
    }

    void emitir(PoseStack.Pose pose, VertexConsumer saida, Matrix4f raiz, Matrix4f barra, Matrix4f ponta,
                float[] dados, int claridade, int camada) {
        Matrix4f a = pose.pose().mul(raiz, new Matrix4f());
        Matrix4f b = pose.pose().mul(barra, new Matrix4f());
        Matrix4f c = pose.pose().mul(ponta, new Matrix4f());
        Vector3f[] canto = {new Vector3f(),new Vector3f(),new Vector3f(),new Vector3f()};
        Vector3f destino = new Vector3f(), normal = new Vector3f(), diagonal = new Vector3f();
        for (int f=0,i=0; f<dados.length; f+=23) {
            for (int k=0;k<4;k++) {
                int j=f+3+5*k;
                a.transformPosition(dados[j], dados[j+1], dados[j+2], canto[k]);
                b.transformPosition(dados[j], dados[j+1], dados[j+2], destino);
                canto[k].lerp(destino,pesos[i]);
                if(pontas[i]>0){
                    c.transformPosition(dados[j],dados[j+1],dados[j+2],destino);
                    canto[k].lerp(destino,pontas[i]);
                }
                i++;
            }
            canto[2].sub(canto[0],normal);
            canto[3].sub(canto[1],diagonal);
            normal.cross(diagonal);
            if(normal.lengthSquared()<1e-18f) {
                a.transformDirection(dados[f],dados[f+1],dados[f+2],normal);
            }
            normal.normalize();
            for(int k=0;k<4;k++){
                int j=f+3+5*k;
                Vector3f p=canto[k];
                saida.addVertex(p.x,p.y,p.z,-1,dados[j+3],dados[j+4],camada,claridade,normal.x,normal.y,normal.z);
            }
        }
    }
}
