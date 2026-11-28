package ar.edu.et32.batallanaval.modelo;

public enum ResultadoDisparo {

    AGUA("Agua"),
    IMPACTO("¡IMPACTO!"),
    HUNDIDO("¡HUNDIDO!"),
    REPETIDO("Ya se disparó en esa posición"),
    INVALIDO("Posición fuera del tablero");

    private final String texto;

    ResultadoDisparo(String texto) {
        this.texto = texto;
    }

    public String getTexto() {
        return texto;
    }

    public boolean esValido() {
        return this == AGUA || this == IMPACTO || this == HUNDIDO;
    }

    public boolean esAcierto() {
        return this == IMPACTO || this == HUNDIDO;
    }
}
