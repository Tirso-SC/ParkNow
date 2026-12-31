package icai.dtc.isw.controler;

/**
 * Regla que decide si se puede aparcar en un punto (patrón Strategy).
 */
public interface ValidadorUbicacion {

    /**
     * Comprueba un punto.
     *
     * @param lat latitud del punto, en grados
     * @param lon longitud del punto, en grados
     * @return null si se puede aparcar, o el motivo por el que no
     */
    String validar(double lat, double lon);
}
