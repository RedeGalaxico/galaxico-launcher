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
    // O zero é a atitude do casco no início do voo. A direção que o jogador
    // escolheu no solo continua sendo a direção do primeiro quadro no ar.
    private static Object nave;
    private static int suporte;
    private static final Quaternionf inversaInicial = new Quaternionf();

    private static Vista vista(Camera camera, int veiculo, int fase, Quaternionf q) {
        if (fase == 0 || nave != atual.nave || suporte != veiculo) {
            nave = atual.nave;
            suporte = veiculo;
            inversaInicial.set(q).invert();
        }
        // Manter a referência na troca de câmera e ao voar de cabeça para baixo.
        if (fase == 0 || camera.isDetached() || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            atual = null;
            return null;
        }
        var olhar = new Quaternionf(q).mul(inversaInicial).mul(camera.rotation()).normalize();
        return new Vista(olhos(atual.pes, q), olhar);
    }

    public static Vista alinhar(Camera camera, float parcial) {
        var mc = Minecraft.getInstance();
        if (camera != mc.gameRenderer.mainCamera()) return null;
        atual = null;
        var p = mc.player;
        if (p == null || !p.isPassenger() || p.isSpectator()) {
            nave = null;
            return null;
        }
        if (camera.entity() != p) return null;

        var agulha = AgulhaCliente.find(p.getId());
        if (agulha != null && AgulhaCliente.world == mc.level) {
            double t = tempo(agulha.latest.tick(), AgulhaCliente.last, System.nanoTime());
            atual = new Quadro(agulha, t, p.getPosition(parcial));
            return vista(camera, p.getVehicle().getId(), agulha.latest.phase(), agulha.pose(t).q());
        }
        var vaga = VagaLumeCliente.find(p.getId());
        if (vaga != null && VagaLumeCliente.world == mc.level) {
            double t = tempo(vaga.latest.tick(), VagaLumeCliente.last, System.nanoTime());
            atual = new Quadro(vaga, t, p.getPosition(parcial));
            return vista(camera, p.getVehicle().getId(), vaga.latest.phase(), vaga.pose(t).q());
        }
        nave = null;
        return null;
    }
}
