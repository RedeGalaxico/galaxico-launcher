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
        for (int i = 0; i < pecas.length; i++) {
            if (pecas[i] == null) continue;
            var matrizes = pecas[i].matrizes(i, partes, juntas, vestido.galaxico$panos()[i], estado.ageInTicks);
            enviar(pecas[i], i, matrizes, pilha, fila, claridade, camada, vestido.galaxico$encantadas()[i]);
            EfeitosNaris.enviar(pecas[i], i, matrizes, pilha, fila, estado.ageInTicks, vestido.galaxico$panos()[i], estado);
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
                              int claridade, int camada, boolean encantada) {
        var tipo = encantada ? RenderTypes.armorCutoutNoCullGlint(modelo.textura) : RenderTypes.entityCutout(modelo.textura);
        boolean luz = modelo.temLuz(peca);
        var solidos = modelo.rigidos(ossos,peca);
        net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer original = (pose, saida) -> {
            modelo.desenhar(pose, saida, solidos, false, claridade, camada);
            if (luz) modelo.desenhar(pose, saida, solidos, true, claridade, camada);
        };
        fila.submitCustomGeometry(pilha,tipo,encantada?original:new br.com.galaxico.cliente.jetpack.Instancias(modelo,solidos,modelo.foscos,luz?modelo.acesos:null,null,claridade,camada,original));
        if(solidos!=ossos)fila.submitCustomGeometry(pilha,tipo,
            (pose,saida)->{modelo.desenharPanos(pose,saida,ossos,claridade,camada);
                if(luz)modelo.desenharBordados(pose,saida,ossos,camada);});
        // Segunda passada só com as luzes: é a que os shaders reconhecem como emissiva.
        if (luz) fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(modelo.textura),
            (pose, saida) -> {modelo.desenhar(pose,saida,solidos,true,claridade,camada);
                if(solidos!=ossos)modelo.desenharBordados(pose,saida,ossos,camada);});
    }
}