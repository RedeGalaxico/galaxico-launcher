package br.com.galaxico.cliente;

import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;

public final class Pilha {
    private static final String PREFIXO="galaxico_oficial_";
    private static final List<String> HASH=List.of(
        "1236de2570a93a5d35f07ac2815b23abb15499ab",
        "fef9bcc89302aab594f303b485315a21d678ff92",
        "de222be2c4f894c68619391f2ebf11259fc8567c",
        "cabecf15b04baf70e17c88b222db8e2ea61655a5",
        "893ec7e969c4a34c3a951ece256802fc2675a286",
        "07255d0f3ed389361e55fedc615c9c2abba6a7f9",
        "0998d854f5f6ddae585374322495ea0df1999d10",
        "b0f161f4aa1fb265847b4c3ccf110742afc51f77"
    );
    static final byte[] assinatura=HexFormat.of().parseHex(String.join("",HASH));
    private static String nome(int i){return PREFIXO+"0"+(HASH.size()-1-i)+"_"+HASH.get(i);}

    public static void adicionar(Consumer<Pack> destino){
        var bases=new LinkedHashSet<Path>();
        bases.add(FabricLoader.getInstance().getGameDir());
        var app=System.getenv("APPDATA");
        if(app!=null)bases.add(Path.of(app,".galaxico"));
        for(var base:bases){
            try{
                var dir=base.resolve("launcher/packs");
                var pilha=new ArrayList<Pack>();
                var digest=MessageDigest.getInstance("SHA-1");
                byte[] buf=new byte[131072];
                for(int i=0;i<HASH.size();i++){
                    var file=dir.resolve(HASH.get(i)+".zip");
                    if(!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))break;
                    try(var in=Files.newInputStream(file)){
                        for(int n;(n=in.read(buf))!=-1;)digest.update(buf,0,n);
                    }
                    if(!HexFormat.of().formatHex(digest.digest()).equals(HASH.get(i)))break;
                    var info=new PackLocationInfo(nome(i),Component.literal("Galáxico "+(i+1)),PackSource.BUILT_IN,Optional.empty());
                    var pack=Pack.readMetaAndCreate(info,new FilePackResources.FileResourcesSupplier(file),
                        PackType.CLIENT_RESOURCES,new PackSelectionConfig(true,Pack.Position.TOP,true));
                    if(pack==null)break;
                    pilha.add(pack);
                }
                if(pilha.size()==HASH.size()){
                    // Os pacotes obrigatórios no topo entram em ordem inversa no Minecraft 26.3.
                    pilha.reversed().forEach(destino);
                    System.out.println("[GX_CACHE] Pilha local conferida "+pilha.size());
                    return;
                }
            }catch(Exception e){System.err.println("[GX_CACHE] Cache ignorado "+e);}
        }
    }
    static boolean ativa(Minecraft mc){
        var ids=mc.getResourceManager().listPacks().map(PackResources::packId).filter(id->id.startsWith(PREFIXO)).toList();
        if(ids.size()!=HASH.size())return false;
        for(int i=0;i<ids.size();i++)if(!nome(i).equals(ids.get(i)))return false;
        return true;
    }
}
