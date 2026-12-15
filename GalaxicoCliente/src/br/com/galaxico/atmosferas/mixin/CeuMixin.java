package br.com.galaxico.atmosferas.mixin;

import br.com.galaxico.atmosferas.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.EnumMap;

@Mixin(SkyRenderer.class)
abstract class CeuMixin {
    @Shadow @Final private TextureAtlas celestialsAtlas;
    @Shadow protected abstract Matrix4f applyCelestialBodyTransform(PoseStack pose,float altura,float escala);
    @Unique private final EnumMap<Planeta,Firmamento> galaxico$malhas=new EnumMap<>(Planeta.class);
    @Unique private Firmamento galaxico$ativo;
    @Unique private float galaxico$luz,galaxico$tempo;
    @Unique private Bruma galaxico$bruma;
    @Unique private Nuvens galaxico$nuvens;
    @Unique private Nuvens.Clima galaxico$clima;
    @Unique private final EnumMap<Planeta,Globo> galaxico$globos=new EnumMap<>(Planeta.class);
    @Unique private Orbita.Vista galaxico$orbita;

    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void galaxico$extrair(ClientLevel level,float t,Camera cam,SkyRenderState s,CallbackInfo ci){
        var id=level.dimension().identifier();
        float tempo=(Math.floorMod(level.getGameTime(),24000)+t)/20f;
        ((Estado)(Object)s).galaxico$tempo(tempo);
        ((Estado)(Object)s).galaxico$orbita(Orbita.extrair(id,cam.position()));
        Planeta p=Planeta.resolver(id);
        ((Estado)(Object)s).galaxico$planeta(p);
        if(p==null)return;
        var pos=cam.position();
        var modo=net.minecraft.client.Minecraft.getInstance().options.getCloudStatus();
        ((Estado)(Object)s).galaxico$clima(new Nuvens.Clima(modo,(float)pos.y,
            (float)Math.IEEEremainder(pos.x*.0023+pos.z*.00124,4*Math.PI),(float)Math.cos(s.sunAngle),level.getRainLevel(t)));
        int rgb=p.cor;
        var cor=new Vector3f((rgb>>16)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f);
        if(p==Planeta.IGNEA){
            // The Nether has no celestial timeline. Supply just the sky backdrop.
            s.skybox=Skybox.OVERWORLD;
            s.skyColor=cor;
            s.sunAngle=s.moonAngle=s.starAngle=s.starBrightness=0;
            s.rainBrightness=1;
            s.sunriseAndSunsetColor=new Vector4f();
            s.moonPhase=MoonPhase.FULL_MOON;
            s.shouldRenderDarkDisc=false;
        }else if(s.skybox==Skybox.OVERWORLD){
            if(p==Planeta.ASTER||p==Planeta.UMBRA){
                // O ciclo de luz é fixo. Apenas os ângulos visuais oscilam no hemisfério visível.
                float ciclo=(float)(tempo*Math.PI/600);
                s.starAngle+=ciclo;
                if(p==Planeta.ASTER)s.sunAngle+=.94f*(float)Math.sin(2*ciclo);
                else s.moonAngle+=1.03f*(float)Math.sin(3*ciclo);
                s.skyColor=cor.lerp(s.skyColor,.14f);
            }
            else {
                float dia=(float)Math.max(0,Math.cos(s.sunAngle));
                cor.mul(.065f+.935f*dia);
                s.skyColor=cor.lerp(s.skyColor,p==Planeta.FERRUM||p==Planeta.AUREA?.23f:.42f);
            }
        }
    }

    @Inject(method="render",at=@At("HEAD"))
    private void galaxico$preparar(GpuBufferSlice fog,SkyRenderState s,CallbackInfo ci){
        galaxico$tempo=((Estado)(Object)s).galaxico$tempo();
        galaxico$clima=((Estado)(Object)s).galaxico$clima();
        galaxico$orbita=((Estado)(Object)s).galaxico$orbita();
        Planeta p=((Estado)(Object)s).galaxico$planeta();
        galaxico$ativo=null;
        Transicao.atualizar(galaxico$orbita,p);
        if(p==null||s.skybox!=Skybox.OVERWORLD)return;
        galaxico$ativo=galaxico$malhas.get(p);
        if(galaxico$ativo==null){
            galaxico$ativo=new Firmamento(p,celestialsAtlas);
            galaxico$malhas.put(p,galaxico$ativo);
        }
        if(!galaxico$ativo.disponivel()){galaxico$ativo=null;return;}
        if(galaxico$nuvens==null)galaxico$nuvens=new Nuvens();
        galaxico$nuvens.preparar(p,galaxico$clima);
        galaxico$luz=(.24f+.76f*s.rainBrightness)*(p==Planeta.IGNEA||p==Planeta.ASTER||p==Planeta.UMBRA?1f:
            .70f+.30f*(float)Math.max(0,Math.cos(s.sunAngle)));
    }
    @Inject(method="renderSkyDisc",at=@At("RETURN"))
    private void galaxico$ceu(RenderPass pass,Vector3fc base,CallbackInfo ci){
        if(galaxico$ativo!=null)galaxico$ativo.ceu(pass,galaxico$luz,galaxico$tempo,base);
    }
    @Inject(method="renderSunMoonAndStars",at=@At("RETURN"))
    private void galaxico$espaco(RenderPass pass,PoseStack pose,float sol,float lua,float estrelas,MoonPhase fase,float chuva,float brilho,CallbackInfo ci){
        if(galaxico$ativo!=null){

            galaxico$nuvens.desenhar(pass,galaxico$ativo.mundo,galaxico$clima,galaxico$tempo);
        }
        if(galaxico$orbita!=null){
            if(galaxico$bruma==null)galaxico$bruma=new Bruma(celestialsAtlas);
            Planeta alvo=galaxico$orbita.mundo();
            if(alvo==null||galaxico$orbita.distancia()>=862){galaxico$bruma.desenhar(pass,galaxico$orbita,galaxico$tempo);return;}
            Globo corpo=galaxico$globos.get(alvo);
            if(corpo==null){corpo=new Globo(celestialsAtlas,alvo);galaxico$globos.put(alvo,corpo);}
            corpo.desenhar(pass,galaxico$orbita);
            galaxico$bruma.desenhar(pass,galaxico$orbita,galaxico$tempo);
            galaxico$bruma.imersao(pass,alvo,galaxico$tempo);
        }else if(galaxico$ativo!=null&&Transicao.intensidade()>0){
            if(galaxico$bruma==null)galaxico$bruma=new Bruma(celestialsAtlas);
            galaxico$bruma.imersao(pass,galaxico$ativo.mundo,galaxico$tempo);
        }
    }
    @Inject(method="renderSun",at=@At("HEAD"),cancellable=true)
    private void galaxico$sol(RenderPass pass,float luz,PoseStack pose,CallbackInfo ci){
        if(galaxico$ativo==null)return;
        int raio=galaxico$ativo.mundo.sol;
        if(raio>0)galaxico$ativo.sol(pass,applyCelestialBodyTransform(pose,100,raio),luz);
        ci.cancel();
    }
    @Inject(method="renderMoon",at=@At("HEAD"),cancellable=true)
    private void galaxico$lua(RenderPass pass,MoonPhase fase,float luz,PoseStack pose,CallbackInfo ci){
        if(galaxico$ativo==null)return;
        int raio=galaxico$ativo.mundo.lua;
        if(raio>0)galaxico$ativo.lua(pass,applyCelestialBodyTransform(pose,100,raio),luz,fase);
        ci.cancel();
    }
    @Inject(method="close",at=@At("HEAD"))
    private void galaxico$liberar(CallbackInfo ci){
        galaxico$malhas.values().forEach(Firmamento::close);
        galaxico$malhas.clear();
        Transicao.limpar();
        if(galaxico$nuvens!=null){galaxico$nuvens.close();galaxico$nuvens=null;}
        galaxico$globos.values().forEach(Globo::close);
        galaxico$globos.clear();
        if(galaxico$bruma!=null){galaxico$bruma.close();galaxico$bruma=null;}
        galaxico$ativo=null;
    }
}
