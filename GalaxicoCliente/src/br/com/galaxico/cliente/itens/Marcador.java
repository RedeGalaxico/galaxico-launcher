package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.Opcoes;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/** O GalaxicoEquipamentos já envia um símbolo individual. A HUD usa o mesmo
 * ponto e a mesma classificação de alvo, sem duplicar o símbolo no mundo. */
public final class Marcador {
    private Marcador(){}
    public interface Texto { Component galaxico$texto(); }
    private static int identificador;
    private static long visto;
    static boolean vivo;
    public static boolean receber(Entity entidade){
        if(!Opcoes.itens3d || !Itens3D.efeitosLigados() || !(entidade instanceof Display.TextDisplay))return false;
        var texto=((Texto)entidade).galaxico$texto();
        String s=texto.getString();
        if(!s.equals("\uead3") && !s.equals("\uead4"))return false;
        if(!texto.toString().contains("galaxico_interface:mira_paralaxe"))return false;
        identificador=entidade.getId();
        visto=System.nanoTime();
        vivo=s.equals("\uead4");
        return true;
    }
    /** Pontos do caminho do diário. Pilotando, os mesmos pontos são a rota da nave e continuam visíveis. */
    public static boolean caminhoOculto(Entity e){
        if(br.com.galaxico.cliente.Huds.caminho || !(e instanceof Display.TextDisplay))return false;
        var eu=Minecraft.getInstance().player;
        if(eu==null||eu.isPassenger())return false;
        var texto=((Texto)e).galaxico$texto();
        String s=texto.getString();
        return s.equals("●") || s.startsWith("\ue000") && texto.toString().contains("galaxico_rotas:trilha");
    }
    static Display.TextDisplay atual(Minecraft mc){
        if(mc.level==null||System.nanoTime()-visto>150_000_000L)return null;
        var e=mc.level.getEntity(identificador);
        return e instanceof Display.TextDisplay d && !d.isRemoved()?d:null;
    }
}
