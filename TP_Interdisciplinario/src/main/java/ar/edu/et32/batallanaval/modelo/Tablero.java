package ar.edu.et32.batallanaval.modelo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ar.edu.et32.batallanaval.util.Colores;

public final class Tablero {

    public static final int TAMANIO = 10;
    public static final int ANCHO_VISIBLE = 3 + TAMANIO * 3;

    private ArrayList<ArrayList<Celda>> tablero;
    private ArrayList<Barco> barcos;
    private ArrayList<Posicion> posiciones;
    private Barco ultimoBarcoImpactado;

    public Tablero() {
        inicializarTablero();
    }

    public void inicializarTablero() {
        tablero = new ArrayList<>();
        for (int fila = 0; fila < TAMANIO; fila++) {
            ArrayList<Celda> filaCeldas = new ArrayList<>();
            for (int columna = 0; columna < TAMANIO; columna++) {
                filaCeldas.add(new Celda());
            }
            tablero.add(filaCeldas);
        }
        barcos = new ArrayList<>();
        posiciones = new ArrayList<>();
        ultimoBarcoImpactado = null;
    }

    public boolean colocarBarco(String nombre, int fila, int col, int longitud, boolean horizontal) {
        if (longitud <= 0 || !posicionValida(fila, col) || buscarBarco(nombre) != null) {
            return false;
        }
        int filaFinal = horizontal ? fila : fila + longitud - 1;
        int columnaFinal = horizontal ? col + longitud - 1 : col;
        if (!posicionValida(filaFinal, columnaFinal)) {
            return false;
        }

        for (int i = 0; i < longitud; i++) {
            if (celda(fila + (horizontal ? 0 : i), col + (horizontal ? i : 0)).getTipo() != TipoCelda.AGUA) {
                return false;
            }
        }

        for (int i = 0; i < longitud; i++) {
            Celda celda = celda(fila + (horizontal ? 0 : i), col + (horizontal ? i : 0));
            celda.setTipo(TipoCelda.BARCO);
            celda.setNombreBarco(nombre);
        }
        barcos.add(new Barco(nombre, longitud));
        posiciones.add(new Posicion(nombre, longitud, fila, col, horizontal));
        return true;
    }

    public void colocarFlotaAleatoria(Random random) {
        inicializarTablero();
        for (TipoBarco tipo : TipoBarco.values()) {
            boolean colocado = false;
            while (!colocado) {
                colocado = colocarBarco(tipo.getNombre(), random.nextInt(TAMANIO), random.nextInt(TAMANIO),
                        tipo.getLongitud(), random.nextBoolean());
            }
        }
    }

    public ResultadoDisparo procesarDisparo(int fila, int col) {
        ultimoBarcoImpactado = null;
        if (!posicionValida(fila, col)) {
            return ResultadoDisparo.INVALIDO;
        }
        Celda celda = celda(fila, col);
        if (celda.isDisparada()) {
            return ResultadoDisparo.REPETIDO;
        }

        celda.setDisparada(true);
        if (celda.getTipo() == TipoCelda.BARCO) {
            celda.setTipo(TipoCelda.IMPACTO);
            Barco barco = buscarBarco(celda.getNombreBarco());
            barco.recibirImpacto();
            ultimoBarcoImpactado = barco;
            return barco.estaHundido() ? ResultadoDisparo.HUNDIDO : ResultadoDisparo.IMPACTO;
        }
        celda.setTipo(TipoCelda.FALLO);
        return ResultadoDisparo.AGUA;
    }

    public String disparar(int fila, int col) {
        ResultadoDisparo resultado = procesarDisparo(fila, col);
        if (resultado == ResultadoDisparo.HUNDIDO) {
            return resultado.getTexto() + " " + ultimoBarcoImpactado.getNombre();
        }
        return resultado.getTexto();
    }

    public void registrarFlotaOculta() {
        inicializarTablero();
        for (TipoBarco tipo : TipoBarco.values()) {
            barcos.add(new Barco(tipo.getNombre(), tipo.getLongitud()));
        }
    }

    public void marcarDisparo(int fila, int col, boolean impacto) {
        if (!posicionValida(fila, col)) {
            return;
        }
        Celda celda = celda(fila, col);
        celda.setDisparada(true);
        celda.setTipo(impacto ? TipoCelda.IMPACTO : TipoCelda.FALLO);
    }

    public void marcarHundido(String nombre) {
        Barco barco = buscarBarco(nombre);
        if (barco == null) {
            return;
        }
        while (!barco.estaHundido()) {
            barco.recibirImpacto();
        }
    }

    public void revelar(List<Posicion> posicionesReveladas) {
        if (posicionesReveladas == null) {
            return;
        }
        for (Posicion posicion : posicionesReveladas) {
            for (int i = 0; i < posicion.getLongitud(); i++) {
                int fila = posicion.getFila() + (posicion.isHorizontal() ? 0 : i);
                int columna = posicion.getColumna() + (posicion.isHorizontal() ? i : 0);
                if (posicionValida(fila, columna) && celda(fila, columna).getTipo() == TipoCelda.AGUA) {
                    celda(fila, columna).setTipo(TipoCelda.BARCO);
                }
            }
        }
    }

    public ArrayList<String> lineasTablero(boolean ocultarBarcos) {
        ArrayList<String> lineas = new ArrayList<>();
        StringBuilder encabezado = new StringBuilder(Colores.GRIS + "   ");
        for (int columna = 1; columna <= TAMANIO; columna++) {
            encabezado.append(String.format("%2d ", columna));
        }
        lineas.add(encabezado.append(Colores.RESET).toString());

        for (int fila = 0; fila < TAMANIO; fila++) {
            StringBuilder linea = new StringBuilder(Colores.GRIS + (char) ('A' + fila) + "  " + Colores.RESET);
            for (int columna = 0; columna < TAMANIO; columna++) {
                linea.append(" ").append(simbolo(celda(fila, columna), ocultarBarcos)).append(" ");
            }
            lineas.add(linea.toString());
        }
        return lineas;
    }

    public void mostrarTablero(boolean ocultarBarcos) {
        for (String linea : lineasTablero(ocultarBarcos)) {
            System.out.println(linea);
        }
    }

    public ArrayList<String> lineasBarcos() {
        ArrayList<String> lineas = new ArrayList<>();
        lineas.add(String.format("%s%-14s %8s %9s   %s%s", Colores.GRIS, "BARCO", "LONGITUD", "IMPACTOS", "ESTADO", Colores.RESET));
        for (Barco barco : barcos) {
            String estado = barco.estaHundido()
                    ? Colores.ROJO + "HUNDIDO" + Colores.RESET
                    : Colores.VERDE + "ACTIVO" + Colores.RESET;
            lineas.add(String.format("%-14s %8d %9d   %s", barco.getNombre(), barco.getLongitud(), barco.getImpactos(), estado));
        }
        return lineas;
    }

    public void mostrarBarcos() {
        for (String linea : lineasBarcos()) {
            System.out.println(linea);
        }
    }

    public boolean todosLosBarcosCaidos() {
        if (barcos.isEmpty()) {
            return false;
        }
        for (Barco barco : barcos) {
            if (!barco.estaHundido()) {
                return false;
            }
        }
        return true;
    }

    public boolean verificarVictoria() {
        if (!todosLosBarcosCaidos()) {
            return false;
        }
        System.out.println(Colores.VERDE + Colores.NEGRITA + "  VICTORIA: hundiste toda la flota enemiga." + Colores.RESET);
        return true;
    }

    public boolean verificarDerrota() {
        if (!todosLosBarcosCaidos()) {
            return false;
        }
        System.out.println(Colores.ROJO + Colores.NEGRITA + "  DERROTA: el rival hundió toda tu flota." + Colores.RESET);
        return true;
    }

    public int barcosHundidos() {
        int hundidos = 0;
        for (Barco barco : barcos) {
            if (barco.estaHundido()) {
                hundidos++;
            }
        }
        return hundidos;
    }

    public boolean flotaCompleta() {
        if (barcos.size() != TipoBarco.values().length) {
            return false;
        }
        for (TipoBarco tipo : TipoBarco.values()) {
            Barco barco = buscarBarco(tipo.getNombre());
            if (barco == null || barco.getLongitud() != tipo.getLongitud()) {
                return false;
            }
        }
        return true;
    }

    public Barco getUltimoBarcoImpactado() {
        return ultimoBarcoImpactado;
    }

    public ArrayList<Barco> getBarcos() {
        return barcos;
    }

    public ArrayList<Posicion> getPosiciones() {
        return new ArrayList<>(posiciones);
    }

    private String simbolo(Celda celda, boolean ocultarBarcos) {
        switch (celda.getTipo()) {
            case BARCO:
                return ocultarBarcos ? Colores.AZUL + "~" + Colores.RESET : Colores.VERDE + Colores.NEGRITA + "B" + Colores.RESET;
            case IMPACTO:
                return Colores.ROJO + Colores.NEGRITA + "X" + Colores.RESET;
            case FALLO:
                return Colores.AMARILLO + "O" + Colores.RESET;
            default:
                return Colores.AZUL + "~" + Colores.RESET;
        }
    }

    private Barco buscarBarco(String nombre) {
        for (Barco barco : barcos) {
            if (barco.getNombre().equalsIgnoreCase(nombre)) {
                return barco;
            }
        }
        return null;
    }

    private Celda celda(int fila, int columna) {
        return tablero.get(fila).get(columna);
    }

    private boolean posicionValida(int fila, int columna) {
        return fila >= 0 && fila < TAMANIO && columna >= 0 && columna < TAMANIO;
    }
}
