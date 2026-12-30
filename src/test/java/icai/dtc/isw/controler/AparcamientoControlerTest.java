package icai.dtc.isw.controler;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import icai.dtc.isw.domain.Aparcamiento;
import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.NotificacionEstado;
import icai.dtc.isw.domain.PlazaLibre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba qué plazas se enseñan como libres. No usa la base de datos
class AparcamientoControlerTest {

    private static final double LAT = 40.4168;
    private static final double LON = -3.7038;
    private static final double METRO = 1 / 111195.0; // un metro en grados de latitud
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 30, 12, 0);

    private final AparcamientoControler controler = new AparcamientoControler(new PublicadorPlazas());
    private final List<Aparcamiento> liberados = new ArrayList<>();
    private final List<NotificacionEstado> avisos = new ArrayList<>();
    private final List<double[]> coches = new ArrayList<>();

    private void liberar(double metros, int haceMinutos) {
        liberados.add(new Aparcamiento(1, 1, LAT + metros * METRO, LON,
                AHORA.minusHours(2), AHORA.minusMinutes(haceMinutos)));
    }

    private void avisar(double metros, int haceMinutos, EstadoPlaza estado, EstadoValidacion validacion) {
        avisos.add(new NotificacionEstado(1, 1, LAT + metros * METRO, LON, estado,
                AHORA.minusMinutes(haceMinutos), validacion, 0));
    }

    private List<PlazaLibre> buscar() {
        return controler.elegirPlazasLibres(LAT, LON, liberados, avisos, coches, AHORA);
    }

    @Test
    void testSoloLasQueEstanAMenosDe300MetrosYOrdenadas() {
        liberar(250, 2);
        liberar(310, 1);
        liberar(100, 5);

        List<PlazaLibre> libres = buscar();
        assertEquals(2, libres.size());
        assertEquals(100, libres.get(0).getDistanciaMetros());
        assertEquals(5, libres.get(0).getMinutos());
        assertEquals(250, libres.get(1).getDistanciaMetros());
    }

    @Test
    void testNoSeEnsenaSiHaAparcadoOtroCoche() {
        liberar(100, 5);
        coches.add(new double[]{LAT + 102 * METRO, LON});
        assertTrue(buscar().isEmpty());
    }

    @Test
    void testSoloCuentanLosAvisosLibresValidados() {
        avisar(50, 3, EstadoPlaza.LIBRE, EstadoValidacion.VALIDADO);
        avisar(100, 3, EstadoPlaza.LIBRE, EstadoValidacion.PENDIENTE);
        avisar(150, 3, EstadoPlaza.LIBRE, EstadoValidacion.RECHAZADO);
        avisar(200, 3, EstadoPlaza.OCUPADA, EstadoValidacion.VALIDADO);

        List<PlazaLibre> libres = buscar();
        assertEquals(1, libres.size());
        assertEquals(50, libres.get(0).getDistanciaMetros());
    }

    // Dos conductores que validan la misma plaza generan dos avisos, pero la plaza es una
    @Test
    void testLaMismaPlazaNoSeRepite() {
        liberar(100, 5);
        avisar(108, 3, EstadoPlaza.LIBRE, EstadoValidacion.VALIDADO);
        avisar(112, 2, EstadoPlaza.LIBRE, EstadoValidacion.VALIDADO);
        assertEquals(1, buscar().size());
    }

    @Test
    void testUnAvisoOcupadaPosteriorQuitaLaPlaza() {
        liberar(100, 5);
        avisar(105, 2, EstadoPlaza.OCUPADA, EstadoValidacion.VALIDADO);
        assertTrue(buscar().isEmpty());
    }

    // Si el aviso "Ocupada" es anterior, el coche que había ya se ha ido
    @Test
    void testUnAvisoOcupadaAnteriorNoQuitaLaPlaza() {
        liberar(100, 2);
        avisar(105, 5, EstadoPlaza.OCUPADA, EstadoValidacion.VALIDADO);
        assertEquals(1, buscar().size());
    }
}
