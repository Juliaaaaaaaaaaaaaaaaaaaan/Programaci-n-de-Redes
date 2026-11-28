package ar.edu.et32.batallanaval.modelo;

public enum TipoBarco {

    PORTAAVIONES("Portaaviones", 5),
    ACORAZADO("Acorazado", 4),
    CRUCERO("Crucero", 3),
    SUBMARINO("Submarino", 3),
    DESTRUCTOR("Destructor", 2);

    private final String nombre;
    private final int longitud;

    TipoBarco(String nombre, int longitud) {
        this.nombre = nombre;
        this.longitud = longitud;
    }

    public String getNombre() {
        return nombre;
    }

    public int getLongitud() {
        return longitud;
    }

    public static int casillasTotales() {
        int total = 0;
        for (TipoBarco tipo : values()) {
            total += tipo.longitud;
        }
        return total;
    }
}
