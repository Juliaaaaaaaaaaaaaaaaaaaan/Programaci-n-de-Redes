package ar.edu.et32.batallanaval.servidor;

public class Sala {

    private final String nombre;
    private final ManejadorCliente creador;
    private ManejadorCliente invitado;
    private Partida partida;

    public Sala(String nombre, ManejadorCliente creador) {
        this.nombre = nombre;
        this.creador = creador;
    }

    public boolean estaEsperando() {
        return invitado == null;
    }

    public boolean estaTerminada() {
        return partida != null && partida.isTerminada();
    }

    public String getEstado() {
        if (estaEsperando()) {
            return "ESPERANDO RIVAL";
        }
        return partida == null ? "PREPARANDO" : partida.getEstado().name();
    }

    public String getNombre() {
        return nombre;
    }

    public ManejadorCliente getCreador() {
        return creador;
    }

    public ManejadorCliente getInvitado() {
        return invitado;
    }

    public void setInvitado(ManejadorCliente invitado) {
        this.invitado = invitado;
    }

    public Partida getPartida() {
        return partida;
    }

    public void setPartida(Partida partida) {
        this.partida = partida;
    }
}
