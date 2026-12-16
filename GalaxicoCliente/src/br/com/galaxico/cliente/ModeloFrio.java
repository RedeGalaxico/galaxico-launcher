package br.com.galaxico.cliente;

import java.nio.ByteBuffer;
import java.util.*;
import java.util.zip.DataFormatException;
import net.minecraft.client.resources.model.geometry.*;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Coordenadas, UV e ordem exatas. Os materiais pertencem sempre à carga atual. */
public final class ModeloFrio {
    private static final int PASSO=84;
    private static final Direction[] DIRECOES=Direction.values();
    private byte[] dados;
    private BakedQuad.MaterialInfo[] materiais;
    private final int n;
    private volatile ItemQuads quente;
    private ModeloFrio(int n,byte[] dados,BakedQuad.MaterialInfo[] materiais){
        this.n=n;
        this.dados=dados;
        this.materiais=materiais;
    }
    public static ModeloFrio preparar(List<BakedQuad> faces){
        var cache=CacheGeometria.atual();
        int n=faces.size();
        if(cache==null || n<512 || n>200000) return null;
        var ids=new IdentityHashMap<BakedQuad.MaterialInfo,Integer>();
        var tabela=new ArrayList<BakedQuad.MaterialInfo>();
        var b=ByteBuffer.allocate(n*PASSO);
        for(var q:faces){
            var mat=q.materialInfo();
            Integer id=ids.get(mat);
            if(id==null){
                id=tabela.size();
                tabela.add(mat);
                ids.put(mat,id);
            }
            for(int i=0;i<4;i++){
                var v=q.position(i);
                b.putFloat(v.x()).putFloat(v.y()).putFloat(v.z()).putLong(q.packedUV(i));
            }
            b.putInt(id*8+q.direction().ordinal());
        }
        byte[] dados=cache.guardar(b.array());
        return dados==null?null:new ModeloFrio(n,dados,tabela.toArray(BakedQuad.MaterialInfo[]::new));
    }
    public ItemQuads obter(){
        var q=quente;
        return q==null?abrir():q;
    }
    private static Vector3f ponto(ByteBuffer b){return new Vector3f(b.getFloat(),b.getFloat(),b.getFloat());}
    private synchronized ItemQuads abrir(){
        if(quente!=null)return quente;
        try{
            var b=ByteBuffer.wrap(CacheGeometria.abrir(dados,n*PASSO));
            var faces=new ArrayList<BakedQuad>(n);
            for(int i=0;i<n;i++){
                var p0=ponto(b);long u0=b.getLong();
                var p1=ponto(b);long u1=b.getLong();
                var p2=ponto(b);long u2=b.getLong();
                var p3=ponto(b);long u3=b.getLong();
                int m=b.getInt();
                faces.add(new BakedQuad(p0,p1,p2,p3,u0,u1,u2,u3,DIRECOES[m&7],materiais[m>>>3]));
            }
            quente=ItemQuads.split(faces);
            dados=null;
            materiais=null;
            return quente;
        }catch(DataFormatException e){throw new IllegalStateException("Geometria inválida",e);}
    }
}
