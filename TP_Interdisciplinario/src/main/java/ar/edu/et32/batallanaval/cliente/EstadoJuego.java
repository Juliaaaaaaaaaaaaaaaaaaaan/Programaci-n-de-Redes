package ar.edu.et32.batallanaval.cliente;

import java.util.ArrayList;
import java.util.List;

import ar.edu.et32.batallanaval.modelo.Posicion;
import ar.edu.et32.batallanaval.modelo.ResultadoDisparo;
import ar.edu.et32.batallanaval.modelo.Tablero;

public class EstadoJuego {

    private final String jugador;
    private volatile Fase fase = Fase.LOBBY;
    private volatile boolean miTurno;
    private String rival = "";
    private String sala = "";
    private Tablero propio = new Tablero();
    private Tablero enemigo = new Tablero();

    public EstadoJuego(String jugador) {
        this.jugador = jugador;
    }

    public synchronized void nuevaPartida(String sala, String rival) {
        this.sala = sala;
        this.rival = rival;
        this.propio = new Tablero();
        this.enemigo = new Tablero();
        this.enemigo.registrarFlotaOculta();
        this.miTurno = false;
        this.fase = Fase.COLOCANDO;
    }

    public synchronized void confirmarFlota(Tablero tablero) {
        this.propio = tablero;
        this.fase = Fase.ESPERANDO_RIVAL;
    }

    public synchronized void registrarDisparoPropio(int fila, int columna, ResultadoDisparo resultado, String barco) {
        enemigo.marcarDisparo(fila, columna, resultado.esAcierto());
        if (resultado == ResultadoDisparo.HUNDIDO) {
            enemigo.marcarHundido(barco);
        }
    }

    public synchronized void registrarDisparoRival(int fila, int columna) {
        propio.procesarDisparo(fila, columna);
    }

    public synchronized void revelarFlotaRival(List<Posicion> posiciones) {
        enemigo.revelar(posiciones);
    }

    public synchronized ArrayList<String> lineasTableros(boolean conFlota) {
        ArrayList<String> lineas = new ArrayList<>();
        ArrayList<String> izquierda = propio.lineasTablero(false);
        ArrayList<String> derecha = enemigo.lineasTablero(true);
        String separacion = "      ";

        lineas.add(Pantalla.ajustar("  TU FLOTA (" + jugador + ")", Tablero.ANCHO_VISIBLE) + separacion + "  FLOTA DE " + rival.toUpperCase());
        for (int i = 0; i < izquierda.size(); i++) {
            lineas.add(izquierda.get(i) + separacion + derecha.get(i));
        }
        lineas.add(Pantalla.ajustar("  Barcos hundidos: " + propio.barcosHundidos() + "/5", Tablero.ANCHO_VISIBLE) + separacion
                + "  Barcos hundidos: " + enemigo.barcosHundidos() + "/5");

        if (conFlota) {
            ArrayList<String> flotaPropia = propio.lineasBarcos();
            ArrayList<String> flotaEnemiga = enemigo.lineasBarcos();
            lineas.add("");
            lineas.add("  TU FLOTA");
            for (String linea : flotaPropia) {
                lineas.add("  " + linea);
            }
            lineas.add("  FLOTA ENEMIGA (solo se informan los hundidos)");
            for (String linea : flotaEnemiga) {
                lineas.add("  " + linea);
            }
        }
        return lineas;
    }

    public synchronized boolean verificarVictoria() {
        return enemigo.verificarVictoria();
    }

    public synchronized boolean verificarDerrota() {
        return propio.verificarDerrota();
    }

    public synchronized void terminarPartida() {
        miTurno = false;
        fase = Fase.LOBBY;
    }

    public String getJugador() {
        return jugador;
    }

    public Fase getFase() {
        return fase;
    }

    public void setFase(Fase fase) {
        this.fase = fase;
    }

    public boolean isMiTurno() {
        return miTurno;
    }

    public void setMiTurno(boolean miTurno) {
        this.miTurno = miTurno;
    }

    public synchronized String getRival() {
        return rival;
    }

    public synchronized String getSala() {
        return sala;
    }
}
