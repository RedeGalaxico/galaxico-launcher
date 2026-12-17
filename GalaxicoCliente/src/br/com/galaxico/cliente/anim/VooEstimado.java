package br.com.galaxico.cliente.anim;

/** Compatibilidade com servidores sem voo_v1. Amostras por tick, independentes da taxa de quadros. */
final class VooEstimado {
    private int anterior = -1, inicio, estavel, tolerancia;
    private double yAnterior, velocidade;
    private boolean ativo;

    void limpar() {
        anterior = -1;
        estavel = tolerancia = 0;
        ativo = false;
    }

    boolean atualizar(int tick, double y) {
        if (anterior == tick) return ativo;
        int intervalo = tick - anterior;
        if (anterior < 0 || intervalo < 0 || intervalo > 4 || Math.abs(y - yAnterior) > 1.5 * intervalo) {
            limpar();
            inicio = anterior = tick;
            yAnterior = y;
            return false;
        }
        double dy = (y - yAnterior) / intervalo;
        // No pulo, a velocidade muda a cada tick, inclusive na passagem pelo ápice.
        boolean regular = Math.abs(dy) < .018 || Math.abs(dy - velocidade) < .035 && Math.abs(dy) < .95;
        estavel = regular ? estavel + intervalo : 0;
        if (tick - inicio >= 7 && estavel >= 5) {
            ativo = true;
            tolerancia = 5;
        } else if (ativo && (tolerancia -= intervalo) <= 0) ativo = false;
        anterior = tick;
        velocidade = dy;
        yAnterior = y;
        return ativo;
    }
}
