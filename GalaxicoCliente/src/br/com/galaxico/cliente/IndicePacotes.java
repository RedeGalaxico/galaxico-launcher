package br.com.galaxico.cliente;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.zip.*;

/** Filtro da enumeração antes da validação de caminhos feita pelo Minecraft. */
public final class IndicePacotes {
    private static volatile IndicePacotes carga;
    private final Map<ZipFile,Map<String,List<ZipEntry>>> pacotes=new ConcurrentHashMap<>();
    private final LongAdder consultas=new LongAdder();
    public static void iniciar(){
        carga=Boolean.getBoolean("galaxico.otimizacao.semIndice")?null:new IndicePacotes();
    }
    public static void concluir(){
        var anterior=carga;carga=null;
        if(anterior!=null)System.out.println("[GX_RAM] indices="+anterior.pacotes.size()+" consultas="+anterior.consultas);
    }
    private static Map<String,List<ZipEntry>> indexar(ZipFile zip){
        Map<String,List<ZipEntry>> mapa=new HashMap<>();
        var it=zip.entries();
        while(it.hasMoreElements()){
            var e=it.nextElement();var nome=e.getName();
            if(e.isDirectory()||!nome.startsWith("assets/"))continue;
            int fim=nome.indexOf('/',7);
            if(fim<0)continue;
            mapa.computeIfAbsent(nome.substring(7,fim),k->new ArrayList<>()).add(e);
        }
        return mapa;
    }
    public static Enumeration<? extends ZipEntry> listar(ZipFile zip,String ns){
        var c=carga;
        if(c==null||ns.indexOf('/')>=0)return zip.entries();
        c.consultas.increment();
        var mapa=c.pacotes.computeIfAbsent(zip,IndicePacotes::indexar);
        return Collections.enumeration(mapa.getOrDefault(ns,List.of()));
    }
}
