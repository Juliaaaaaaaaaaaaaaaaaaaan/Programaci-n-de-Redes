package ar.edu.et32.batallanaval.cliente;

public enum Fase {

    LOBBY("LOBBY"),
    EN_SALA("EN SALA"),
    COLOCANDO("COLOCANDO BARCOS"),
    ESPERANDO_RIVAL("ESPERANDO RIVAL"),
    JUGANDO("EN PARTIDA"),
    CERRADO("DESCONECTADO");

    private final String etiqueta;

    Fase(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean enPartida() {
        return this == COLOCANDO || this == ESPERANDO_RIVAL || this == JUGANDO;
    }
}
