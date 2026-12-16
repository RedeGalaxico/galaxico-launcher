package br.com.galaxico.cliente;

import java.util.List;
import org.joml.Matrix4fc;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.geometry.*;

/** Apenas durante a preparação de modelos. Colisões substituem a entrada, sem misturar valores. */
public final class Compartilhamento {
    private static final class Tabela<T> {
        final AtomicReferenceArray<T> slots;
        final LongAdder acertos=new LongAdder();
        Tabela(int bits){slots=new AtomicReferenceArray<>(1<<bits);}
        T obter(T valor){
            int h=valor.hashCode()*0x9e3779b9;
            int i=(h^(h>>>16))&(slots.length()-1);
            T x=slots.get(i);
            if(valor.equals(x)){
                if(!(valor instanceof BakedQuad a)||a.materialInfo()==((BakedQuad)x).materialInfo()){
                    acertos.increment();
                    return x;
                }
            }
            slots.lazySet(i,valor);
            return valor;
        }
    }
    private static final class Carga {
        final Tabela<Matrix4fc> matrizes=new Tabela<>(16);
        final Tabela<ModelRenderProperties> propriedades=new Tabela<>(16);
        final Tabela<List<?>> cores=new Tabela<>(16);
        final Tabela<CuboidFace> faces=new Tabela<>(18);
        final Tabela<String> nomes=new Tabela<>(13);
        final Tabela<UnbakedGeometry> formas=new Tabela<>(15);
        final Tabela<BakedQuad> quads=new Tabela<>(20);
    }
    private static volatile Carga atual;
    public static void iniciar(){
        atual=Boolean.getBoolean("galaxico.otimizacao.semCompartilhar")?null:new Carga();
    }
    public static CuboidFace face(CuboidFace f){
        var c=atual;if(c==null)return f;
        var nome=c.nomes.obter(f.texture());
        return c.faces.obter(nome==f.texture()?f:
            new CuboidFace(f.cullForDirection(),f.tintIndex(),nome,f.uvs(),f.rotation()));
    }
    public static UnbakedGeometry forma(UnbakedGeometry f){
        var c=atual;return c==null||f==null?f:c.formas.obter(f);
    }
    public static BakedQuad quad(BakedQuad q){
        var c=atual;return c==null?q:c.quads.obter(q);
    }
    public static Matrix4fc matriz(Matrix4fc v){
        var c=atual;return c==null||v==null?v:c.matrizes.obter(v);
    }
    public static ModelRenderProperties propriedades(ModelRenderProperties v){
        var c=atual;return c==null?v:c.propriedades.obter(v);
    }
    public static List<?> cores(List<?> v){
        var c=atual;
        if(c==null||v.isEmpty()||v.size()>8)return v;
        for(var cor:v)if(!(cor instanceof net.minecraft.client.color.item.Constant))return v;
        return c.cores.obter(v);
    }
    public static void concluir(){
        var c=atual;atual=null;
        if(c!=null)System.out.println("[GX_RAM] faces="+c.faces.acertos+" formas="+c.formas.acertos+
            " nomes="+c.nomes.acertos+" quads="+c.quads.acertos+" matrizes="+c.matrizes.acertos+" cores="+c.cores.acertos+" props="+c.propriedades.acertos);
    }
}
