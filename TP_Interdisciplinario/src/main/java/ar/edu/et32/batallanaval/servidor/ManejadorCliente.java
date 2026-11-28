package ar.edu.et32.batallanaval.servidor;

import java.io.EOFException;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;

import ar.edu.et32.batallanaval.protocolo.Mensaje;
import ar.edu.et32.batallanaval.protocolo.TipoMensaje;

public class ManejadorCliente implements Runnable {

    private static final int MAXIMO_INTENTOS_LOGIN = 3;
    private static final int TIEMPO_INACTIVIDAD_MS = 15 * 60 * 1000;

    private final Socket socket;
    private final Lobby lobby;
    private final RegistroJugadores registro;
    private final Estadisticas estadisticas;
    private final String origen;
    private ObjectOutputStream salida;
    private volatile String nombre;
    private volatile Sala sala;
    private volatile Partida partida;

    public ManejadorCliente(Socket socket, Lobby lobby, RegistroJugadores registro, Estadisticas estadisticas) {
        this.socket = socket;
        this.lobby = lobby;
        this.registro = registro;
        this.estadisticas = estadisticas;
        this.origen = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
    }

    @Override
    public void run() {
        LogServidor.evento(LogServidor.Evento.CONEXION, origen, "Nueva conexión aceptada");
        try (Socket s = socket;
             ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream())) {
            out.flush();
            salida = out;
            try (ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {
                s.setSoTimeout(TIEMPO_INACTIVIDAD_MS);
                if (autenticar(in)) {
                    atender(in);
                }
            }
        } catch (EOFException e) {
            LogServidor.evento(LogServidor.Evento.DESCONEXION, identificacion(), "El cliente cerró la conexión");
        } catch (SocketTimeoutException e) {
            LogServidor.evento(LogServidor.Evento.DESCONEXION, identificacion(), "Desconectado por inactividad");
        } catch (SocketException e) {
            LogServidor.evento(LogServidor.Evento.DESCONEXION, identificacion(), "Conexión interrumpida: " + e.getMessage());
        } catch (InvalidClassException | ClassNotFoundException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, identificacion(), "Mensaje con formato desconocido: " + e.getMessage());
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, identificacion(), "Error de E/S: " + e.getMessage());
        } finally {
            lobby.desconectar(this);
            LogServidor.evento(LogServidor.Evento.DESCONEXION, identificacion(), "Streams y socket cerrados. Conectados: "
                    + lobby.cantidadConectados());
        }
    }

    private boolean autenticar(ObjectInputStream in) throws IOException, ClassNotFoundException {
        for (int intento = 1; intento <= MAXIMO_INTENTOS_LOGIN; intento++) {
            Mensaje mensaje = leer(in);
            if (mensaje.getTipo() != TipoMensaje.LOGIN) {
                enviar(new Mensaje(TipoMensaje.LOGIN_ERROR, "Primero tenés que iniciar sesión"));
                continue;
            }

            String candidato = mensaje.getJugador() == null ? "" : mensaje.getJugador().trim();
            String clave = mensaje.getExtra() == null ? "" : mensaje.getExtra();
            if (!candidato.matches("[A-Za-z0-9_]{3,15}") || clave.length() < 3) {
                enviar(new Mensaje(TipoMensaje.LOGIN_ERROR, "Nombre de 3 a 15 letras o números y clave de al menos 3 caracteres"));
                continue;
            }

            RegistroJugadores.Resultado resultado = registro.validar(candidato, clave);
            if (resultado == RegistroJugadores.Resultado.CLAVE_INCORRECTA) {
                LogServidor.evento(LogServidor.Evento.ERROR, origen, "Clave incorrecta para " + candidato + " (" + intento + "/"
                        + MAXIMO_INTENTOS_LOGIN + ")");
                enviar(new Mensaje(TipoMensaje.LOGIN_ERROR, "Clave incorrecta. Intentos restantes: " + (MAXIMO_INTENTOS_LOGIN - intento)));
                continue;
            }

            nombre = candidato;
            if (!lobby.ingresar(this)) {
                nombre = null;
                enviar(new Mensaje(TipoMensaje.LOGIN_ERROR, "El jugador " + candidato + " ya está conectado"));
                continue;
            }

            Thread.currentThread().setName("hilo-" + nombre);
            String bienvenida = resultado == RegistroJugadores.Resultado.REGISTRADO
                    ? "Cuenta creada. Bienvenido/a " + nombre
                    : "Bienvenido/a de nuevo " + nombre;
            LogServidor.evento(LogServidor.Evento.LOGIN, identificacion(), bienvenida.replace("Bienvenido/a", "Ingresó")
                    + ". Conectados: " + lobby.cantidadConectados());
            Mensaje ok = new Mensaje(TipoMensaje.LOGIN_OK, bienvenida);
            enviar(ok);
            return true;
        }
        enviar(new Mensaje(TipoMensaje.LOGIN_ERROR, "Se superó el máximo de intentos. Conexión cerrada"));
        return false;
    }

    private void atender(ObjectInputStream in) throws IOException, ClassNotFoundException {
        boolean activo = true;
        while (activo) {
            Mensaje mensaje = leer(in);
            Partida actual = partida;

            switch (mensaje.getTipo()) {
                case LISTAR_SALAS:
                    lobby.listarSalas(this);
                    break;
                case CREAR_SALA:
                    lobby.crearSala(this, mensaje.getTexto());
                    break;
                case UNIRSE_SALA:
                    lobby.unirse(this, mensaje.getTexto());
                    break;
                case PARTIDA_RAPIDA:
                    lobby.partidaRapida(this);
                    break;
                case CANCELAR_SALA:
                    lobby.cancelarSala(this);
                    break;
                case POSICIONES:
                    if (requierePartida(actual)) {
                        actual.recibirPosiciones(this, mensaje.getPosiciones());
                    }
                    break;
                case DISPARO:
                    if (requierePartida(actual)) {
                        actual.disparar(this, mensaje.getFila(), mensaje.getColumna());
                    }
                    break;
                case CHAT:
                    if (requierePartida(actual)) {
                        actual.chat(this, recortarChat(mensaje.getTexto()));
                    }
                    break;
                case RENDIRSE:
                    if (requierePartida(actual)) {
                        LogServidor.evento(LogServidor.Evento.PARTIDA, nombre, "Se rindió en " + actual.getSala());
                        actual.abandonar(this, nombre + " se rindió");
                    }
                    break;
                case ESTADISTICAS:
                    enviar(new Mensaje(TipoMensaje.INFO, estadisticas.reporte()));
                    break;
                case DESCONECTAR:
                    LogServidor.evento(LogServidor.Evento.DESCONEXION, identificacion(), "Salió del juego");
                    activo = false;
                    break;
                default:
                    enviar(new Mensaje(TipoMensaje.ERROR, "Mensaje no esperado: " + mensaje.getTipo()));
            }
        }
    }

    private Mensaje leer(ObjectInputStream in) throws IOException, ClassNotFoundException {
        Object objeto = in.readObject();
        if (!(objeto instanceof Mensaje)) {
            throw new IOException("Se recibió un objeto que no es Mensaje");
        }
        return (Mensaje) objeto;
    }

    private boolean requierePartida(Partida actual) {
        if (actual == null) {
            enviar(new Mensaje(TipoMensaje.ERROR, "No estás en una partida"));
            return false;
        }
        return true;
    }

    private String recortarChat(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        return limpio.length() > 200 ? limpio.substring(0, 200) : limpio;
    }

    public synchronized boolean enviar(Mensaje mensaje) {
        if (salida == null || socket.isClosed()) {
            return false;
        }
        try {
            salida.writeObject(mensaje);
            salida.reset();
            salida.flush();
            return true;
        } catch (IOException e) {
            LogServidor.evento(LogServidor.Evento.ERROR, identificacion(), "No se pudo enviar " + mensaje.getTipo() + ": " + e.getMessage());
            return false;
        }
    }

    public void salirDePartida() {
        partida = null;
        sala = null;
    }

    private String identificacion() {
        return nombre == null ? origen : nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public Sala getSala() {
        return sala;
    }

    public void setSala(Sala sala) {
        this.sala = sala;
    }

    public Partida getPartida() {
        return partida;
    }

    public void setPartida(Partida partida) {
        this.partida = partida;
    }
}
