package br.com.galaxico.cliente.jetpack;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Ângulos da cabeça no referencial do assento, sem uma terceira rotação de rolagem. */
final class OlharCabine {
    private static final double VERTICAL=Math.PI/2;
    private double rumo, elevacao;

    void iniciar(Quaternionf casco,Quaternionf camera){
        var frente=camera.transform(new Vector3f(0,0,-1));
        new Quaternionf(casco).invert().transform(frente);
        double plano=Math.hypot(frente.x,frente.z);
        rumo=plano<1e-6?0:Math.atan2(-frente.x,-frente.z);
        elevacao=Math.atan2(frente.y,plano);
    }

    void mover(double grausRumo,double grausElevacao){
        rumo=Math.IEEEremainder(rumo-Math.toRadians(grausRumo),2*Math.PI);
        elevacao=Math.clamp(elevacao-Math.toRadians(grausElevacao),-VERTICAL,VERTICAL);
    }

    Quaternionf orientar(Quaternionf casco){
        return new Quaternionf(casco).rotateY((float)rumo).rotateX((float)elevacao).normalize();
    }
}
