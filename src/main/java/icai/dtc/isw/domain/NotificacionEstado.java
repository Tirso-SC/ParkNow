package icai.dtc.isw.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Aviso de un conductor sobre el estado de una plaza.
 * Cada fila de la tabla notificaciones se convierte en un objeto de esta clase.
 */
public class NotificacionEstado implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int idUsuario;
    private double latitud;
    private double longitud;
    private EstadoPlaza estadoNotificado;
    private LocalDateTime fecha;
    private EstadoValidacion estadoValidacion;
    private int puntosConcedidos;

    /**
     * Crea un aviso nuevo: pendiente y sin puntos.
     * El id y la fecha los pone la base de datos al guardarlo.
     *
     * @param idUsuario id del conductor que avisa
     * @param latitud latitud de la plaza, en grados
     * @param longitud longitud de la plaza, en grados
     * @param estadoNotificado estado del que avisa
     */
    public NotificacionEstado(int idUsuario, double latitud, double longitud, EstadoPlaza estadoNotificado) {
        this(0, idUsuario, latitud, longitud, estadoNotificado, null, EstadoValidacion.PENDIENTE, 0);
    }

    /**
     * Crea un aviso con todos sus datos.
     *
     * @param id id del aviso
     * @param idUsuario id del conductor que avisa
     * @param latitud latitud de la plaza, en grados
     * @param longitud longitud de la plaza, en grados
     * @param estadoNotificado estado del que avisa
     * @param fecha momento del aviso
     * @param estadoValidacion situación del aviso
     * @param puntosConcedidos puntos que ha dado a su autor
     */
    public NotificacionEstado(int id, int idUsuario, double latitud, double longitud,
                              EstadoPlaza estadoNotificado, LocalDateTime fecha,
                              EstadoValidacion estadoValidacion, int puntosConcedidos) {
        this.id = id;
        this.idUsuario = idUsuario;
        this.latitud = latitud;
        this.longitud = longitud;
        this.estadoNotificado = estadoNotificado;
        this.fecha = fecha;
        this.estadoValidacion = estadoValidacion;
        this.puntosConcedidos = puntosConcedidos;
    }

    /**
     * Devuelve el id del aviso.
     *
     * @return id, o 0 si todavía no se ha guardado
     */
    public int getId() {
        return id;
    }

    /**
     * Cambia el id del aviso.
     *
     * @param id id que le ha dado la base de datos
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Devuelve el autor del aviso.
     *
     * @return id del usuario
     */
    public int getIdUsuario() {
        return idUsuario;
    }

    /**
     * Devuelve la latitud de la plaza.
     *
     * @return latitud en grados
     */
    public double getLatitud() {
        return latitud;
    }

    /**
     * Devuelve la longitud de la plaza.
     *
     * @return longitud en grados
     */
    public double getLongitud() {
        return longitud;
    }

    /**
     * Devuelve el estado del que se avisa.
     *
     * @return LIBRE u OCUPADA
     */
    public EstadoPlaza getEstadoNotificado() {
        return estadoNotificado;
    }

    /**
     * Devuelve el momento del aviso.
     *
     * @return fecha, o null si todavía no se ha guardado
     */
    public LocalDateTime getFecha() {
        return fecha;
    }

    /**
     * Devuelve la situación del aviso.
     *
     * @return PENDIENTE, VALIDADO o RECHAZADO
     */
    public EstadoValidacion getEstadoValidacion() {
        return estadoValidacion;
    }

    /**
     * Cambia la situación del aviso.
     *
     * @param estadoValidacion situación nueva
     */
    public void setEstadoValidacion(EstadoValidacion estadoValidacion) {
        this.estadoValidacion = estadoValidacion;
    }

    /**
     * Devuelve los puntos que ha dado el aviso.
     *
     * @return puntos, o 0 si no ha dado ninguno
     */
    public int getPuntosConcedidos() {
        return puntosConcedidos;
    }

    /**
     * Cambia los puntos que ha dado el aviso.
     *
     * @param puntosConcedidos puntos concedidos
     */
    public void setPuntosConcedidos(int puntosConcedidos) {
        this.puntosConcedidos = puntosConcedidos;
    }
}
