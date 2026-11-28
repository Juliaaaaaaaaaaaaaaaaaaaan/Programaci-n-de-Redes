package ar.edu.et32.batallanaval.servidor;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Locale;

public class RegistroJugadores {

    public enum Resultado {
        REGISTRADO,
        VALIDO,
        CLAVE_INCORRECTA
    }

    private final File archivo;
    private final HashMap<String, String> claves = new HashMap<>();

    public RegistroJugadores(File carpetaDatos) {
        this.archivo = new File(carpetaDatos, "jugadores.txt");
        cargar();
    }

    public synchronized Resultado validar(String nombre, String clave) {
        String clavePrincipal = nombre.toLowerCase(Locale.ROOT);
        String hash = hash(clavePrincipal, clave);
        String guardado = claves.get(clavePrincipal);

        if (guardado == null) {
            claves.put(clavePrincipal, hash);
            guardar(clavePrincipal, hash);
            return Resultado.REGISTRADO;
        }
        return guardado.equals(hash) ? Resultado.VALIDO : Resultado.CLAVE_INCORRECTA;
    }

    public synchronized int cantidad() {
        return claves.size();
    }

    private void cargar() {
        if (!archivo.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(archivo, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                String[] partes = linea.split(";");
                if (partes.length == 2) {
                    claves.put(partes[0], partes[1]);
                }
            }
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudo leer " + archivo.getPath() + ": " + e.getMessage());
        }
    }

    private void guardar(String nombre, String hash) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(archivo, StandardCharsets.UTF_8, true))) {
            pw.println(nombre + ";" + hash);
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudo guardar el jugador: " + e.getMessage());
        }
    }

    private static String hash(String nombre, String clave) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((nombre + ":" + clave).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
