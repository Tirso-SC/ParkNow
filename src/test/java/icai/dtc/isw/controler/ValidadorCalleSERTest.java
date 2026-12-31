package icai.dtc.isw.controler;

import org.junit.jupiter.api.Test;

import icai.dtc.isw.dao.PlazasSERDAO;
import icai.dtc.isw.domain.PlazaSER;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

// Prueba la regla de los 40 metros con puntos reales de Madrid. Solo lee el CSV de plazas SER
class ValidadorCalleSERTest {

    private final ValidadorUbicacion validador = new ValidadorCalleSER();

    @Test
    void testEncimaDeUnaPlazaSER() {
        PlazaSER plaza = new PlazasSERDAO().getPlazas().get(0);
        assertNull(validador.validar(plaza.getLatitud(), plaza.getLongitud()));
    }

    @Test
    void testParqueDelRetiro() {
        assertNotNull(validador.validar(40.4150, -3.6840));
    }

    // La plaza SER más cercana está a unos 309 m, en la avenida de Menéndez Pelayo
    @Test
    void testInteriorDelRetiro() {
        assertNotNull(validador.validar(40.41702, -3.68222));
    }

    // Es peatonal: la plaza SER más cercana está a unos 157 m, en la calle Esparteros
    @Test
    void testPuertaDelSol() {
        assertNotNull(validador.validar(40.41692, -3.70348));
    }

    @Test
    void testCasaDeCampo() {
        assertNotNull(validador.validar(40.4180, -3.7550));
    }
}
