package br.com.galaxico.cliente.jetpack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A câmera gira com a cabine. O jogador mantém os comandos e a mira originais. */
public final class Cabine {
    // Mesmo centro de rotação que Rig.riderSeat usa para o corpo do passageiro.
    static final float CENTRO = .85f;
    private static final float ALTURA = 1.62f;

    // A câmera é alinhada antes da coleta da malha. Usar o mesmo subquadro
    // nos dois pontos evita que o painel deslize durante um quadro demorado.
    record Quadro(Object nave, double tempo, Vec3 pes) {}
    private static Quadro atual;

    static double tempo(long tick, long ultimo, long agora) {
        return tick - 1 + Math.clamp((agora - ultimo) / 50000000.0, 0, 1);
    }

    static Quadro quadro(Object nave) {
        return atual != null && atual.nave == nave ? atual : null;
    }

    static Vec3 olhos(Vec3 pes, Quaternionf rotacao) {
        var eixo = rotacao.transform(new Vector3f(0, ALTURA - CENTRO, 0));
        return pes.add(eixo.x, CENTRO + eixo.y, eixo.z);
    }

    public record Vista(Vec3 posicao, Quaternionf orientacao) {}
    private static float yawInicial, pitchInicial;
    private static int suporte;

    static Quaternionf olhar(Quaternionf casco, float yaw, float pitch) {
        // A frente local das duas famílias é -Z. O mouse atua em torno
        // dos eixos da cabine, inclusive durante a parte invertida do loop.
        float rad = (float)(Math.PI / 180);
        return new Quaternionf(casco).rotateY(-yaw * rad).rotateX(-pitch * rad).normalize();
    }

    private static Vista vista(Camera camera, Quadro anterior, int veiculo, Quaternionf q) {
        // Primeira entrada, troca de assento ou volta do F5 centraliza a visão.
        if (anterior == null || atual.nave != anterior.nave || suporte != veiculo) {
            suporte = veiculo;
            yawInicial = camera.yRot();
            pitchInicial = camera.xRot();
        }
        float yaw = (float)Math.IEEEremainder(camera.yRot() - yawInicial, 360);
        float pitch = Math.clamp(camera.xRot() - pitchInicial, -90, 90);
        return new Vista(olhos(atual.pes, q), olhar(q, yaw, pitch));
    }

    public static Vista alinhar(Camera camera, float parcial) {
        var mc = Minecraft.getInstance();
        if (camera != mc.gameRenderer.mainCamera()) return null;
        var anterior = atual;
        atual = null;
        var p = mc.player;
        if (p == null || camera.entity() != p
                || camera.isDetached() || !mc.options.getCameraType().isFirstPerson()
                || !p.isPassenger() || p.isSpectator()) return null;

        var agulha = AgulhaCliente.find(p.getId());
        if (agulha != null && agulha.latest.phase() != 0 && AgulhaCliente.world == mc.level) {
            double t = tempo(agulha.latest.tick(), AgulhaCliente.last, System.nanoTime());
            atual = new Quadro(agulha, t, p.getPosition(parcial));
            return vista(camera, anterior, p.getVehicle().getId(), agulha.pose(t).q());
        }
        var vaga = VagaLumeCliente.find(p.getId());
        if (vaga != null && vaga.latest.phase() != 0 && VagaLumeCliente.world == mc.level) {
            double t = tempo(vaga.latest.tick(), VagaLumeCliente.last, System.nanoTime());
            atual = new Quadro(vaga, t, p.getPosition(parcial));
            return vista(camera, anterior, p.getVehicle().getId(), vaga.pose(t).q());
        }
        return null;
    }
}

