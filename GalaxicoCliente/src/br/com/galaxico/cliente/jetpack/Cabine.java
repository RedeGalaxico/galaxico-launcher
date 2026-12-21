package br.com.galaxico.cliente.jetpack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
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
    // O olhar escolhido no solo é convertido para os eixos do assento no primeiro quadro.
    private static Object nave;
    private static int suporte;
    private static boolean emVoo;
    private static final OlharCabine olhar = new OlharCabine();

    public static void girar(Entity entidade,double rumo,double elevacao) {
        var mc = Minecraft.getInstance();
        if (!emVoo || nave == null || entidade != mc.player || entidade.isSpectator()
            || entidade.getVehicle() == null || entidade.getVehicle().getId() != suporte
            || !mc.options.getCameraType().isFirstPerson()) return;
        olhar.mover(rumo,elevacao);
    }

    private static Vista vista(Camera camera, int veiculo, int fase, Quaternionf q) {
        if (fase == 0 || nave != atual.nave || suporte != veiculo) {
            nave = atual.nave;
            suporte = veiculo;
            olhar.iniciar(q,camera.rotation());
        }
        emVoo = fase != 0;
        if (fase == 0 || camera.isDetached() || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            atual = null;
            return null;
        }
        return new Vista(olhos(atual.pes, q), olhar.orientar(q));
    }

    public static Vista alinhar(Camera camera, float parcial) {
        var mc = Minecraft.getInstance();
        if (camera != mc.gameRenderer.mainCamera()) return null;
        emVoo = false;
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
