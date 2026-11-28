package ar.edu.et32.batallanaval.cliente;

import java.io.BufferedReader;
import java.io.Console;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ar.edu.et32.batallanaval.modelo.Coordenada;
import ar.edu.et32.batallanaval.modelo.Tablero;
import ar.edu.et32.batallanaval.modelo.TipoBarco;
import ar.edu.et32.batallanaval.protocolo.Mensaje;
import ar.edu.et32.batallanaval.protocolo.TipoMensaje;

public class ClienteBatalla {

    private static final int PUERTO_DEFECTO = 5000;
    private static final int TIEMPO_CONEXION_MS = 5000;
    private static final int MAXIMO_INTENTOS_LOGIN = 3;
    private static final Pattern PATRON_BARCO = Pattern.compile("^([A-Ja-j]\\s*(?:10|[1-9]))\\s*([HhVv])$");

    private final BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
    private final Random random = new Random();
    private ObjectOutputStream salida;
    private EstadoJuego estado;

    public void iniciar() {
        Pantalla.titulo();
        String servidor = "";
        try {
            String ip = leerConDefecto("IP del servidor", "127.0.0.1");
            int puerto = leerPuerto();
            servidor = ip + ":" + puerto;

            try (Socket socket = new Socket()) {
                Pantalla.info("Conectando a " + servidor + "...");
                socket.connect(new InetSocketAddress(ip, puerto), TIEMPO_CONEXION_MS);
                Pantalla.ok("Conectado a " + servidor + " desde el puerto local " + socket.getLocalPort());

                try (ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream())) {
                    out.flush();
                    salida = out;
                    try (ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {
                        if (iniciarSesion(in)) {
                            Thread receptor = new Thread(new ReceptorServidor(in, estado), "receptor");
                            receptor.setDaemon(true);
                            receptor.start();
                            Pantalla.ayuda(Fase.LOBBY);
                            Pantalla.prompt(estado);
                            bucleComandos();
                        }
                    }
                }
            }
        } catch (UnknownHostException e) {
            Pantalla.error("No se reconoce la dirección " + e.getMessage());
        } catch (ConnectException e) {
            Pantalla.error("Conexión rechazada en " + servidor + ". ¿El servidor está iniciado?");
        } catch (SocketTimeoutException e) {
            Pantalla.error("Tiempo de espera agotado al conectar con " + servidor);
        } catch (NoRouteToHostException e) {
            Pantalla.error("Sin ruta a " + servidor + ". Revisá la red o el firewall");
        } catch (EOFException e) {
            Pantalla.error("El servidor cerró la conexión");
        } catch (SocketException e) {
            Pantalla.error("Conexión interrumpida: " + e.getMessage());
        } catch (ClassNotFoundException e) {
            Pantalla.error("Respuesta desconocida del servidor: " + e.getMessage());
        } catch (IOException e) {
            Pantalla.error("Error de entrada/salida: " + e.getMessage());
        }
        Pantalla.info("Streams y socket cerrados. Hasta la próxima");
    }

    private boolean iniciarSesion(ObjectInputStream in) throws IOException, ClassNotFoundException {
        Pantalla.seccion("INICIO DE SESIÓN");
        Pantalla.info("Si el nombre no existe se crea la cuenta con esa clave");
        for (int intento = 1; intento <= MAXIMO_INTENTOS_LOGIN; intento++) {
            String nombre = leer("Nombre de jugador: ").trim();
            String clave = leerClave();
            enviar(Mensaje.login(nombre, clave));

            Mensaje respuesta = (Mensaje) in.readObject();
            if (respuesta.getTipo() == TipoMensaje.LOGIN_OK) {
                estado = new EstadoJuego(nombre);
                Pantalla.ok(respuesta.getTexto());
                return true;
            }
            Pantalla.error(respuesta.getTexto());
        }
        return false;
    }

    private void bucleComandos() throws IOException {
        while (estado.getFase() != Fase.CERRADO) {
            String linea = teclado.readLine();
            if (linea == null) {
                linea = "salir";
            }
            linea = linea.trim();
            if (estado.getFase() == Fase.CERRADO) {
                break;
            }
            if (linea.isEmpty()) {
                Pantalla.prompt(estado);
                continue;
            }
            if (!procesar(linea)) {
                Pantalla.prompt(estado);
            }
        }
    }

    private boolean procesar(String linea) throws IOException {
        String minuscula = linea.toLowerCase(Locale.ROOT);
        String comando = minuscula.split("\\s+")[0];
        String argumento = linea.length() > comando.length() ? linea.substring(comando.length()).trim() : "";
        Fase fase = estado.getFase();

        switch (comando) {
            case "salir":
                estado.setFase(Fase.CERRADO);
                enviar(new Mensaje(TipoMensaje.DESCONECTAR));
                return true;
            case "ayuda":
                Pantalla.ayuda(fase);
                return false;
            case "stats":
                enviar(new Mensaje(TipoMensaje.ESTADISTICAS));
                return true;
            case "salas":
                enviar(new Mensaje(TipoMensaje.LISTAR_SALAS));
                return true;
            case "chat":
                if (!fase.enPartida()) {
                    Pantalla.error("El chat está disponible durante una partida");
                    return false;
                }
                if (argumento.isEmpty()) {
                    Pantalla.error("Escribí el mensaje: chat <mensaje>");
                    return false;
                }
                enviar(new Mensaje(TipoMensaje.CHAT, argumento));
                Pantalla.chat("Vos", argumento, true);
                return false;
            case "rendirse":
                if (!fase.enPartida()) {
                    Pantalla.error("No estás en una partida");
                    return false;
                }
                enviar(new Mensaje(TipoMensaje.RENDIRSE));
                return true;
            default:
                break;
        }

        switch (fase) {
            case LOBBY:
                return procesarLobby(comando, argumento);
            case EN_SALA:
                if (comando.equals("cancelar")) {
                    estado.setFase(Fase.LOBBY);
                    enviar(new Mensaje(TipoMensaje.CANCELAR_SALA));
                    return true;
                }
                Pantalla.aviso("Esperando rival. Usá 'cancelar' para salir de la sala o 'ayuda'");
                return false;
            case COLOCANDO:
                return procesarColocacion(comando);
            case ESPERANDO_RIVAL:
                Pantalla.aviso("Tu flota ya está confirmada. Esperando al rival");
                return false;
            case JUGANDO:
                return procesarJuego(comando, linea);
            default:
                return false;
        }
    }

    private boolean procesarLobby(String comando, String argumento) throws IOException {
        switch (comando) {
            case "rapida":
                enviar(new Mensaje(TipoMensaje.PARTIDA_RAPIDA));
                return true;
            case "crear":
                if (argumento.isEmpty()) {
                    Pantalla.error("Indicá el nombre: crear <sala>");
                    return false;
                }
                enviar(new Mensaje(TipoMensaje.CREAR_SALA, argumento));
                return true;
            case "unirse":
                if (argumento.isEmpty()) {
                    Pantalla.error("Indicá la sala: unirse <sala>");
                    return false;
                }
                enviar(new Mensaje(TipoMensaje.UNIRSE_SALA, argumento));
                return true;
            default:
                Pantalla.error("Comando desconocido. Escribí 'ayuda'");
                return false;
        }
    }

    private boolean procesarColocacion(String comando) throws IOException {
        Tablero tablero;
        if (comando.equals("auto")) {
            tablero = new Tablero();
            tablero.colocarFlotaAleatoria(random);
        } else if (comando.equals("manual")) {
            tablero = colocarManual();
            if (tablero == null) {
                return false;
            }
        } else {
            Pantalla.error("Escribí 'auto' o 'manual' para posicionar tu flota");
            return false;
        }

        Pantalla.tablero("TU FLOTA", tablero);
        String respuesta = leer("¿Confirmar esta flota? (s/n): ").trim().toLowerCase(Locale.ROOT);
        if (estado.getFase() != Fase.COLOCANDO) {
            Pantalla.aviso("La colocación se canceló porque la partida terminó");
            return false;
        }
        if (!respuesta.startsWith("s")) {
            Pantalla.info("Flota descartada. Escribí 'auto' o 'manual'");
            return false;
        }
        estado.confirmarFlota(tablero);
        enviar(Mensaje.posiciones(tablero.getPosiciones()));
        return true;
    }

    private Tablero colocarManual() throws IOException {
        Tablero tablero = new Tablero();
        Pantalla.info("Formato: coordenada inicial y orientación. H = horizontal hacia la derecha, V = vertical hacia abajo");
        for (TipoBarco tipo : TipoBarco.values()) {
            boolean colocado = false;
            while (!colocado) {
                Pantalla.tablero("TU FLOTA", tablero);
                String linea = leer(String.format("%s (%d casillas) [ej: A1 H, 'cancelar' para volver]: ", tipo.getNombre(),
                        tipo.getLongitud())).trim();
                if (estado.getFase() != Fase.COLOCANDO) {
                    Pantalla.aviso("La colocación se canceló porque la partida terminó");
                    return null;
                }
                if (linea.equalsIgnoreCase("cancelar")) {
                    Pantalla.info("Colocación cancelada. Escribí 'auto' o 'manual'");
                    return null;
                }

                Matcher matcher = PATRON_BARCO.matcher(linea);
                if (!matcher.matches()) {
                    Pantalla.error("Formato inválido. Ejemplos: A1 H, C5 V, J1 H");
                    continue;
                }
                Coordenada inicio = Coordenada.parsear(matcher.group(1));
                boolean horizontal = matcher.group(2).equalsIgnoreCase("H");
                colocado = tablero.colocarBarco(tipo.getNombre(), inicio.getFila(), inicio.getColumna(), tipo.getLongitud(), horizontal);
                if (!colocado) {
                    Pantalla.error("El " + tipo.getNombre() + " no entra en " + inicio + " o se superpone con otro barco");
                }
            }
        }
        return tablero;
    }

    private boolean procesarJuego(String comando, String linea) throws IOException {
        if (comando.equals("tableros")) {
            Pantalla.tableros(estado, false);
            return false;
        }
        if (comando.equals("flota")) {
            Pantalla.tableros(estado, true);
            return false;
        }

        Coordenada coordenada = Coordenada.parsear(linea);
        if (coordenada == null) {
            Pantalla.error("Coordenada inválida. Usá una letra A-J y un número 1-10 (ej: B7)");
            return false;
        }
        if (!estado.isMiTurno()) {
            Pantalla.aviso("No es tu turno. Esperá el disparo de " + estado.getRival());
            return false;
        }
        enviar(Mensaje.disparo(coordenada.getFila(), coordenada.getColumna()));
        return true;
    }

    private void enviar(Mensaje mensaje) throws IOException {
        synchronized (this) {
            salida.writeObject(mensaje);
            salida.reset();
            salida.flush();
        }
    }

    private String leerClave() throws IOException {
        Console consola = System.console();
        if (consola != null) {
            char[] clave = consola.readPassword("%s", "Clave: ");
            return clave == null ? "" : new String(clave);
        }
        return leer("Clave: ");
    }

    private String leer(String texto) throws IOException {
        Pantalla.pregunta(texto);
        String linea = teclado.readLine();
        return linea == null ? "" : linea;
    }

    private String leerConDefecto(String texto, String defecto) throws IOException {
        String linea = leer(texto + " [" + defecto + "]: ").trim();
        return linea.isEmpty() ? defecto : linea;
    }

    private int leerPuerto() throws IOException {
        while (true) {
            String linea = leerConDefecto("Puerto", String.valueOf(PUERTO_DEFECTO));
            try {
                int puerto = Integer.parseInt(linea);
                if (puerto > 0 && puerto <= 65535) {
                    return puerto;
                }
            } catch (NumberFormatException ignorada) {
            }
            Pantalla.error("Puerto inválido. Debe ser un número entre 1 y 65535");
        }
    }
}
