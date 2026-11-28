package ar.edu.et32.batallanaval.cliente;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

import ar.edu.et32.batallanaval.modelo.Tablero;
import ar.edu.et32.batallanaval.util.Colores;

public final class Pantalla {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int ANCHO = 80;

    private Pantalla() {
    }

    public static synchronized void titulo() {
        System.out.println();
        System.out.println(Colores.NEGRITA + "=".repeat(ANCHO) + Colores.RESET);
        System.out.println(Colores.NEGRITA + "  BATALLA NAVAL - CLIENTE MULTIJUGADOR" + Colores.RESET);
        System.out.println(Colores.NEGRITA + "=".repeat(ANCHO) + Colores.RESET);
    }

    public static synchronized void seccion(String titulo) {
        System.out.println();
        System.out.println(Colores.CYAN + Colores.NEGRITA + "--- " + titulo + " " + "-".repeat(Math.max(3, ANCHO - titulo.length() - 5))
                + Colores.RESET);
    }

    public static void info(String texto) {
        linea("INFO", Colores.CYAN, texto);
    }

    public static void ok(String texto) {
        linea("OK", Colores.VERDE, texto);
    }

    public static void error(String texto) {
        linea("ERROR", Colores.ROJO, texto);
    }

    public static void aviso(String texto) {
        linea("AVISO", Colores.AMARILLO, texto);
    }

    public static void chat(String jugador, String texto, boolean propio) {
        String color = propio ? Colores.AZUL : Colores.VIOLETA;
        linea("CHAT", color, Colores.NEGRITA + jugador + ":" + Colores.RESET + color + " " + texto);
    }

    public static void disparo(String autor, String coordenada, String resultado, boolean acierto) {
        String color = acierto ? Colores.ROJO : Colores.AMARILLO;
        linea("DISPARO", color, String.format("%-12s -> %-4s %s", autor, coordenada, resultado));
    }

    public static synchronized void linea(String etiqueta, String color, String texto) {
        String[] partes = texto.split("\n");
        System.out.printf("%s[%s]%s %s%-8s%s %s%s%n", Colores.GRIS, LocalTime.now().format(HORA), Colores.RESET,
                color + Colores.NEGRITA, etiqueta, Colores.RESET, color + partes[0], Colores.RESET);
        for (int i = 1; i < partes.length; i++) {
            System.out.println(" ".repeat(20) + color + partes[i] + Colores.RESET);
        }
    }

    public static synchronized void tableros(EstadoJuego estado, boolean conFlota) {
        ArrayList<String> lineas = estado.lineasTableros(conFlota);
        System.out.println();
        for (String linea : lineas) {
            System.out.println(linea);
        }
        System.out.println(Colores.GRIS + "  Referencias: " + Colores.AZUL + "~" + Colores.GRIS + " agua   " + Colores.VERDE + "B"
                + Colores.GRIS + " barco   " + Colores.ROJO + "X" + Colores.GRIS + " impacto   " + Colores.AMARILLO + "O"
                + Colores.GRIS + " fallo" + Colores.RESET);
        System.out.println();
    }

    public static synchronized void tablero(String titulo, Tablero tablero) {
        System.out.println();
        System.out.println(Colores.NEGRITA + "  " + titulo + Colores.RESET);
        tablero.mostrarTablero(false);
        System.out.println();
    }

    public static synchronized void finPartida(EstadoJuego estado, boolean gane, String motivo) {
        System.out.println(Colores.NEGRITA + "=".repeat(ANCHO) + Colores.RESET);
        boolean mostrado = gane ? estado.verificarVictoria() : estado.verificarDerrota();
        if (!mostrado) {
            String color = gane ? Colores.VERDE : Colores.ROJO;
            System.out.println(color + Colores.NEGRITA + (gane ? "  VICTORIA" : "  DERROTA") + Colores.RESET);
        }
        System.out.println(Colores.GRIS + "  " + motivo + Colores.RESET);
        System.out.println(Colores.NEGRITA + "=".repeat(ANCHO) + Colores.RESET);
    }

    public static synchronized void ayuda(Fase fase) {
        seccion("COMANDOS - " + fase.getEtiqueta());
        switch (fase) {
            case LOBBY:
                comando("rapida", "Emparejar con el primer rival disponible");
                comando("crear <sala>", "Crear una sala y esperar rival");
                comando("unirse <sala>", "Entrar a una sala que espera rival");
                comando("salas", "Ver salas abiertas y partidas en curso");
                break;
            case EN_SALA:
                comando("cancelar", "Cerrar la sala y volver al lobby");
                comando("salas", "Ver salas abiertas");
                break;
            case COLOCANDO:
                comando("auto", "Posicionar la flota al azar");
                comando("manual", "Posicionar barco por barco (ej: A1 H)");
                comando("chat <mensaje>", "Escribir al rival");
                comando("rendirse", "Abandonar la partida");
                break;
            case ESPERANDO_RIVAL:
                comando("chat <mensaje>", "Escribir al rival");
                comando("rendirse", "Abandonar la partida");
                break;
            case JUGANDO:
                comando("<coordenada>", "Disparar en tu turno (ej: B7, J10)");
                comando("tableros", "Volver a mostrar ambos tableros");
                comando("flota", "Estado de los barcos propios y enemigos");
                comando("chat <mensaje>", "Escribir al rival");
                comando("rendirse", "Abandonar la partida");
                break;
            default:
                break;
        }
        comando("stats", "Ranking y últimas partidas");
        comando("ayuda", "Mostrar esta ayuda");
        comando("salir", "Cerrar el juego");
        System.out.println();
    }

    public static synchronized void prompt(EstadoJuego estado) {
        String detalle = estado.getFase().getEtiqueta();
        String color = Colores.CYAN;
        if (estado.getFase() == Fase.JUGANDO) {
            detalle = estado.isMiTurno() ? "TU TURNO" : "TURNO RIVAL";
            color = estado.isMiTurno() ? Colores.VERDE : Colores.GRIS;
        }
        System.out.print(color + Colores.NEGRITA + "[" + estado.getJugador() + " | " + detalle + "]> " + Colores.RESET);
        System.out.flush();
    }

    public static synchronized void pregunta(String texto) {
        System.out.print(Colores.AMARILLO + texto + Colores.RESET);
        System.out.flush();
    }

    public static String ajustar(String texto, int ancho) {
        return texto.length() >= ancho ? texto.substring(0, ancho) : texto + " ".repeat(ancho - texto.length());
    }

    private static void comando(String comando, String descripcion) {
        System.out.printf("  %s%-18s%s %s%n", Colores.AMARILLO, comando, Colores.RESET, descripcion);
    }
}
