package icai.dtc.isw.domain;

import java.io.Serializable;

/**
 * Aviso que recibe un conductor cuando se libera una plaza cerca de una de sus alertas.
 */
public class AvisoPlaza implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final int idAlerta;
    private final int idAparcamiento;
    private final double latitud;
    private final double longitud;
    private final int distanciaMetros;
    private final int minutos;
    private final boolean leido;

    /**
     * Crea un aviso nuevo, todavía sin guardar.
     *
     * @param idAlerta id de la alerta que lo genera
     * @param idAparcamiento id del aparcamiento que ha terminado
     */
    public AvisoPlaza(int idAlerta, int idAparcamiento) {
        this(0, idAlerta, idAparcamiento, 0, 0, 0, 0, false);
    }

    /**
     * Crea un aviso con los datos que se enseñan al conductor.
     *
     * @param id id del aviso
     * @param idAlerta id de la alerta que lo generó
     * @param idAparcamiento id del aparcamiento que terminó
     * @param latitud latitud de la plaza, en grados
     * @param longitud longitud de la plaza, en grados
     * @param distanciaMetros distancia de la plaza al punto de la alerta
     * @param minutos minutos que han pasado desde el aviso
     * @param leido true si el conductor ya lo ha visto en la pantalla de avisos
     */
    public AvisoPlaza(int id, int idAlerta, int idAparcamiento, double latitud, double longitud,
                      int distanciaMetros, int minutos, boolean leido) {
        this.id = id;
        this.idAlerta = idAlerta;
        this.idAparcamiento = idAparcamiento;
        this.latitud = latitud;
        this.longitud = longitud;
        this.distanciaMetros = distanciaMetros;
        this.minutos = minutos;
        this.leido = leido;
    }

    /** @return id del aviso, o 0 si todavía no se ha guardado */
    public int getId() {
        return id;
    }

    /** @return id de la alerta que lo generó */
    public int getIdAlerta() {
        return idAlerta;
    }

    /** @return id del aparcamiento que terminó */
    public int getIdAparcamiento() {
        return idAparcamiento;
    }

    /** @return latitud de la plaza, en grados */
    public double getLatitud() {
        return latitud;
    }

    /** @return longitud de la plaza, en grados */
    public double getLongitud() {
        return longitud;
    }

    /** @return metros entre la plaza y el punto de la alerta */
    public int getDistanciaMetros() {
        return distanciaMetros;
    }

    /** @return minutos que han pasado desde el aviso */
    public int getMinutos() {
        return minutos;
    }

    /** @return true si el conductor ya lo ha visto */
    public boolean isLeido() {
        return leido;
    }
}
