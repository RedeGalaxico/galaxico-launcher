package br.com.galaxico.atmosferas;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

final class Navegacao {
    private static KeyMapping rotas;
    private static boolean mantida;

    static void iniciar(){
        var categoria=KeyMapping.Category.register(Identifier.fromNamespaceAndPath("galaxico","naves"));
        rotas=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.galaxico.rotas",
            InputConstants.Type.KEYBOARD,InputConstants.KEY_M,categoria));
        ClientTickEvents.END_CLIENT_TICK.register(Navegacao::tick);
    }
    static boolean abrir(boolean clique,boolean segurando,boolean espaco,boolean livre){
        return clique&&!segurando&&espaco&&livre;
    }
    private static void tick(Minecraft mc){
        boolean clique=false;
        while(rotas.consumeClick())clique=true;
        boolean anterior=mantida;
        mantida=rotas.isDown();
        if(!clique||mc.player==null||mc.level==null||mc.getConnection()==null)return;
        if(abrir(clique,anterior,Orbita.espaco(mc.level.dimension().identifier()),
                 mc.gui.screen()==null&&mc.gui.overlay()==null)){
            mc.player.connection.sendCommand("naves rotas");
        }
    }
}
