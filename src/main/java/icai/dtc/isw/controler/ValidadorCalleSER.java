package icai.dtc.isw.controler;

import icai.dtc.isw.dao.PlazasSERDAO;
import icai.dtc.isw.domain.PlazaSER;
import icai.dtc.isw.util.Distancia;

/**
 * Solo deja aparcar cerca de un tramo de calle con plazas SER.
 * Es una aproximación: indica que el punto está en una calle regulada, no que haya hueco.
 */
public class ValidadorCalleSER implements ValidadorUbicacion {

    /** Distancia a un tramo SER a partir de la cual el punto no se considera parte de la calle. */
    public static final double DISTANCIA_MAXIMA_METROS = 40;

    private final PlazasSERDAO plazasSERDAO = new PlazasSERDAO();

    @Override
    public String validar(double lat, double lon) {
        for (PlazaSER plaza : plazasSERDAO.getPlazas()) {
            if (Distancia.distanciaMetros(lat, lon, plaza.getLatitud(), plaza.getLongitud())
                    < DISTANCIA_MAXIMA_METROS) {
                return null;
            }
        }
        return "Ese punto no está en una calle con plazas SER. Elige otro punto.";
    }
}
