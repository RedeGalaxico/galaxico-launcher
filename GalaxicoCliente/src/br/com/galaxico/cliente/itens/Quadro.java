package br.com.galaxico.cliente.itens;

import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.joml.Matrix4f;

/** Argumento do desenho de um item .gxi: pose pronta dos ossos e o que o desenhista precisa saber do contexto. */
public final class Quadro {
    ArcoVisual arcoMob;
    boolean usarArcoMob;
    Gxi g;
    net.minecraft.client.renderer.item.ItemStackRenderState modeloIon;
    CorteIon.Rastro rastro;
    net.minecraft.client.renderer.state.MapRenderState mapa;
    boolean cartografia;
    Instancia inst;
    Matrix4f[] ossos;
    float[] brilho;
    int[] brilhoCor;
    /** Primeira pessoa: a transformação do display é aplicada à mão, para encaixar os ajustes de `arms.first`. */
    ItemTransform manual;
    boolean canhoto, primeira, terceira, registrar, maoDireita, maoPrincipal;
    /** Peça vestida: matriz final de cada osso já no espaço do boneco. */
    Matrix4f[] vestidos = new Matrix4f[0];
}
