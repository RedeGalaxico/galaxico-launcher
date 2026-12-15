package br.com.galaxico.atmosferas;
public interface Estado {
    float galaxico$tempo();
    void galaxico$tempo(float tempo);
    Orbita.Vista galaxico$orbita();
    void galaxico$orbita(Orbita.Vista value);
    Planeta galaxico$planeta();
    void galaxico$planeta(Planeta planeta);
}
