package ar.edu.et32.batallanaval.servidor;

import java.time.Duration;

public class ResumenPartida {

    private final String sala;
    private final String ganador;
    private final String perdedor;
    private final String motivo;
    private final int disparosGanador;
    private final int aciertosGanador;
    private final int disparosPerdedor;
    private final int aciertosPerdedor;
    private final Duration duracion;

    public ResumenPartida(String sala, String ganador, String perdedor, String motivo, int disparosGanador, int aciertosGanador,
            int disparosPerdedor, int aciertosPerdedor, Duration duracion) {
        this.sala = sala;
        this.ganador = ganador;
        this.perdedor = perdedor;
        this.motivo = motivo;
        this.disparosGanador = disparosGanador;
        this.aciertosGanador = aciertosGanador;
        this.disparosPerdedor = disparosPerdedor;
        this.aciertosPerdedor = aciertosPerdedor;
        this.duracion = duracion;
    }

    public String aLineaHistorial() {
        return String.format("%-10s | %s vs %s | ganó %s | %s | disparos %d/%d | %dm %02ds",
                sala, ganador, perdedor, ganador, motivo, disparosGanador, disparosPerdedor,
                duracion.toMinutes(), duracion.toSecondsPart());
    }

    public String getGanador() {
        return ganador;
    }

    public String getPerdedor() {
        return perdedor;
    }

    public int getDisparosGanador() {
        return disparosGanador;
    }

    public int getAciertosGanador() {
        return aciertosGanador;
    }

    public int getDisparosPerdedor() {
        return disparosPerdedor;
    }

    public int getAciertosPerdedor() {
        return aciertosPerdedor;
    }
}
