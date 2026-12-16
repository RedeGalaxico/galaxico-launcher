package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.*;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.geometry.*;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CuboidItemModelWrapper.class)
abstract class ModeloMixin {
    @Shadow @Mutable @Final private Supplier<Vector3fc[]> extents;
    @Shadow @Mutable @Final private Matrix4fc transformation;
    @Shadow @Mutable @Final private ModelRenderProperties properties;
    @Shadow @Mutable @Final private List<?> tints;
    @Shadow @Final private ItemQuads itemQuads;

    @Redirect(method="<init>",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/resources/model/geometry/ItemQuads;split(Ljava/util/List;)Lnet/minecraft/client/resources/model/geometry/ItemQuads;"))
    private ItemQuads gxSeparar(List<BakedQuad> faces){
        var cache=CacheGeometria.atual();
        return cache==null?ItemQuads.split(faces):cache.grupo(faces).pronto();
    }
    @Inject(method="<init>",at=@At("RETURN"))
    private void gxPreparar(List<?> cores,QuadCollection geometria,ModelRenderProperties props,Matrix4fc matriz,CallbackInfo ci){
        var cache=CacheGeometria.atual();
        if(cache==null) return;
        extents=cache.grupo(geometria.getAll());
        transformation=Compartilhamento.matriz(matriz);
        properties=Compartilhamento.propriedades(props);
        tints=Compartilhamento.cores(cores);
    }
    @Redirect(method="update",at=@At(value="FIELD",
        target="Lnet/minecraft/client/renderer/item/CuboidItemModelWrapper;itemQuads:Lnet/minecraft/client/resources/model/geometry/ItemQuads;"))
    private ItemQuads gxExibir(CuboidItemModelWrapper modelo){
        return extents instanceof GrupoFaces grupo?grupo.obter():itemQuads;
    }
}
