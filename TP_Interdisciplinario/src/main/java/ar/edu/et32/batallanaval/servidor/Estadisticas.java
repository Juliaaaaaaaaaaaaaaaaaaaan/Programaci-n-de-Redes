package ar.edu.et32.batallanaval.servidor;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class Estadisticas {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int ULTIMAS_PARTIDAS = 5;

    private final File archivoEstadisticas;
    private final File archivoHistorial;
    private final HashMap<String, EstadisticaJugador> jugadores = new HashMap<>();

    public Estadisticas(File carpetaDatos) {
        this.archivoEstadisticas = new File(carpetaDatos, "estadisticas.txt");
        this.archivoHistorial = new File(carpetaDatos, "historial_partidas.txt");
        cargar();
    }

    public synchronized void registrarPartida(ResumenPartida resumen) {
        obtener(resumen.getGanador()).registrar(true, resumen.getDisparosGanador(), resumen.getAciertosGanador());
        obtener(resumen.getPerdedor()).registrar(false, resumen.getDisparosPerdedor(), resumen.getAciertosPerdedor());
        guardarEstadisticas();

        try (PrintWriter pw = new PrintWriter(new FileWriter(archivoHistorial, StandardCharsets.UTF_8, true))) {
            pw.println(LocalDateTime.now().format(FECHA) + " | " + resumen.aLineaHistorial());
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudo escribir el historial: " + e.getMessage());
        }
    }

    public synchronized String reporte() {
        ArrayList<EstadisticaJugador> ranking = new ArrayList<>(jugadores.values());
        ranking.sort((a, b) -> b.getGanadas() != a.getGanadas()
                ? Integer.compare(b.getGanadas(), a.getGanadas())
                : Double.compare(b.getPunteria(), a.getPunteria()));

        StringBuilder sb = new StringBuilder("RANKING DE JUGADORES\n");
        sb.append(String.format("  %-3s %-16s %7s %8s %9s %9s%n", "#", "JUGADOR", "JUGADAS", "GANADAS", "PERDIDAS", "PUNTERIA"));
        if (ranking.isEmpty()) {
            sb.append("  Todavía no se jugaron partidas.\n");
        }
        for (int i = 0; i < ranking.size(); i++) {
            EstadisticaJugador e = ranking.get(i);
            sb.append(String.format("  %-3d %-16s %7d %8d %9d %8.1f%%%n", i + 1, e.getNombre(), e.getJugadas(), e.getGanadas(),
                    e.getPerdidas(), e.getPunteria()));
        }

        sb.append("ÚLTIMAS PARTIDAS\n");
        ArrayList<String> ultimas = ultimasPartidas();
        if (ultimas.isEmpty()) {
            sb.append("  Sin partidas registradas.");
        }
        for (String linea : ultimas) {
            sb.append("  ").append(linea).append("\n");
        }
        return sb.toString().stripTrailing();
    }

    private EstadisticaJugador obtener(String nombre) {
        String clave = nombre.toLowerCase(Locale.ROOT);
        EstadisticaJugador estadistica = jugadores.get(clave);
        if (estadistica == null) {
            estadistica = new EstadisticaJugador(nombre);
            jugadores.put(clave, estadistica);
        }
        return estadistica;
    }

    private ArrayList<String> ultimasPartidas() {
        ArrayList<String> lineas = new ArrayList<>();
        if (!archivoHistorial.exists()) {
            return lineas;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(archivoHistorial, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                lineas.add(linea);
                if (lineas.size() > ULTIMAS_PARTIDAS) {
                    lineas.remove(0);
                }
            }
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudo leer el historial: " + e.getMessage());
        }
        return lineas;
    }

    private void cargar() {
        if (!archivoEstadisticas.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(archivoEstadisticas, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                EstadisticaJugador estadistica = EstadisticaJugador.desdeLinea(linea);
                if (estadistica != null) {
                    jugadores.put(estadistica.getNombre().toLowerCase(Locale.ROOT), estadistica);
                }
            }
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudieron leer las estadísticas: " + e.getMessage());
        }
    }

    private void guardarEstadisticas() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(archivoEstadisticas, StandardCharsets.UTF_8, false))) {
            for (EstadisticaJugador estadistica : jugadores.values()) {
                pw.println(estadistica.aLinea());
            }
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudieron guardar las estadísticas: " + e.getMessage());
        }
    }
}
