package ar.edu.et32.batallanaval.servidor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Random;

import ar.edu.et32.batallanaval.modelo.Barco;
import ar.edu.et32.batallanaval.modelo.Coordenada;
import ar.edu.et32.batallanaval.modelo.Posicion;
import ar.edu.et32.batallanaval.modelo.ResultadoDisparo;
import ar.edu.et32.batallanaval.modelo.Tablero;
import ar.edu.et32.batallanaval.modelo.TipoBarco;
import ar.edu.et32.batallanaval.protocolo.Mensaje;
import ar.edu.et32.batallanaval.protocolo.TipoMensaje;

public class Partida {

    public enum Estado {
        COLOCANDO,
        EN_CURSO,
        TERMINADA
    }

    private final String sala;
    private final ManejadorCliente[] jugadores = new ManejadorCliente[2];
    private final Tablero[] tableros = new Tablero[2];
    private final boolean[] listos = new boolean[2];
    private final int[] disparos = new int[2];
    private final int[] aciertos = new int[2];
    private final Estadisticas estadisticas;
    private final LocalDateTime inicio = LocalDateTime.now();
    private volatile Estado estado = Estado.COLOCANDO;
    private int turno;

    public Partida(String sala, ManejadorCliente jugador1, ManejadorCliente jugador2, Estadisticas estadisticas) {
        this.sala = sala;
        this.jugadores[0] = jugador1;
        this.jugadores[1] = jugador2;
        this.estadisticas = estadisticas;
    }

    public synchronized void iniciar() {
        for (int i = 0; i < 2; i++) {
            jugadores[i].setPartida(this);
            jugadores[i].enviar(Mensaje.partidaEncontrada(sala, jugadores[otro(i)].getNombre()));
        }
        LogServidor.evento(LogServidor.Evento.PARTIDA, sala, jugadores[0].getNombre() + " vs " + jugadores[1].getNombre()
                + ". Colocando barcos");
    }

    public synchronized void recibirPosiciones(ManejadorCliente jugador, ArrayList<Posicion> posiciones) {
        int indice = indiceDe(jugador);
        if (estado != Estado.COLOCANDO || listos[indice]) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "No se pueden enviar posiciones en este momento"));
            return;
        }

        Tablero tablero = new Tablero();
        boolean valido = posiciones != null && posiciones.size() == TipoBarco.values().length;
        if (valido) {
            for (Posicion posicion : posiciones) {
                if (!tablero.colocarBarco(posicion.getNombreBarco(), posicion.getFila(), posicion.getColumna(),
                        posicion.getLongitud(), posicion.isHorizontal())) {
                    valido = false;
                    break;
                }
            }
        }
        if (!valido || !tablero.flotaCompleta()) {
            LogServidor.evento(LogServidor.Evento.ERROR, jugador.getNombre(), "Posiciones rechazadas en " + sala);
            jugador.enviar(new Mensaje(TipoMensaje.POSICIONES_RECHAZADAS,
                    "La flota no es válida: barcos superpuestos, fuera del tablero o incompletos"));
            return;
        }

        tableros[indice] = tablero;
        listos[indice] = true;
        LogServidor.evento(LogServidor.Evento.PARTIDA, jugador.getNombre(), "Flota posicionada en " + sala);

        if (!listos[otro(indice)]) {
            jugador.enviar(new Mensaje(TipoMensaje.POSICIONES_OK, "Flota confirmada. Esperando que "
                    + jugadores[otro(indice)].getNombre() + " termine de posicionar"));
            return;
        }

        jugador.enviar(new Mensaje(TipoMensaje.POSICIONES_OK, "Flota confirmada"));
        estado = Estado.EN_CURSO;
        turno = new Random().nextInt(2);
        for (ManejadorCliente j : jugadores) {
            j.enviar(new Mensaje(TipoMensaje.INICIO_PARTIDA, "Comienza la batalla. Empieza " + jugadores[turno].getNombre()));
        }
        LogServidor.evento(LogServidor.Evento.PARTIDA, sala, "Partida en curso. Empieza " + jugadores[turno].getNombre());
        notificarTurno();
    }

    public synchronized void disparar(ManejadorCliente jugador, int fila, int columna) {
        int indice = indiceDe(jugador);
        if (estado != Estado.EN_CURSO) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "La partida todavía no comenzó"));
            return;
        }
        if (indice != turno) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "No es tu turno"));
            return;
        }

        int rival = otro(indice);
        ResultadoDisparo resultado = tableros[rival].procesarDisparo(fila, columna);
        if (!resultado.esValido()) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, resultado.getTexto() + ". Volvé a disparar"));
            return;
        }

        disparos[indice]++;
        if (resultado.esAcierto()) {
            aciertos[indice]++;
        }
        Barco barco = tableros[rival].getUltimoBarcoImpactado();
        String nombreBarco = resultado == ResultadoDisparo.HUNDIDO ? barco.getNombre() : null;

        LogServidor.evento(LogServidor.Evento.DISPARO, jugador.getNombre(), sala + " -> " + Coordenada.texto(fila, columna) + " "
                + resultado.getTexto() + (nombreBarco == null ? "" : " " + nombreBarco));

        jugador.enviar(Mensaje.resultado(TipoMensaje.RESULTADO_DISPARO, jugador.getNombre(), fila, columna, resultado, nombreBarco));
        jugadores[rival].enviar(Mensaje.resultado(TipoMensaje.DISPARO_RECIBIDO, jugador.getNombre(), fila, columna, resultado, nombreBarco));

        if (tableros[rival].todosLosBarcosCaidos()) {
            finalizar(indice, jugador.getNombre() + " hundió toda la flota de " + jugadores[rival].getNombre());
            return;
        }
        turno = rival;
        notificarTurno();
    }

    public synchronized void chat(ManejadorCliente jugador, String texto) {
        ManejadorCliente rival = jugadores[otro(indiceDe(jugador))];
        rival.enviar(Mensaje.chat(jugador.getNombre(), texto));
        LogServidor.evento(LogServidor.Evento.CHAT, jugador.getNombre(), sala + " -> " + texto);
    }

    public synchronized void abandonar(ManejadorCliente jugador, String motivo) {
        if (estado == Estado.TERMINADA) {
            return;
        }
        finalizar(otro(indiceDe(jugador)), motivo);
    }

    private void finalizar(int ganador, String motivo) {
        estado = Estado.TERMINADA;
        int perdedor = otro(ganador);

        LogServidor.evento(LogServidor.Evento.PARTIDA, sala, "Fin. Ganó " + jugadores[ganador].getNombre() + " (" + motivo + ")");
        estadisticas.registrarPartida(new ResumenPartida(sala, jugadores[ganador].getNombre(), jugadores[perdedor].getNombre(),
                motivo, disparos[ganador], aciertos[ganador], disparos[perdedor], aciertos[perdedor],
                Duration.between(inicio, LocalDateTime.now())));

        for (int i = 0; i < 2; i++) {
            ArrayList<Posicion> flotaRival = tableros[otro(i)] == null ? null : tableros[otro(i)].getPosiciones();
            jugadores[i].enviar(Mensaje.finPartida(jugadores[ganador].getNombre(), motivo, flotaRival));
            jugadores[i].salirDePartida();
        }
    }

    private void notificarTurno() {
        for (int i = 0; i < 2; i++) {
            jugadores[i].enviar(Mensaje.turno(i == turno, jugadores[turno].getNombre()));
        }
    }

    private int indiceDe(ManejadorCliente jugador) {
        return jugadores[0] == jugador ? 0 : 1;
    }

    private int otro(int indice) {
        return 1 - indice;
    }

    public boolean isTerminada() {
        return estado == Estado.TERMINADA;
    }

    public Estado getEstado() {
        return estado;
    }

    public String getSala() {
        return sala;
    }
}
