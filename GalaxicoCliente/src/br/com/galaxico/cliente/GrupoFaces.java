package br.com.galaxico.cliente;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.geometry.*;
import org.joml.Vector3fc;

/** Uma divisão por lista de faces, mesmo quando milhares de variantes mudam a pintura. */
public final class GrupoFaces implements Supplier<Vector3fc[]> {
    private final ModeloFrio modelo;
    private final ItemQuads pronto;
    private volatile Vector3fc[] limites;
    public GrupoFaces(List<BakedQuad> faces){
        modelo=ModeloFrio.preparar(faces);
        pronto=modelo==null?ItemQuads.split(faces):ItemQuads.EMPTY;
    }
    public ItemQuads pronto(){return pronto;}
    public ItemQuads obter(){return modelo==null?pronto:modelo.obter();}
    @Override public Vector3fc[] get(){
        if(limites==null) synchronized(this){
            if(limites==null)limites=CuboidItemModelWrapper.computeExtents(obter().all());
        }
        return limites;
    }
}
