package ar.edu.et32.batallanaval.protocolo;

import java.io.Serializable;
import java.util.ArrayList;

import ar.edu.et32.batallanaval.modelo.Posicion;
import ar.edu.et32.batallanaval.modelo.ResultadoDisparo;

public class Mensaje implements Serializable {

    private static final long serialVersionUID = 1L;

    private final TipoMensaje tipo;
    private String texto = "";
    private String jugador = "";
    private String extra = "";
    private int fila = -1;
    private int columna = -1;
    private boolean bandera;
    private ResultadoDisparo resultado;
    private ArrayList<Posicion> posiciones;

    public Mensaje(TipoMensaje tipo) {
        this.tipo = tipo;
    }

    public Mensaje(TipoMensaje tipo, String texto) {
        this.tipo = tipo;
        this.texto = texto == null ? "" : texto;
    }

    public static Mensaje login(String nombre, String clave) {
        Mensaje mensaje = new Mensaje(TipoMensaje.LOGIN);
        mensaje.jugador = nombre;
        mensaje.extra = clave;
        return mensaje;
    }

    public static Mensaje disparo(int fila, int columna) {
        Mensaje mensaje = new Mensaje(TipoMensaje.DISPARO);
        mensaje.fila = fila;
        mensaje.columna = columna;
        return mensaje;
    }

    public static Mensaje posiciones(ArrayList<Posicion> posiciones) {
        Mensaje mensaje = new Mensaje(TipoMensaje.POSICIONES);
        mensaje.posiciones = posiciones;
        return mensaje;
    }

    public static Mensaje resultado(TipoMensaje tipo, String jugador, int fila, int columna, ResultadoDisparo resultado, String barco) {
        Mensaje mensaje = new Mensaje(tipo, resultado.getTexto());
        mensaje.jugador = jugador;
        mensaje.fila = fila;
        mensaje.columna = columna;
        mensaje.resultado = resultado;
        mensaje.extra = barco == null ? "" : barco;
        return mensaje;
    }

    public static Mensaje turno(boolean tuTurno, String jugadorEnTurno) {
        Mensaje mensaje = new Mensaje(TipoMensaje.TURNO);
        mensaje.bandera = tuTurno;
        mensaje.jugador = jugadorEnTurno;
        return mensaje;
    }

    public static Mensaje chat(String jugador, String texto) {
        Mensaje mensaje = new Mensaje(TipoMensaje.CHAT, texto);
        mensaje.jugador = jugador;
        return mensaje;
    }

    public static Mensaje partidaEncontrada(String sala, String rival) {
        Mensaje mensaje = new Mensaje(TipoMensaje.PARTIDA_ENCONTRADA, sala);
        mensaje.jugador = rival;
        return mensaje;
    }

    public static Mensaje finPartida(String ganador, String motivo, ArrayList<Posicion> flotaRival) {
        Mensaje mensaje = new Mensaje(TipoMensaje.FIN_PARTIDA, motivo);
        mensaje.jugador = ganador;
        mensaje.posiciones = flotaRival;
        return mensaje;
    }

    public TipoMensaje getTipo() {
        return tipo;
    }

    public String getTexto() {
        return texto;
    }

    public String getJugador() {
        return jugador;
    }

    public String getExtra() {
        return extra;
    }

    public int getFila() {
        return fila;
    }

    public int getColumna() {
        return columna;
    }

    public boolean isBandera() {
        return bandera;
    }

    public ResultadoDisparo getResultado() {
        return resultado;
    }

    public ArrayList<Posicion> getPosiciones() {
        return posiciones;
    }
}
