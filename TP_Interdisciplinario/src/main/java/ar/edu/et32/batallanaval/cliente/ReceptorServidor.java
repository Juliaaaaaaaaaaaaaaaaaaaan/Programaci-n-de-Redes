package ar.edu.et32.batallanaval.cliente;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.net.SocketException;

import ar.edu.et32.batallanaval.modelo.Coordenada;
import ar.edu.et32.batallanaval.protocolo.Mensaje;

public class ReceptorServidor implements Runnable {

    private final ObjectInputStream entrada;
    private final EstadoJuego estado;

    public ReceptorServidor(ObjectInputStream entrada, EstadoJuego estado) {
        this.entrada = entrada;
        this.estado = estado;
    }

    @Override
    public void run() {
        try {
            while (estado.getFase() != Fase.CERRADO) {
                Object objeto = entrada.readObject();
                if (objeto instanceof Mensaje) {
                    procesar((Mensaje) objeto);
                    Pantalla.prompt(estado);
                }
            }
        } catch (EOFException | SocketException e) {
            cerrarPorError("El servidor cerró la conexión");
        } catch (ClassNotFoundException e) {
            cerrarPorError("Se recibió un mensaje desconocido: " + e.getMessage());
        } catch (IOException e) {
            cerrarPorError("Error de comunicación: " + e.getMessage());
        }
    }

    private void procesar(Mensaje mensaje) {
        switch (mensaje.getTipo()) {
            case INFO:
            case SALAS:
                Pantalla.info(mensaje.getTexto());
                break;
            case ERROR:
                Pantalla.error(mensaje.getTexto());
                break;
            case ESPERANDO_RIVAL:
                estado.setFase(Fase.EN_SALA);
                Pantalla.ok("Sala " + mensaje.getTexto() + " creada. Esperando rival... ('cancelar' para salir)");
                break;
            case PARTIDA_ENCONTRADA:
                estado.nuevaPartida(mensaje.getTexto(), mensaje.getJugador());
                Pantalla.seccion("PARTIDA EN " + mensaje.getTexto().toUpperCase() + ": " + estado.getJugador() + " vs " + mensaje.getJugador());
                Pantalla.ok("Rival encontrado. Posicioná tu flota: escribí 'auto' o 'manual'");
                break;
            case POSICIONES_OK:
                Pantalla.ok(mensaje.getTexto());
                break;
            case POSICIONES_RECHAZADAS:
                estado.setFase(Fase.COLOCANDO);
                Pantalla.error(mensaje.getTexto() + ". Volvé a posicionar con 'auto' o 'manual'");
                break;
            case INICIO_PARTIDA:
                estado.setFase(Fase.JUGANDO);
                Pantalla.seccion("BATALLA");
                Pantalla.ok(mensaje.getTexto());
                break;
            case TURNO:
                estado.setMiTurno(mensaje.isBandera());
                Pantalla.tableros(estado, false);
                if (mensaje.isBandera()) {
                    Pantalla.ok("Es tu turno. Ingresá una coordenada (ej: B7)");
                } else {
                    Pantalla.aviso("Turno de " + mensaje.getJugador() + ". Esperá su disparo");
                }
                break;
            case RESULTADO_DISPARO:
                estado.registrarDisparoPropio(mensaje.getFila(), mensaje.getColumna(), mensaje.getResultado(), mensaje.getExtra());
                Pantalla.disparo("Vos", Coordenada.texto(mensaje.getFila(), mensaje.getColumna()),
                        textoResultado(mensaje), mensaje.getResultado().esAcierto());
                break;
            case DISPARO_RECIBIDO:
                estado.registrarDisparoRival(mensaje.getFila(), mensaje.getColumna());
                Pantalla.disparo(mensaje.getJugador(), Coordenada.texto(mensaje.getFila(), mensaje.getColumna()),
                        textoResultado(mensaje), mensaje.getResultado().esAcierto());
                break;
            case CHAT:
                Pantalla.chat(mensaje.getJugador(), mensaje.getTexto(), false);
                break;
            case FIN_PARTIDA:
                boolean gane = mensaje.getJugador().equalsIgnoreCase(estado.getJugador());
                estado.revelarFlotaRival(mensaje.getPosiciones());
                Pantalla.tableros(estado, true);
                Pantalla.finPartida(estado, gane, mensaje.getTexto());
                estado.terminarPartida();
                Pantalla.ayuda(Fase.LOBBY);
                break;
            default:
                Pantalla.aviso("Mensaje no esperado: " + mensaje.getTipo());
        }
    }

    private String textoResultado(Mensaje mensaje) {
        return mensaje.getExtra().isEmpty() ? mensaje.getTexto() : mensaje.getTexto() + " " + mensaje.getExtra();
    }

    private void cerrarPorError(String texto) {
        if (estado.getFase() == Fase.CERRADO) {
            return;
        }
        estado.setFase(Fase.CERRADO);
        Pantalla.error(texto + ". Presioná Enter para salir");
    }
}
