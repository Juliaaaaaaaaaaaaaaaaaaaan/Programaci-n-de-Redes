package ar.edu.et32.batallanaval.servidor;

import java.io.File;
import java.io.IOException;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;

public class Servidor {

    private final int puerto;
    private final File carpetaDatos;
    private int contadorConexiones;

    public Servidor(int puerto, File carpetaDatos) {
        this.puerto = puerto;
        this.carpetaDatos = carpetaDatos;
    }

    public void iniciar() {
        Thread.currentThread().setName("principal");
        LogServidor.encabezado("BATALLA NAVAL - SERVIDOR MULTIJUGADOR");

        if (!carpetaDatos.exists() && !carpetaDatos.mkdirs()) {
            LogServidor.evento(LogServidor.Evento.ERROR, "archivo", "No se pudo crear " + carpetaDatos.getAbsolutePath());
            return;
        }

        RegistroJugadores registro = new RegistroJugadores(carpetaDatos);
        Estadisticas estadisticas = new Estadisticas(carpetaDatos);
        Lobby lobby = new Lobby(estadisticas);

        try (ServerSocket server = new ServerSocket(puerto)) {
            LogServidor.evento(LogServidor.Evento.SISTEMA, "0.0.0.0:" + puerto, "Servidor escuchando conexiones");
            LogServidor.evento(LogServidor.Evento.SISTEMA, "datos", carpetaDatos.getAbsolutePath() + " - " + registro.cantidad()
                    + " jugadores registrados");

            while (true) {
                try {
                    Socket socket = server.accept();
                    contadorConexiones++;
                    Thread hilo = new Thread(new ManejadorCliente(socket, lobby, registro, estadisticas), "conexion-" + contadorConexiones);
                    hilo.start();
                } catch (IOException e) {
                    LogServidor.evento(LogServidor.Evento.ERROR, "accept", "No se pudo aceptar la conexión: " + e.getMessage());
                }
            }
        } catch (BindException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "puerto " + puerto, "El puerto ya está en uso");
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, "puerto " + puerto, "No se pudo iniciar el servidor: " + e.getMessage());
        }
    }
}
