package icai.dtc.isw.domain;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertaPlazaTest {

    private static final double LAT = 40.4168;
    private static final double LON = -3.7038;
    // 0.001 grados de latitud son unos 111 metros
    private static final double LAT_A_111_M = LAT + 0.001;

    private Aparcamiento terminado(int idUsuario, double lat) {
        LocalDateTime ahora = LocalDateTime.now();
        return new Aparcamiento(7, idUsuario, lat, LON, ahora.minusHours(1), ahora);
    }

    @Test
    void testEstaCercaSegunElRadio() {
        assertTrue(new AlertaPlaza(1, LAT, LON, 200).estaCerca(LAT_A_111_M, LON));
        assertFalse(new AlertaPlaza(1, LAT, LON, 100).estaCerca(LAT_A_111_M, LON));
    }

    // El aviso se entrega una sola vez
    @Test
    void testPlazaDentroDelRadioGeneraUnAviso() {
        AlertaPlaza alerta = new AlertaPlaza(3, 1, LAT, LON, 200, true, null);
        alerta.actualizar(terminado(2, LAT_A_111_M));

        AvisoPlaza aviso = alerta.recogerAviso();
        assertNotNull(aviso);
        assertEquals(3, aviso.getIdAlerta());
        assertEquals(7, aviso.getIdAparcamiento());
        assertNull(alerta.recogerAviso());
    }

    @Test
    void testPlazaFueraDelRadioNoGeneraAviso() {
        AlertaPlaza alerta = new AlertaPlaza(1, LAT, LON, 100);
        alerta.actualizar(terminado(2, LAT_A_111_M));
        assertNull(alerta.recogerAviso());
    }

    @Test
    void testLaPlazaPropiaNoGeneraAviso() {
        AlertaPlaza alerta = new AlertaPlaza(1, LAT, LON, 200);
        alerta.actualizar(terminado(1, LAT));
        assertNull(alerta.recogerAviso());
    }

    @Test
    void testAlertaDesactivadaNoGeneraAviso() {
        AlertaPlaza alerta = new AlertaPlaza(1, LAT, LON, 200);
        alerta.desactivar();
        alerta.actualizar(terminado(2, LAT));
        assertNull(alerta.recogerAviso());
    }
}
