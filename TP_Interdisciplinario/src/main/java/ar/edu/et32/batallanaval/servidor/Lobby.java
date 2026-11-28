package ar.edu.et32.batallanaval.servidor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;

import ar.edu.et32.batallanaval.protocolo.Mensaje;
import ar.edu.et32.batallanaval.protocolo.TipoMensaje;

public class Lobby {

    private final HashMap<String, ManejadorCliente> conectados = new HashMap<>();
    private final LinkedHashMap<String, Sala> salas = new LinkedHashMap<>();
    private final Estadisticas estadisticas;
    private int contadorSalas;

    public Lobby(Estadisticas estadisticas) {
        this.estadisticas = estadisticas;
    }

    public synchronized boolean ingresar(ManejadorCliente jugador) {
        String clave = jugador.getNombre().toLowerCase(Locale.ROOT);
        if (conectados.containsKey(clave)) {
            return false;
        }
        conectados.put(clave, jugador);
        return true;
    }

    public synchronized void crearSala(ManejadorCliente jugador, String nombreSala) {
        purgarSalas();
        if (!estaLibre(jugador)) {
            return;
        }
        String nombre = nombreSala == null ? "" : nombreSala.trim();
        if (!nombre.matches("[A-Za-z0-9_-]{3,12}")) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "Nombre de sala inválido. Usá de 3 a 12 letras, números, - o _"));
            return;
        }
        if (salas.containsKey(clave(nombre))) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "Ya existe una sala llamada " + nombre));
            return;
        }
        abrirSala(jugador, nombre);
    }

    public synchronized void unirse(ManejadorCliente jugador, String nombreSala) {
        purgarSalas();
        if (!estaLibre(jugador)) {
            return;
        }
        Sala sala = salas.get(clave(nombreSala == null ? "" : nombreSala.trim()));
        if (sala == null) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "No existe la sala " + nombreSala));
            return;
        }
        if (!sala.estaEsperando()) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "La sala " + sala.getNombre() + " ya está completa"));
            return;
        }
        comenzar(sala, jugador);
    }

    public synchronized void partidaRapida(ManejadorCliente jugador) {
        purgarSalas();
        if (!estaLibre(jugador)) {
            return;
        }
        for (Sala sala : salas.values()) {
            if (sala.estaEsperando()) {
                comenzar(sala, jugador);
                return;
            }
        }
        String nombre;
        do {
            contadorSalas++;
            nombre = "sala-" + contadorSalas;
        } while (salas.containsKey(clave(nombre)));
        abrirSala(jugador, nombre);
    }

    public synchronized void cancelarSala(ManejadorCliente jugador) {
        Sala sala = jugador.getSala();
        if (sala == null || !sala.estaEsperando()) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "No estás esperando en ninguna sala"));
            return;
        }
        salas.remove(clave(sala.getNombre()));
        jugador.setSala(null);
        jugador.enviar(new Mensaje(TipoMensaje.INFO, "Saliste de la sala " + sala.getNombre()));
        LogServidor.evento(LogServidor.Evento.SALA, jugador.getNombre(), "Cerró la sala " + sala.getNombre());
    }

    public synchronized void listarSalas(ManejadorCliente jugador) {
        purgarSalas();
        StringBuilder sb = new StringBuilder("SALAS (" + salas.size() + ") - jugadores conectados: " + conectados.size() + "\n");
        sb.append(String.format("  %-12s %-16s %-16s %s%n", "SALA", "CREADOR", "RIVAL", "ESTADO"));
        if (salas.isEmpty()) {
            sb.append("  No hay salas abiertas. Creá una con 'crear <nombre>' o usá 'rapida'.");
        }
        for (Sala sala : salas.values()) {
            String rival = sala.getInvitado() == null ? "-" : sala.getInvitado().getNombre();
            sb.append(String.format("  %-12s %-16s %-16s %s%n", sala.getNombre(), sala.getCreador().getNombre(), rival, sala.getEstado()));
        }
        jugador.enviar(new Mensaje(TipoMensaje.SALAS, sb.toString().stripTrailing()));
    }

    public synchronized void desconectar(ManejadorCliente jugador) {
        if (jugador.getNombre() == null) {
            return;
        }
        if (conectados.get(clave(jugador.getNombre())) == jugador) {
            conectados.remove(clave(jugador.getNombre()));
        }
        Partida partida = jugador.getPartida();
        Sala sala = jugador.getSala();
        if (partida != null) {
            partida.abandonar(jugador, jugador.getNombre() + " abandonó la partida");
        } else if (sala != null && sala.estaEsperando()) {
            salas.remove(clave(sala.getNombre()));
            LogServidor.evento(LogServidor.Evento.SALA, jugador.getNombre(), "Sala " + sala.getNombre() + " eliminada por desconexión");
        }
        purgarSalas();
    }

    public synchronized int cantidadConectados() {
        return conectados.size();
    }

    private void abrirSala(ManejadorCliente jugador, String nombre) {
        Sala sala = new Sala(nombre, jugador);
        salas.put(clave(nombre), sala);
        jugador.setSala(sala);
        jugador.enviar(new Mensaje(TipoMensaje.ESPERANDO_RIVAL, nombre));
        LogServidor.evento(LogServidor.Evento.SALA, jugador.getNombre(), "Creó la sala " + nombre + " y espera rival");
    }

    private void comenzar(Sala sala, ManejadorCliente invitado) {
        sala.setInvitado(invitado);
        invitado.setSala(sala);
        Partida partida = new Partida(sala.getNombre(), sala.getCreador(), invitado, estadisticas);
        sala.setPartida(partida);
        LogServidor.evento(LogServidor.Evento.SALA, invitado.getNombre(), "Se unió a " + sala.getNombre());
        partida.iniciar();
    }

    private boolean estaLibre(ManejadorCliente jugador) {
        if (jugador.getPartida() != null) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "Ya estás en una partida"));
            return false;
        }
        if (jugador.getSala() != null) {
            jugador.enviar(new Mensaje(TipoMensaje.ERROR, "Ya estás esperando en la sala " + jugador.getSala().getNombre()
                    + ". Usá 'cancelar' para salir"));
            return false;
        }
        return true;
    }

    private void purgarSalas() {
        ArrayList<String> terminadas = new ArrayList<>();
        for (Sala sala : salas.values()) {
            if (sala.estaTerminada()) {
                terminadas.add(clave(sala.getNombre()));
            }
        }
        for (String clave : terminadas) {
            salas.remove(clave);
        }
    }

    private static String clave(String nombre) {
        return nombre.toLowerCase(Locale.ROOT);
    }
}
