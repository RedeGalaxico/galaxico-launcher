package br.com.galaxico.cliente;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.Pattern;

/** Máscaras 16x16 nas coordenadas da face. O Iris recebe só texto em memória. */
public final class BrilhoMineral {
    private BrilhoMineral(){}
    /** O alfa intermediário nos contornos desvia o veio para o passe de água do Iris. */
    public static com.mojang.blaze3d.platform.NativeImage recortar(String path,com.mojang.blaze3d.platform.NativeImage png){
        if(png.getWidth()!=16||png.getHeight()!=16||!path.matches("block/veio_de_(bauxita|cassiterita|cobaltita|espodumenio|fluorita|grafita|rubi|rutilo|safira|wolframita)"))return png;
        int count=0;
        for(int y=0;y<16;y++)for(int x=0;x<16;x++){
            int alpha=png.getPixel(x,y)>>>24;
            if(alpha==138)count++;
            else if(alpha!=0 && alpha!=255)return png;
        }
        if(count==0)return png;
        for(int y=0;y<16;y++)for(int x=0;x<16;x++)
            if((png.getPixel(x,y)>>>24)==138)png.setPixel(x,y,0);
        System.out.println("[GX_MINERAIS] recorte "+path);
        return png;
    }
    private static final String MATERIAL="lib/materials/materialHandling/terrainMaterials.glsl";
    private static final String NOTE="block.10524=noteblock note_block jukebox";
    private static final Pattern UNBOUND=Pattern.compile("(?m)^\\s*#define\\s+SHADER_STYLE\\s+4\\b");
    private static final int FIRST=12000, COUNT=28;
    private record Patch(String properties,String shader){}
    private static final Patch PATCH=load();

    private static Patch load(){
        try(var in=BrilhoMineral.class.getResourceAsStream("/assets/galaxico/minerios-iris.bin")){
            if(in==null)return null;
            var data=ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            String[] instruments="basedrum snare hat bass flute bell guitar chime".split(" ");
            var groups=new StringBuilder[COUNT];
            for(int k=0;k<COUNT;k++)groups[k]=new StringBuilder("block."+(FIRST+k)+"=");
            for(int i=1;i<=183;i++){
                groups[data.get()&255].append(" note_block:instrument=").append(instruments[i/25])
                    .append(":note=").append(i%25).append(":powered=false");
            }
            var props=new StringBuilder("block.10524=jukebox note_block:powered=true");
            for(String name:"harp xylophone iron_xylophone cow_bell didgeridoo bit banjo pling zombie skeleton creeper dragon wither_skeleton piglin custom_head".split(" "))
                props.append(" note_block:instrument=").append(name).append(":powered=false");
            props.append(" note_block:instrument=basedrum:note=0:powered=false");
            for(int i=9;i<25;i++)props.append(" note_block:instrument=chime:note=").append(i).append(":powered=false");

            var fx=new StringBuilder("""
                #if defined GBUFFERS_TERRAIN && !defined VOXY_PATCH
                if (mat >= 12000 && mat < 12028) {
                    ivec2 gxPixel = ivec2(clamp(floor((signMidCoordPos + 1.0) * 8.0), 0.0, 15.0));
                    int gxBit = gxPixel.y * 16 + gxPixel.x;
                    uvec4 gxWords = uvec4(0u);
                    emission = 0.0;
                """);
            for(int k=0;k<COUNT;k++){
                props.append('\n').append(groups[k]);
                var bytes=new byte[32];
                data.get(bytes);
                String option=new String(bytes,StandardCharsets.US_ASCII).trim();
                if(!option.matches("[A-Z]+"))return null;
                // O carvão segue o Unbound, que não lhe atribui emissão.
                if(option.equals("COAL")){data.position(data.position()+32);continue;}
                fx.append("#ifdef GLOWING_ORE_").append(option).append("\nif (mat == ").append(FIRST+k)
                  .append(") gxWords = gxBit < 128 ? ");
                for(int half=0;half<2;half++){
                    fx.append("uvec4(");
                    for(int j=0;j<4;j++){
                        if(j>0)fx.append(',');
                        fx.append(Integer.toUnsignedString(data.getInt())).append('u');
                    }
                    fx.append(half==0?") : ":");\n#endif\n");
                }
            }
            fx.append("""
                    if ((gxWords[(gxBit >> 5) & 3] & (1u << uint(gxBit & 31))) != 0u) {
                        emission = (1.5 + max(color.r, max(color.g, color.b))) * GLOWING_ORE_MULT;
                        color.rgb *= pow(color.rgb, vec3(min1(GLOWING_ORE_MULT)));
                    }
                }
                #endif
                """);
            return data.hasRemaining()?null:new Patch(props.toString(),fx.toString());
        }catch(IOException|RuntimeException ex){return null;}
    }
    private static String read(Path path)throws IOException{
        if(Files.size(path)>2_000_000)throw new IOException("shader");
        return Files.readString(path,StandardCharsets.ISO_8859_1);
    }
    private static boolean supported(Path dir,String props,String source)throws IOException{
        if(PATCH==null||!props.contains("Complementary block library")||!props.contains(NOTE)
                ||props.contains("note_block:instrument=")||props.contains("block.120")
                ||!source.contains("terrainIPBR.glsl")||source.contains("gxWords"))return false;
        String program=read(dir.resolve("program/gbuffers_terrain.glsl"));
        return program.contains("in vec2 signMidCoordPos;")&&program.contains("signMidCoordPos = sign(texMinMidCoord)")
                &&UNBOUND.matcher(read(dir.resolve("lib/common.glsl"))).find();
    }
    public static String properties(Path dir,String text){
        if(text==null||!text.contains(NOTE))return text;
        try{
            if(!supported(dir,text,read(dir.resolve(MATERIAL))))return text;
            System.out.println("[GX_MINERAIS] Complementary Unbound: 183 estados");
            return text.replace(NOTE,PATCH.properties());
        }catch(IOException|RuntimeException ex){return text;}
    }
    public static String shader(Path path,String text){
        if(text==null||!path.endsWith(MATERIAL))return text;
        try{
            Path root=path.getParent().getParent().getParent().getParent();
            if(!supported(root,read(root.resolve("block.properties")),text))return text;
            System.out.println("[GX_MINERAIS] Complementary Unbound: 28 mascaras");
            return text+"\n"+PATCH.shader();
        }catch(IOException|RuntimeException ex){return text;}
    }
}
