package ar.edu.et32.batallanaval.servidor;

import java.io.File;

public class MainServidor {

    private static final int PUERTO_DEFECTO = 5000;

    public static void main(String[] args) {
        int puerto = PUERTO_DEFECTO;
        String valor = args.length > 0 ? args[0] : System.getenv("PUERTO");
        if (valor != null && !valor.isBlank()) {
            try {
                puerto = Integer.parseInt(valor.trim());
            } catch (NumberFormatException e) {
                System.out.println("Puerto inválido: " + valor + ". Se usa " + PUERTO_DEFECTO);
            }
        }

        String datos = System.getenv("BATALLA_DATOS");
        File carpetaDatos = new File(datos == null || datos.isBlank() ? "datos" : datos);

        new Servidor(puerto, carpetaDatos).iniciar();
    }
}
