package ar.edu.et32.batallanaval.servidor;

public class EstadisticaJugador {

    private final String nombre;
    private int jugadas;
    private int ganadas;
    private int perdidas;
    private int disparos;
    private int aciertos;

    public EstadisticaJugador(String nombre) {
        this.nombre = nombre;
    }

    public static EstadisticaJugador desdeLinea(String linea) {
        String[] partes = linea.split(";");
        if (partes.length != 6) {
            return null;
        }
        try {
            EstadisticaJugador estadistica = new EstadisticaJugador(partes[0]);
            estadistica.jugadas = Integer.parseInt(partes[1]);
            estadistica.ganadas = Integer.parseInt(partes[2]);
            estadistica.perdidas = Integer.parseInt(partes[3]);
            estadistica.disparos = Integer.parseInt(partes[4]);
            estadistica.aciertos = Integer.parseInt(partes[5]);
            return estadistica;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void registrar(boolean gano, int disparosPartida, int aciertosPartida) {
        jugadas++;
        if (gano) {
            ganadas++;
        } else {
            perdidas++;
        }
        disparos += disparosPartida;
        aciertos += aciertosPartida;
    }

    public String aLinea() {
        return nombre + ";" + jugadas + ";" + ganadas + ";" + perdidas + ";" + disparos + ";" + aciertos;
    }

    public double getPunteria() {
        return disparos == 0 ? 0 : aciertos * 100.0 / disparos;
    }

    public String getNombre() {
        return nombre;
    }

    public int getJugadas() {
        return jugadas;
    }

    public int getGanadas() {
        return ganadas;
    }

    public int getPerdidas() {
        return perdidas;
    }
}
