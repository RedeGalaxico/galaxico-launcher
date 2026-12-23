package br.com.galaxico.cliente.armadura;

import br.com.galaxico.cliente.anim.Pose;

/** Dados do Galáxico guardados no estado de desenho de qualquer humanoide. */
public interface Vestido {
    /** Armadura por peça (elmo, peito, grevas, botas); posição nula = nada do Galáxico. */
    Modelo[] galaxico$pecas();
    boolean[] galaxico$encantadas();
    float[][] galaxico$panos();
    /** Peças móveis e partículas das armaduras Tier 1, por peça; o mesmo objeto serve a todas as peças do mesmo modelo. */
    br.com.galaxico.cliente.armadura.movel.Movel[] galaxico$moveis();
    Pose galaxico$pose();
    void galaxico$pose(Pose pose);
    /** Pose de braços pedida pelo item 3D na mão (Itens3D.bracos). */
    float[] galaxico$bracos();
    /** Peças vestidas .gxi por lugar (elmo, peito, grevas, botas). */
    br.com.galaxico.cliente.itens.Quadro[] galaxico$itens();
}