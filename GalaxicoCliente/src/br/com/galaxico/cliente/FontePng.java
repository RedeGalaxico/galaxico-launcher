package br.com.galaxico.cliente;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.util.concurrent.atomic.LongAdder;

/** Liga a leitura do PNG ao provedor criado na mesma tarefa. */
public final class FontePng {
    private static final ThreadLocal<FontePng> tarefa=new ThreadLocal<>();
    private static final LongAdder bytes=new LongAdder();
    private final NativeImage original;
    private final byte[] png;
    private boolean capturado;
    private FontePng(NativeImage img,byte[] dados){original=img;png=dados;}
    public static NativeImage ler(InputStream fluxo)throws IOException{
        tarefa.remove();
        byte[] png=HudQualidade.selecionar(fluxo.readAllBytes());
        var img=NativeImage.read(png);
        if(4L*img.getWidth()*img.getHeight()>png.length+16384L)tarefa.set(new FontePng(img,png));
        return img;
    }
    public static byte[] capturar(NativeImage img){
        var f=tarefa.get();
        if(f==null||img!=f.original)return null;
        f.capturado=true;
        return f.png;
    }
    public static void concluir(){
        var f=tarefa.get();
        tarefa.remove();
        if(f!=null&&f.capturado){
            bytes.add(4L*f.original.getWidth()*f.original.getHeight()-f.png.length);
            f.original.close();
        }
    }
    public static long total(){return bytes.sumThenReset();}
}
