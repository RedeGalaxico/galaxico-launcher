package br.com.galaxico.cliente;

import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;
import java.util.zip.*;
import net.fabricmc.loader.api.FabricLoader;

/** Um arquivo por posição, no máximo 512 x 256 KiB. O disco é sempre opcional. */
public final class CacheGeometria {
    private record Chave(List<net.minecraft.client.resources.model.geometry.BakedQuad> faces){
        @Override public int hashCode(){return System.identityHashCode(faces);}
        @Override public boolean equals(Object o){return o instanceof Chave k && k.faces==faces;}
    }
    private final Map<Chave,GrupoFaces> grupos=new ConcurrentHashMap<>();
    public GrupoFaces grupo(List<net.minecraft.client.resources.model.geometry.BakedQuad> faces){
        return grupos.computeIfAbsent(new Chave(faces),k->new GrupoFaces(k.faces));
    }
    private final Map<String,byte[]> modelos=new ConcurrentHashMap<>();
    private final Set<Integer> usados=ConcurrentHashMap.newKeySet();
    private final LongAdder lidos=new LongAdder(), total=new LongAdder(), bytes=new LongAdder();
    private final Path pasta;
    private static volatile CacheGeometria atual;
    public static void iniciar(){atual=new CacheGeometria();}
    public static CacheGeometria atual(){return atual;}
    public static void concluir(){
        var c=atual;
        atual=null;
        if(c!=null) System.out.println("[GX_RAM] grupos="+c.grupos.size()+" modelos="+c.total+" unicos="+c.modelos.size()+
            " fontes="+FontePng.total()+" disco="+c.lidos+" bytesCompactos="+c.bytes);
    }
    private CacheGeometria(){
        Path p=FabricLoader.getInstance().getGameDir().resolve("galaxico-cache").resolve("faces-v1").toAbsolutePath().normalize();
        try{
            if(!Files.createDirectories(p).toRealPath().equals(p)) p=null;
        }catch(Exception e){p=null;}
        pasta=p;
    }
    public byte[] guardar(byte[] raw){
        total.increment();
        byte[] hash;
        try{hash=MessageDigest.getInstance("SHA-256").digest(raw);}
        catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
        return modelos.computeIfAbsent(HexFormat.of().formatHex(hash),k->compactar(raw,hash));
    }
    private byte[] compactar(byte[] raw,byte[] hash){
        int slot=(hash[0]&255)*2+(hash[1]&1);
        Path file=pasta!=null && raw.length>=256*1024 && usados.add(slot)?pasta.resolve(slot+".bin"):null;
        if(file!=null) try{
            if(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS) && Files.size(file)<=262144){
                byte[] dados=Files.readAllBytes(file);
                if(Arrays.equals(raw,abrir(dados,raw.length))){
                    lidos.increment();
                    bytes.add(dados.length);
                    return dados;
                }
            }
        }catch(Exception ignorada){}
        byte[] out=new byte[raw.length+raw.length/32+128];
        Deflater z=new Deflater(1);
        int n;
        try{
            z.setInput(raw);
            z.finish();
            n=z.deflate(out);
            if(!z.finished()) return null;
        }finally{z.end();}
        byte[] dados=Arrays.copyOf(out,n);
        bytes.add(n);
        if(file!=null && n<=262144) try{
            var tmp=Files.createTempFile(pasta,"faces-",".tmp");
            try{
                Files.write(tmp,dados);
                Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            }finally{Files.deleteIfExists(tmp);}
        }catch(Exception ignorada){}
        return dados;
    }
    static byte[] abrir(byte[] dados,int n)throws DataFormatException{
        Inflater z=new Inflater();
        try{
            z.setInput(dados);
            byte[] raw=new byte[n];
            if(z.inflate(raw)!=n || !z.finished())throw new DataFormatException();
            return raw;
        }finally{z.end();}
    }
}
