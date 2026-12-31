package icai.dtc.isw.controler;

/**
 * Deja aparcar en cualquier punto. Se usa en los tests, para no depender del archivo de calles SER.
 */
public class ValidadorSinRestriccion implements ValidadorUbicacion {

    @Override
    public String validar(double lat, double lon) {
        return null;
    }
}
