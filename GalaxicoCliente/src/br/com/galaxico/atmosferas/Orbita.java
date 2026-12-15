package br.com.galaxico.atmosferas;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class Orbita implements ClientModInitializer {
    private static final Identifier ESPACO=Identifier.fromNamespaceAndPath("minecraft","galaxico_espaco");
    static final int ALCANCE=2000;
    private static volatile Corpo atual;
    private static boolean inscrito;
    record Corpo(Planeta mundo,int x,int y,int z,int raio,long recebido){}
    public record Vista(Planeta mundo,float x,float y,float z,float raio,float distancia,float profundidade){}
    public static boolean espaco(Identifier id){return ESPACO.equals(id);}
    public static Vista extrair(Identifier id,Vec3 pos){
        if(!ESPACO.equals(id))return null;
        Corpo c=atual;
        if(c!=null&&System.nanoTime()-c.recebido<=3_000_000_000L){
            double x=c.x+.5-pos.x,y=c.y+.5-pos.y,z=c.z+.5-pos.z;
            double d=Math.sqrt(x*x+y*y+z*z),dist=d-c.raio;
            if(dist<=ALCANCE&&d>.001){
                // Ângulo aparente da esfera de navegação, inclusive nos dois polos.
                double raioVisual=90*c.raio/d;
                float escala=(float)(90/d);
                int alcance=net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance();
                float profundidade=(float)(Math.min(d,Math.max(90,alcance*38))/90);
                return new Vista(c.mundo,(float)x*escala,(float)y*escala,(float)z*escala,
                    (float)Math.min(89.7,raioVisual),(float)dist,profundidade);
            }
        }
        return new Vista(null,0,0,0,0,ALCANCE,1);
    }
    public static void receber(byte[] msg){
        atual=null;
        if(msg.length<18||msg.length>32)return;
        var b=ByteBuffer.wrap(msg);
        int n=b.get()&255;
        if(n+16!=b.remaining())return;
        String nome=new String(msg,1,n,StandardCharsets.US_ASCII);
        b.position(1+n);
        int x=b.getInt(),y=b.getInt(),z=b.getInt(),raio=b.getInt();
        if(raio<16||raio>500)return;
        for(Planeta p:Planeta.values())if(p.nome.equals(nome)){
            atual=new Corpo(p,x,y,z,raio,System.nanoTime());
            break;
        }
    }
    record Ola() implements CustomPacketPayload {
        static final Type<Ola> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxico","orbita_ola1"));
        static final StreamCodec<FriendlyByteBuf,Ola> CODEC=new StreamCodec<>(){
            public Ola decode(FriendlyByteBuf b){b.readByte();return new Ola();}
            public void encode(FriendlyByteBuf b,Ola p){b.writeByte(1);}
        };
        public Type<Ola> type(){return TYPE;}
    }
    record Pacote(byte[] bytes) implements CustomPacketPayload {
        static final Type<Pacote> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxico","orbita_v1"));
        static final StreamCodec<FriendlyByteBuf,Pacote> CODEC=new StreamCodec<>(){
            public Pacote decode(FriendlyByteBuf b){
                int n=b.readableBytes();
                if(n>32){b.skipBytes(n);return new Pacote(new byte[0]);}
                byte[] v=new byte[n];b.readBytes(v);return new Pacote(v);
            }
            public void encode(FriendlyByteBuf b,Pacote p){b.writeBytes(p.bytes);}
        };
        public Type<Pacote> type(){return TYPE;}
    }
    @Override public void onInitializeClient(){
        Globo.inicializar();
        PayloadTypeRegistry.serverboundPlay().register(Ola.TYPE,Ola.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Pacote.TYPE,Pacote.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Pacote.TYPE,(p,ctx)->receber(p.bytes));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{atual=null;inscrito=false;});
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(!inscrito&&mc.player!=null&&ClientPlayNetworking.canSend(Ola.TYPE)){
                ClientPlayNetworking.send(new Ola());inscrito=true;
            }
        });
    }
}
