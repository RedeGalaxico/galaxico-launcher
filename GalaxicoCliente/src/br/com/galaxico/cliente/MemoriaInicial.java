package br.com.galaxico.cliente;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** Também vale para perfis que recebem apenas o limite de heap do manifesto. */
public final class MemoriaInicial implements PreLaunchEntrypoint {
    @Override public void onPreLaunch(){
        CompatibilidadeGrafica.iniciar();
        if(System.getProperty("os.name","").startsWith("Windows")
           && System.getProperty("org.lwjgl.system.allocator")==null){
            System.setProperty("org.lwjgl.system.allocator","system");
            System.out.println("[GX_RAM] Alocador nativo do Windows selecionado antes da carga");
        }
    }
}
