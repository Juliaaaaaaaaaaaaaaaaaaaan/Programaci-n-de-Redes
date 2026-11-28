package ar.edu.et32.batallanaval.modelo;

import java.io.Serializable;

public class Posicion implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nombreBarco;
    private final int longitud;
    private final int fila;
    private final int columna;
    private final boolean horizontal;

    public Posicion(String nombreBarco, int longitud, int fila, int columna, boolean horizontal) {
        this.nombreBarco = nombreBarco;
        this.longitud = longitud;
        this.fila = fila;
        this.columna = columna;
        this.horizontal = horizontal;
    }

    public String getNombreBarco() {
        return nombreBarco;
    }

    public int getLongitud() {
        return longitud;
    }

    public int getFila() {
        return fila;
    }

    public int getColumna() {
        return columna;
    }

    public boolean isHorizontal() {
        return horizontal;
    }

    @Override
    public String toString() {
        return nombreBarco + " en " + Coordenada.texto(fila, columna) + (horizontal ? " horizontal" : " vertical");
    }
}
