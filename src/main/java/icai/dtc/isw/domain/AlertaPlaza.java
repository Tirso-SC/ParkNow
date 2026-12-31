package icai.dtc.isw.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

import icai.dtc.isw.util.Distancia;

/**
 * Alerta de un conductor: quiere saber cuándo se libera una plaza cerca de un punto.
 * Es el observador concreto del patrón Observer.
 */
public class AlertaPlaza implements ObservadorPlaza, Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private final int idUsuario;
    private final double latitud;
    private final double longitud;
    private final int radioMetros;
    private boolean activa;
    private final LocalDateTime fechaCreacion;

    // Aviso generado por la última plaza liberada, hasta que PublicadorPlazas lo recoge
    private transient AvisoPlaza avisoGenerado;

    /**
     * Crea una alerta nueva. El id y la fecha los pone la base de datos al guardarla.
     *
     * @param idUsuario id del conductor
     * @param latitud latitud del punto, en grados
     * @param longitud longitud del punto, en grados
     * @param radioMetros distancia máxima a la que interesa una plaza
     */
    public AlertaPlaza(int idUsuario, double latitud, double longitud, int radioMetros) {
        this(0, idUsuario, latitud, longitud, radioMetros, true, null);
    }

    /**
     * Crea una alerta con todos sus datos.
     *
     * @param id id de la alerta
     * @param idUsuario id del conductor
     * @param latitud latitud del punto, en grados
     * @param longitud longitud del punto, en grados
     * @param radioMetros distancia máxima a la que interesa una plaza
     * @param activa false si el conductor la ha desactivado
     * @param fechaCreacion momento en el que se creó
     */
    public AlertaPlaza(int id, int idUsuario, double latitud, double longitud, int radioMetros,
                       boolean activa, LocalDateTime fechaCreacion) {
        this.id = id;
        this.idUsuario = idUsuario;
        this.latitud = latitud;
        this.longitud = longitud;
        this.radioMetros = radioMetros;
        this.activa = activa;
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Comprueba si un punto está dentro del radio de la alerta.
     *
     * @param lat latitud del punto, en grados
     * @param lon longitud del punto, en grados
     * @return true si está dentro
     */
    public boolean estaCerca(double lat, double lon) {
        return Distancia.distanciaMetros(latitud, longitud, lat, lon) <= radioMetros;
    }

    /**
     * Genera un aviso si la plaza está dentro del radio.
     * Las plazas que deja el propio conductor no le avisan.
     */
    @Override
    public void actualizar(Aparcamiento aparcamiento) {
        if (activa && aparcamiento.getIdUsuario() != idUsuario
                && estaCerca(aparcamiento.getLatitud(), aparcamiento.getLongitud())) {
            avisoGenerado = new AvisoPlaza(id, aparcamiento.getId());
        }
    }

    @Override
    public AvisoPlaza recogerAviso() {
        AvisoPlaza aviso = avisoGenerado;
        avisoGenerado = null;
        return aviso;
    }

    /** Desactiva la alerta: deja de generar avisos. */
    public void desactivar() {
        activa = false;
    }

    /** @return id de la alerta, o 0 si todavía no se ha guardado */
    public int getId() {
        return id;
    }

    /** @param id id que le ha dado la base de datos */
    public void setId(int id) {
        this.id = id;
    }

    /** @return id del conductor */
    public int getIdUsuario() {
        return idUsuario;
    }

    /** @return latitud en grados */
    public double getLatitud() {
        return latitud;
    }

    /** @return longitud en grados */
    public double getLongitud() {
        return longitud;
    }

    /** @return radio en metros */
    public int getRadioMetros() {
        return radioMetros;
    }

    /** @return true si la alerta sigue generando avisos */
    public boolean isActiva() {
        return activa;
    }

    /** @return momento en el que se creó, o null si todavía no se ha guardado */
    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
