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
        "165a6e029fb01e3e08e54611fb26ec4d1cab3094",
        "54db94ef66d79cec3fbeaa28fec7d989e12136aa",
        "de222be2c4f894c68619391f2ebf11259fc8567c",
        "cabecf15b04baf70e17c88b222db8e2ea61655a5",
        "8ee866685c484654aef838d71b19df602aff747c",
        "e2735dcc85ca443d8a08f3285b58491498a4ddfd",
        "b5877ec64fdf58ad2d9a47f65d1049d83b8df8af",
        "392dc04190bba31596259c335610cc0e22748147",
        "3024277945ad6b8506f639e7f64dcf32fe5d2b34",
        "db2fd237fe1472227eac2b6fab50ac5b3c22671a",
        "90bf8310db9b18e9632512c97e40c2b5bfdb9c34",
        "dcb9af7cbeee836c56134bf830d899a91c7806d1",
        "fc4eabb6e1cf7f9d80be4408c0e590af7f273e2b",
        "5ded6184b827c4d8770ba3d64cdb7625f16aa312",
        "9cabfac14f41761973dcefb3029d80b6151baa7b",
        "2fa17a069f880100db6a5701627e5e75b919003d",
        "76cbf2ff2879b42f5ab3a710831818cff7a7fd0e",
        "3d66673a9ab76c90502adc904b747ff711681cb4"
    );
    static final byte[] assinatura=HexFormat.of().parseHex(String.join("",HASH));
    private static String nome(int i){
        int ordem=HASH.size()-1-i;
        return PREFIXO+(ordem<10?"0":"")+ordem+"_"+HASH.get(i);
    }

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
                    TexturasProntas.selecionar(bases).reversed().forEach(destino);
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
