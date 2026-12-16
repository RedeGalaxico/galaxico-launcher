package br.com.galaxico.cliente.itens;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

final class CacheGxi {
    private static final int LIMITE=16*1024*1024;
    static int acertos;
    private static byte[] hash(byte[] dados){
        try{return MessageDigest.getInstance("SHA-256").digest(dados);}
        catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    static Path chave(byte[] fonte){
        return FabricLoader.getInstance().getGameDir().resolve("galaxico-cache/gxi-v1")
            .resolve(HexFormat.of().formatHex(hash(fonte))+".bin");
    }
    static boolean ler(Path p,float[] min,float[] max,float[][]... grupos){
        if(p==null)return false;
        try{
            if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)>LIMITE)return false;
            byte[] dados=Files.readAllBytes(p);
            int fim=dados.length-32;
            if(fim<24||!MessageDigest.isEqual(hash(Arrays.copyOf(dados,fim)),Arrays.copyOfRange(dados,fim,dados.length)))return false;
            var b=ByteBuffer.wrap(dados,0,fim);
            var limites=new float[6];
            b.asFloatBuffer().get(limites);b.position(24);
            for(var grupo:grupos)for(int i=0;i<grupo.length;i++){
                int n=b.getInt();
                if(n<0||n%Gxi.QUAD!=0||n>b.remaining()/4)return false;
                b.asFloatBuffer().get(grupo[i]=new float[n]);b.position(b.position()+4*n);
            }
            if(b.hasRemaining())return false;
            System.arraycopy(limites,0,min,0,3);System.arraycopy(limites,3,max,0,3);
            acertos++;
            return true;
        }catch(IOException|RuntimeException e){return false;}
    }
    static void gravar(Path p,float[] min,float[] max,float[][]... grupos){
        if(p==null)return;
        try{
            long tamanho=24;
            for(var grupo:grupos)for(var a:grupo)tamanho+=4L+4L*a.length;
            if(tamanho+32>LIMITE)return;
            var b=ByteBuffer.allocate((int)tamanho);
            b.asFloatBuffer().put(min).put(max);b.position(24);
            for(var grupo:grupos)for(var a:grupo){
                b.putInt(a.length);b.asFloatBuffer().put(a);b.position(b.position()+4*a.length);
            }
            Files.createDirectories(p.getParent());
            var tmp=Files.createTempFile(p.getParent(),"gxi",".tmp");
            try{
                try(var out=Files.newOutputStream(tmp)){out.write(b.array());out.write(hash(b.array()));}
                Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            }finally{Files.deleteIfExists(tmp);}
        }catch(IOException|RuntimeException e){/* Cache opcional. */}
    }
}
