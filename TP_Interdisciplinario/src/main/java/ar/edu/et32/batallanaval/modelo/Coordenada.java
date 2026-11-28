package ar.edu.et32.batallanaval.modelo;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Coordenada {

    private static final Pattern PATRON = Pattern.compile("^([A-Ja-j])\\s*(10|[1-9])$");

    private final int fila;
    private final int columna;

    private Coordenada(int fila, int columna) {
        this.fila = fila;
        this.columna = columna;
    }

    public static Coordenada parsear(String texto) {
        if (texto == null) {
            return null;
        }
        Matcher matcher = PATRON.matcher(texto.trim());
        if (!matcher.matches()) {
            return null;
        }
        int fila = matcher.group(1).toUpperCase(Locale.ROOT).charAt(0) - 'A';
        int columna = Integer.parseInt(matcher.group(2)) - 1;
        return new Coordenada(fila, columna);
    }

    public static String texto(int fila, int columna) {
        return (char) ('A' + fila) + String.valueOf(columna + 1);
    }

    public int getFila() {
        return fila;
    }

    public int getColumna() {
        return columna;
    }

    @Override
    public String toString() {
        return texto(fila, columna);
    }
}
