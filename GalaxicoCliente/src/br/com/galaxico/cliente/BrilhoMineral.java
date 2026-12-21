package br.com.galaxico.cliente;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Transforma apenas as fontes em memória lidas pelo Iris. Não grava no shaderpack. */
public final class BrilhoMineral {
    private BrilhoMineral(){}
    private static final String IPBR="lib/materials/materialHandling/terrainIPBR.glsl";
    private static final String OPEN="#if defined GLOWING_ORE_MODDED && !defined VOXY_PATCH";
    private static final String END="else /*if (mat < 10032)*/";
    private static final String NOTE="block.10524=noteblock note_block jukebox";
    private static final String FX="""
        #if defined GLOWING_ORE_MODDED && !defined VOXY_PATCH
        vec2 gxCorner = midCoord - absMidCoordPos * 0.9375;
        if (texture2DLod(tex, gxCorner, 0.0).a < 0.5) {
            emission = (1.5 + max(color.r, max(color.g, color.b))) * GLOWING_ORE_MULT;
            color.rgb *= pow(color.rgb, vec3(min1(GLOWING_ORE_MULT)));
        }
        #endif
        }
        """;

    private static final Pattern UNBOUND=Pattern.compile("(?m)^\\s*#define\\s+SHADER_STYLE\\s+4\\b");
    private static final Pattern EMPTY=Pattern.compile("(?m)^block\\.10024=[ \\t]*$");
    private static final Map<Integer,String> STATES=states();
    private static Map<Integer,String> states(){
        var map=new LinkedHashMap<Integer,String>();
        try(var in=BrilhoMineral.class.getResourceAsStream("/assets/galaxico/minerios-iris.bin")){
            if(in==null)return Map.of();
            try(var data=new DataInputStream(in)){
                String[] names="basedrum snare hat bass flute bell guitar chime".split(" ");
                for(int i=1;i<=183;i++){
                    int id=data.readUnsignedShort();
                    if(id<10000||id>10999)return Map.of();
                    map.merge(id," note_block:instrument="+names[i/25]+":note="+(i%25)+":powered=false",String::concat);
                }
                if(data.read()!=-1)return Map.of();
            }
            StringBuilder plain=new StringBuilder("block.10524=jukebox note_block:powered=true");
            for(String name:"harp xylophone iron_xylophone cow_bell didgeridoo bit banjo pling zombie skeleton creeper dragon wither_skeleton piglin custom_head".split(" "))
                plain.append(" note_block:instrument=").append(name).append(":powered=false");
            plain.append(" note_block:instrument=basedrum:note=0:powered=false");
            for(int i=9;i<25;i++)plain.append(" note_block:instrument=chime:note=").append(i).append(":powered=false");
            map.put(10524,plain.toString());
            return Map.copyOf(map);
        }catch(IOException ex){return Map.of();}
    }
    private static String read(Path path)throws IOException{
        if(Files.size(path)>2_000_000)throw new IOException("shader");
        return Files.readString(path,StandardCharsets.ISO_8859_1);
    }
    private static boolean supported(Path shaders,String props,String source)throws IOException{
        if(STATES.isEmpty()||!props.contains("Complementary block library")||!props.contains(NOTE)
                ||!EMPTY.matcher(props).find()||props.contains("note_block:instrument=")
                ||!source.contains(OPEN)||source.contains("gxCorner"))return false;
        int i=source.indexOf(OPEN),j=source.indexOf(END,i);
        if(j<=i||j-i>6500||!source.substring(i,j).contains("avgBorderColor"))return false;
        for(int id:STATES.keySet())if(!props.contains("block."+id+"="))return false;
        return UNBOUND.matcher(read(shaders.resolve("lib/common.glsl"))).find();
    }
    public static String properties(Path dir,String text){
        if(text==null||!text.contains(NOTE))return text;
        try{
            if(!supported(dir,text,read(dir.resolve(IPBR))))return text;
            var lines=text.replace("\r","").split("\n",-1);
            for(int i=0;i<lines.length;i++){
                String l=lines[i];
                if(l.equals(NOTE)){lines[i]=STATES.get(10524);continue;}
                if(!l.startsWith("block.")||l.length()<12||l.charAt(11)!='=')continue;
                String key=l.substring(6,11);
                if(!key.chars().allMatch(Character::isDigit))continue;
                int id=Integer.parseInt(key);
                if(id!=10524&&STATES.containsKey(id))lines[i]=l.stripTrailing()+STATES.get(id);
            }
            System.out.println("[GX_MINERAIS] Complementary Unbound: 183 estados");
            return String.join("\n",lines);
        }catch(IOException|RuntimeException ex){return text;}
    }
    public static String shader(Path path,String text){
        if(text==null||!text.contains(OPEN)||!path.endsWith(IPBR))return text;
        try{
            Path root=path.getParent().getParent().getParent().getParent();
            if(!supported(root,read(root.resolve("block.properties")),text))return text;
            int i=text.indexOf(OPEN),j=text.indexOf(END,i);
            System.out.println("[GX_MINERAIS] Complementary Unbound: camada mineral");
            return text.substring(0,i)+FX+text.substring(j);
        }catch(IOException|RuntimeException ex){return text;}
    }
}
