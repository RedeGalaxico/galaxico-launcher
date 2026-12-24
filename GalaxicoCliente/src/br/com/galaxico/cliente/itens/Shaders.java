package br.com.galaxico.cliente.itens;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Iris opcional: diz se o quadro atual é a passada de sombra, sem depender do Iris para compilar ou rodar. */
final class Shaders {
    private static final MethodHandle SOMBRA, LIGADO;

    static {
        MethodHandle h = null, l = null;
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var instancia = api.getMethod("getInstance").invoke(null);
            h = MethodHandles.publicLookup().findVirtual(api, "isRenderingShadowPass", MethodType.methodType(boolean.class)).bindTo(instancia);
            l = MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instancia);
        } catch (Throwable ignorado) {
            // sem Iris: nunca há passada de sombra
        }
        SOMBRA = h;
        LIGADO = l;
    }

    private Shaders() {}

    static boolean sombra() {
        if (SOMBRA == null) return false;
        try {
            return (boolean) SOMBRA.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }

    /** Há um pacote de shaders ligado agora. */
    static boolean ligado() {
        if (LIGADO == null) return false;
        try {
            return (boolean) LIGADO.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }
}
