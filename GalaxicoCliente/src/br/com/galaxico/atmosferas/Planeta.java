package br.com.galaxico.atmosferas;

import net.minecraft.resources.Identifier;

public enum Planeta {
    NARIS("naris",0x396db7,29,25),
    VIRIDIA("viridia",0x158585,32,26),
    FERRUM("ferrum",0x584452,36,27),
    PELAGIA("pelagia",0x175eab,31,31),
    IGNEA("ignea",0x451d25,0,0),
    AUREA("aurea",0x936050,38,24),
    UMBRA("umbra",0x0c0924,0,38),
    ASTER("aster",0x101733,26,0);

    public final String nome;
    public final int cor, sol, lua;
    Planeta(String nome,int cor,int sol,int lua){
        this.nome=nome; this.cor=cor; this.sol=sol; this.lua=lua;
    }
    public static Planeta resolver(Identifier id){
        if(!id.getNamespace().equals("minecraft"))return null;
        return switch(id.getPath()){
            case "galaxico_naris" -> NARIS;
            case "galaxico_viridia" -> VIRIDIA;
            case "galaxico_ferrum" -> FERRUM;
            case "galaxico_pelagia" -> PELAGIA;
            case "galaxico_ignea" -> IGNEA;
            case "galaxico_aurea" -> AUREA;
            case "galaxico_umbra" -> UMBRA;
            case "galaxico_aster" -> ASTER;
            default -> null;
        };
    }
}
