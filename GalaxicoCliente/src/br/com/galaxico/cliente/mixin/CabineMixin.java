package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.Cabine;
import br.com.galaxico.cliente.jetpack.VisualSupercruzeiro;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CabineMixin {
    @Shadow protected abstract void setPosition(Vec3 pos);

    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;

    @Inject(method="alignWithEntity(F)V", at=@At("TAIL"))
    private void galaxico$assento(float parcial, CallbackInfo ci) {
        var camera = (Camera)(Object)this;
        VisualSupercruzeiro.atualizar(camera);
        var vista = Cabine.alinhar(camera, parcial);
        if (vista == null && !VisualSupercruzeiro.vibra(camera)) return;
        var q = vista == null ? new Quaternionf(rotation) : vista.orientacao();
        boolean vibrou = VisualSupercruzeiro.vibrar(camera,q);
        if (vista == null && !vibrou) return;
        var f = q.transform(new Vector3f(0, 0, -1));
        double plano = Math.hypot(f.x, f.z);
        float yaw = plano < 1e-6 ? camera.yRot() : (float)Math.toDegrees(Math.atan2(-f.x, f.z));
        float pitch = (float)Math.toDegrees(Math.atan2(-f.y, plano));
        if (vista != null) setPosition(vista.posicao());
        setRotation(yaw, pitch);
        // Dois ângulos não descrevem a rolagem. Preservar a base completa
        // também elimina o salto de orientação ao passar pela vertical.
        rotation.set(q);
        forwards.set(f);
        q.transform(up.set(0, 1, 0));
        q.transform(left.set(-1, 0, 0));
    }
}

