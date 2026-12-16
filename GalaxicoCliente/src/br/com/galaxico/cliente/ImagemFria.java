package br.com.galaxico.cliente;

import java.util.zip.Deflater;

public interface ImagemFria {
    int gx$guardar(Deflater compressor, byte[] buffer);
    void gx$restaurar();
}
