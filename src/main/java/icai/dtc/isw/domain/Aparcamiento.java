package icai.dtc.isw.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Un coche aparcado en un punto. Mientras no tiene hora de fin, sigue aparcado.
 */
public class Aparcamiento implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final int idUsuario;
    private final double latitud;
    private final double longitud;
    private final LocalDateTime horaInicio;
    private final LocalDateTime horaFin;

    /**
     * Crea un aparcamiento con todos sus datos.
     *
     * @param id id del aparcamiento
     * @param idUsuario id del conductor
     * @param latitud latitud del punto, en grados
     * @param longitud longitud del punto, en grados
     * @param horaInicio momento en el que aparcó
     * @param horaFin momento en el que se fue, o null si sigue aparcado
     */
    public Aparcamiento(int id, int idUsuario, double latitud, double longitud,
                        LocalDateTime horaInicio, LocalDateTime horaFin) {
        this.id = id;
        this.idUsuario = idUsuario;
        this.latitud = latitud;
        this.longitud = longitud;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    /** @return id del aparcamiento */
    public int getId() {
        return id;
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

    /** @return momento en el que aparcó */
    public LocalDateTime getHoraInicio() {
        return horaInicio;
    }

    /** @return momento en el que se fue, o null si sigue aparcado */
    public LocalDateTime getHoraFin() {
        return horaFin;
    }

    /** @return true si el coche sigue aparcado */
    public boolean estaActivo() {
        return horaFin == null;
    }
}
