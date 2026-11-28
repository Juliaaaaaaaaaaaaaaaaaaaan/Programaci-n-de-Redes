package ar.edu.et32.batallanaval.servidor;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import ar.edu.et32.batallanaval.util.Colores;

public final class LogServidor {

    public enum Evento {
        SISTEMA("SISTEMA", Colores.GRIS),
        CONEXION("CONEXION", Colores.VERDE),
        LOGIN("LOGIN", Colores.VERDE),
        SALA("SALA", Colores.CYAN),
        PARTIDA("PARTIDA", Colores.VIOLETA),
        DISPARO("DISPARO", Colores.AMARILLO),
        CHAT("CHAT", Colores.AZUL),
        ERROR("ERROR", Colores.ROJO),
        DESCONEXION("DESCONEXION", Colores.ROJO);

        private final String etiqueta;
        private final String color;

        Evento(String etiqueta, String color) {
            this.etiqueta = etiqueta;
            this.color = color;
        }
    }

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int ANCHO = 110;

    private LogServidor() {
    }

    public static synchronized void encabezado(String titulo) {
        System.out.println(Colores.NEGRITA + "=".repeat(ANCHO) + Colores.RESET);
        System.out.println(Colores.NEGRITA + "  " + titulo + Colores.RESET);
        System.out.println(Colores.NEGRITA + "=".repeat(ANCHO) + Colores.RESET);
        System.out.printf("%s%-10s  %-12s | %-14s | %-20s | %s%s%n", Colores.GRIS, "HORA", "EVENTO", "HILO", "JUGADOR / ORIGEN",
                "DETALLE", Colores.RESET);
        System.out.println(Colores.GRIS + "-".repeat(ANCHO) + Colores.RESET);
    }

    public static synchronized void evento(Evento evento, String origen, String detalle) {
        System.out.printf("%s[%s]%s  %s%-12s%s %s|%s %-14s %s|%s %-20s %s|%s %s%s%s%n",
                Colores.GRIS, LocalTime.now().format(HORA), Colores.RESET,
                evento.color + Colores.NEGRITA, evento.etiqueta, Colores.RESET,
                Colores.GRIS, Colores.RESET, recortar(Thread.currentThread().getName(), 14),
                Colores.GRIS, Colores.RESET, recortar(origen, 20),
                Colores.GRIS, Colores.RESET, evento.color, detalle, Colores.RESET);
    }

    private static String recortar(String texto, int ancho) {
        if (texto == null) {
            return "";
        }
        return texto.length() > ancho ? texto.substring(0, ancho - 1) + "~" : texto;
    }
}
