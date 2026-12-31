package icai.dtc.isw.domain;

import java.io.Serializable;

/**
 * Punto donde se ha comunicado hace poco que hay una plaza libre.
 * No se guarda: se calcula en cada consulta. La plaza puede haberse ocupado después.
 */
public class PlazaLibre implements Serializable {

    private static final long serialVersionUID = 1L;

    private final double latitud;
    private final double longitud;
    private final int distanciaMetros;
    private final int minutos;

    /**
     * Crea una plaza libre.
     *
     * @param latitud latitud del punto, en grados
     * @param longitud longitud del punto, en grados
     * @param distanciaMetros distancia al punto consultado
     * @param minutos minutos que han pasado desde que se liberó
     */
    public PlazaLibre(double latitud, double longitud, int distanciaMetros, int minutos) {
        this.latitud = latitud;
        this.longitud = longitud;
        this.distanciaMetros = distanciaMetros;
        this.minutos = minutos;
    }

    /** @return latitud en grados */
    public double getLatitud() {
        return latitud;
    }

    /** @return longitud en grados */
    public double getLongitud() {
        return longitud;
    }

    /** @return metros hasta el punto consultado */
    public int getDistanciaMetros() {
        return distanciaMetros;
    }

    /** @return minutos que han pasado desde que se liberó */
    public int getMinutos() {
        return minutos;
    }
}
