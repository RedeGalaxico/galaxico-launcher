package br.com.galaxico.cliente.armadura;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.anim.Esqueleto;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

public final class Desenho {
    private static final EquipmentSlot[] LUGARES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private Desenho() {}

    public static int indice(EquipmentSlot lugar) {
        for (int i = 0; i < LUGARES.length; i++) if (LUGARES[i] == lugar) return i;
        return -1;
    }

    /** Lê o equipamento da entidade e esconde o capacete comum quando a peça é nossa. */
    public static void extrair(LivingEntity entidade, LivingEntityRenderState estado) {
        if (!(estado instanceof Vestido vestido)) return;
        var pecas = vestido.galaxico$pecas();
        for (int i = 0; i < LUGARES.length; i++) {
            var pilha = Opcoes.armaduras3d ? entidade.getItemBySlot(LUGARES[i]) : null;
            pecas[i] = Modelo.doItem(pilha, i);
            vestido.galaxico$encantadas()[i] = pecas[i] != null && pilha.hasFoil();
            vestido.galaxico$panos()[i] = null;
            vestido.galaxico$moveis()[i] = null;
            // peça vestida .gxi (bloco worn), quando não há armadura .gxa para o lugar
            var itens = vestido.galaxico$itens();
            itens[i] = null;
            if (pecas[i] == null) {
                var peca = entidade.getItemBySlot(LUGARES[i]);
                itens[i] = br.com.galaxico.cliente.itens.Itens3D.vestivel(peca, i, entidade);
                if (itens[i] != null) vestido.galaxico$encantadas()[i] = peca.hasFoil();
            }
        }
        if (pecas[Modelo.ELMO] != null || vestido.galaxico$itens()[Modelo.ELMO] != null) estado.headItem.clear();
    }

    private static Matrix4f parte(Matrix4f raiz, ModelPart parte) {
        var repouso = parte.getInitialPose();
        return new Matrix4f(raiz).translate(parte.x, parte.y, parte.z).rotateZYX(parte.zRot, parte.yRot, parte.xRot)
            .scale(parte.xScale, parte.yScale, parte.zScale).translate(-repouso.x(), -repouso.y(), -repouso.z());
    }

    /** Posa as peças móveis uma vez por modelo, com o corpo na pose deste quadro. */
    private static br.com.galaxico.cliente.armadura.movel.Movel[] moveis(Vestido vestido, HumanoidModel<?> boneco, float[] juntas) {
        var saida = new br.com.galaxico.cliente.armadura.movel.Movel[4];
        Matrix4f[] partes = null;
        for (int i = 0; i < saida.length; i++) {
            var modelo = vestido.galaxico$pecas()[i];
            if (modelo == null || !modelo.movel) continue;
            for (int j = 0; j < i; j++) if (saida[j] != null && saida[j].modelo == modelo) saida[i] = saida[j];
            if (saida[i] != null) continue;
            saida[i] = vestido.galaxico$moveis()[i];
            if (saida[i] == null) saida[i] = br.com.galaxico.cliente.armadura.movel.Movel.parado(modelo);
            if (partes == null) {
                var um = new Matrix4f();
                partes = new Matrix4f[]{parte(um, boneco.head), parte(um, boneco.body), parte(um, boneco.rightArm), parte(um, boneco.leftArm), parte(um, boneco.rightLeg), parte(um, boneco.leftLeg)};
            }
            saida[i].posar(partes, juntas, vestido.galaxico$panos()[i]);
        }
        return saida;
    }

    // Pontos da malha já animada. As duas bases têm origem no tornozelo.
    // O cano acompanha a canela e a sola acompanha a rotação adicional do pé.
    private static Matrix4f local(Matrix4f m,ModelPart p) {
        return m.translate(p.x,p.y,p.z).rotateZYX(p.zRot,p.yRot,p.xRot).scale(p.xScale,p.yScale,p.zScale);
    }
    private static void pe(Matrix4f[] partes,Matrix4f raiz,ModelPart perna,int lado) {
        var m=local(new Matrix4f(raiz),perna);
        if(perna.hasChild(Esqueleto.DOBRA)){
            var canela=perna.getChild(Esqueleto.DOBRA);
            local(m,canela);
            if(canela.hasChild(Esqueleto.PE)){
                var pe=canela.getChild(Esqueleto.PE);
                partes[8+lado]=new Matrix4f(m).translate(pe.x,pe.y,pe.z);
                partes[6+lado]=local(m,pe);
                return;
            }
            m.translate(0,4,0);
        }else m.translate(0,10,0);
        partes[6+lado]=partes[8+lado]=m;
    }
    private static final boolean INTEIRAS = Boolean.getBoolean("galaxico.otimizacao.armadurasInteiras");
    /** Detalhe pela distância até a câmera. Fora do mundo (inventário) devolve -1: malha inteira. */
    private static int nivel(PoseStack pilha, HumanoidRenderState estado) {
        if (INTEIRAS) return 0;
        // Um ponto do mapa de sombras é maior que as faces cortadas aqui. A pose vem girada pelo sol: não dá para medir distância.
        if (EfeitosNaris.sombra()) return 1;
        var mc = net.minecraft.client.Minecraft.getInstance();
        var camera = mc.gameRenderer.mainCamera();
        var cam = camera.position();
        var p = pilha.last().pose();
        if (Math.abs(cam.x + p.m30() - estado.x) > 3 || Math.abs(cam.y + p.m31() - estado.y) > 4 || Math.abs(cam.z + p.m32() - estado.z) > 3) return -1;
        // o bloco mais próximo do corpo define o nível
        double d = Math.max(.5, Math.sqrt(p.m30() * p.m30() + p.m31() * p.m31() + p.m32() * p.m32()) - 1.5);
        double tan = Math.tan(Math.toRadians(Math.clamp(camera.getFov(), 5, 110)) / 2);
        float unidade = (float) (mc.gameRenderer.mainRenderTarget().height / (2 * tan * d) / 16 * Math.max(1, estado.scale));
        return Modelo.nivel(unidade);
    }
    public static void vestir(HumanoidModel<?> boneco, PoseStack pilha, SubmitNodeCollector fila, int claridade, HumanoidRenderState estado) {
        br.com.galaxico.cliente.anim.ManoplaVestida.corpo(boneco,pilha,fila,claridade,estado);
        var vestido = (Vestido) estado;
        var pecas = vestido.galaxico$pecas();
        var itens = vestido.galaxico$itens();
        if (estado.isBaby || pecas[0] == null && pecas[1] == null && pecas[2] == null && pecas[3] == null
            && itens[0] == null && itens[1] == null && itens[2] == null && itens[3] == null) return;
        var raiz = new Matrix4f().scaling(1 / 16f);
        var base = boneco.root();
        raiz.translate(base.x, base.y, base.z).rotateZYX(base.zRot, base.yRot, base.xRot).scale(base.xScale, base.yScale, base.zScale);
        var partes = new Matrix4f[]{parte(raiz, boneco.head), parte(raiz, boneco.body), parte(raiz, boneco.rightArm),
            parte(raiz, boneco.leftArm), parte(raiz, boneco.rightLeg), parte(raiz, boneco.leftLeg)};
        var juntas = Esqueleto.juntas(boneco);
        int camada = LivingEntityRenderer.getOverlayCoords(estado, 0);
        var moveis = moveis(vestido, boneco, juntas);
        int nivel = nivel(pilha, estado);
        for (int i = 0; i < pecas.length; i++) {
            if (pecas[i] == null) continue;
            var matrizes = pecas[i].matrizes(i, partes, juntas, vestido.galaxico$panos()[i], estado.ageInTicks, null, moveis[i]);
            enviar(pecas[i].detalhe(Math.max(0, nivel)), i, matrizes, pilha, fila, claridade, camada, vestido.galaxico$encantadas()[i], nivel >= 0);
            if (moveis[i] == null) EfeitosNaris.enviar(pecas[i], i, matrizes, pilha, fila, estado.ageInTicks, vestido.galaxico$panos()[i], estado);
        }
        if (!EfeitosNaris.sombra()) for (int i = 0; i < moveis.length; i++) {
            if (moveis[i] == null) continue;
            int vestidas = 0;
            for (int j = 0; j < moveis.length; j++) if (moveis[j] == moveis[i]) { if (j < i) { vestidas = 0; break; } vestidas |= 1 << j; }
            if (vestidas != 0) moveis[i].desenhar(vestidas, raiz, pilha, fila, estado);
        }
        if(itens[3]!=null){
            partes=java.util.Arrays.copyOf(partes,10);
            pe(partes,raiz,boneco.rightLeg,0);
            pe(partes,raiz,boneco.leftLeg,1);
        }
        for (int i = 0; i < itens.length; i++) {
            if (itens[i] != null) br.com.galaxico.cliente.itens.Desenhista.vestir(itens[i], partes, pilha, fila, claridade, camada, vestido.galaxico$encantadas()[i]);
        }
    }

    public static void enviar(Modelo modelo, int peca, Matrix4f[] ossos, PoseStack pilha, SubmitNodeCollector fila,
                              int claridade, int camada, boolean encantada) { enviar(modelo, peca, ossos, pilha, fila, claridade, camada, encantada, false); }
    private static void enviar(Modelo modelo, int peca, Matrix4f[] ossos, PoseStack pilha, SubmitNodeCollector fila,
                              int claridade, int camada, boolean encantada, boolean naPlaca) {
        var tipo = encantada ? RenderTypes.armorCutoutNoCullGlint(modelo.textura) : RenderTypes.entityCutout(modelo.textura);
        boolean luz = modelo.temLuz(peca);
        var solidos = modelo.rigidos(ossos,peca);
        net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer original = (pose, saida) -> {
            if (naPlaca && MalhaPlaca.pedir(modelo, peca, tipo, pose.pose(), solidos, claridade, camada)) return;
            modelo.desenhar(pose, saida, solidos, false, claridade, camada);
            if (luz) modelo.desenhar(pose, saida, solidos, true, claridade, camada);
        };
        fila.submitCustomGeometry(pilha,tipo,encantada&&INTEIRAS?original:new br.com.galaxico.cliente.jetpack.Instancias(modelo,solidos,modelo.foscos,luz?modelo.acesos:null,null,claridade,camada,original));
        if(solidos!=ossos)fila.submitCustomGeometry(pilha,tipo,
            (pose,saida)->{modelo.desenharPanos(pose,saida,ossos,claridade,camada);
                if(luz)modelo.desenharBordados(pose,saida,ossos,camada);});
        // Segunda passada só com as luzes: é a que os shaders reconhecem como emissiva.
        // Sem shader estas faces já saíram com brilho pleno e a cópia não muda nenhum pixel. O encanto passa por cima, então ela fica.
        if (luz && (encantada || INTEIRAS || br.com.galaxico.cliente.jetpack.FrotaGpu.comShader()) && !EfeitosNaris.sombra()) fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(modelo.textura),
            (pose, saida) -> {modelo.desenhar(pose,saida,solidos,true,claridade,camada);
                if(solidos!=ossos)modelo.desenharBordados(pose,saida,ossos,camada);});
    }
}