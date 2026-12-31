package icai.dtc.isw.controler;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import icai.dtc.isw.dao.AparcamientoDAO;
import icai.dtc.isw.dao.NotificacionDAO;
import icai.dtc.isw.domain.AlertaPlaza;
import icai.dtc.isw.domain.Aparcamiento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba el recorrido completo de una alerta (patrón Observer) sin usar la base de datos:
// los DAO se sustituyen por otros que guardan los datos en listas
class AlertasTest {

    private static final double LAT = 40.4168;
    private static final double LON = -3.7038;

    private static class NotificacionDAOFalso extends NotificacionDAO {
        private final ArrayList<AlertaPlaza> alertas = new ArrayList<>();
        private final List<String> avisos = new ArrayList<>(); // "idAlerta-idAparcamiento"
        private int alertaQueFalla = -1;

        @Override
        public int guardarAlerta(AlertaPlaza alerta) {
            alertas.add(alerta);
            return alertas.size();
        }

        @Override
        public ArrayList<AlertaPlaza> getAlertasActivas() {
            return new ArrayList<>(alertas);
        }

        @Override
        public boolean desactivarAlerta(int idAlerta, int idUsuario) {
            return alertas.removeIf(a -> a.getId() == idAlerta && a.getIdUsuario() == idUsuario);
        }

        @Override
        public void guardarAvisoPlaza(int idAlerta, int idAparcamiento) {
            if (idAlerta == alertaQueFalla) {
                throw new IllegalStateException("fallo simulado");
            }
            avisos.add(idAlerta + "-" + idAparcamiento);
        }
    }

    private NotificacionDAOFalso dao;
    private PublicadorPlazas publicador;
    private NotificacionControler notificaciones;
    private AparcamientoControler aparcamientos;
    private Aparcamiento activo;

    @BeforeEach
    void setUp() {
        dao = new NotificacionDAOFalso();
        publicador = new PublicadorPlazas();
        publicador.notificacionDAO = dao;
        notificaciones = new NotificacionControler(publicador);
        notificaciones.notificacionDAO = dao;
        aparcamientos = new AparcamientoControler(publicador);
        activo = new Aparcamiento(50, 2, LAT, LON, LocalDateTime.now().minusHours(1), LocalDateTime.now());
        aparcamientos.aparcamientoDAO = new AparcamientoDAO() {
            @Override
            public Aparcamiento finalizar(int idUsuario) {
                return activo;
            }
        };
    }

    @Test
    void testDesaparcarAvisaSoloALasAlertasCercanas() {
        notificaciones.crearAlerta(1, LAT, LON, 200);
        notificaciones.crearAlerta(3, LAT + 0.01, LON, 200); // a más de un kilómetro
        notificaciones.crearAlerta(4, LAT + 0.001, LON, 200);

        assertNotNull(aparcamientos.desaparcar(2));
        assertEquals(List.of("1-50", "3-50"), dao.avisos);
    }

    @Test
    void testDesaparcarSinAparcamientoNoAvisa() {
        notificaciones.crearAlerta(1, LAT, LON, 200);
        activo = null;

        assertNull(aparcamientos.desaparcar(2));
        assertTrue(dao.avisos.isEmpty());
    }

    // Si falla un aviso, el conductor se marcha igual y el resto de alertas se avisan
    @Test
    void testUnAvisoQueFallaNoImpideLosDemas() {
        notificaciones.crearAlerta(1, LAT, LON, 200);
        notificaciones.crearAlerta(3, LAT, LON, 200);
        dao.alertaQueFalla = 1;

        assertNotNull(aparcamientos.desaparcar(2));
        assertEquals(List.of("2-50"), dao.avisos);
    }

    @Test
    void testAlertaDesactivadaDejaDeAvisar() {
        AlertaPlaza alerta = notificaciones.crearAlerta(1, LAT, LON, 200);
        assertTrue(notificaciones.desactivarAlerta(1, alerta.getId()));

        aparcamientos.desaparcar(2);
        assertTrue(dao.avisos.isEmpty());
        assertTrue(publicador.getObservadores().isEmpty());
    }

    @Test
    void testNoSePuedeDesactivarLaAlertaDeOtro() {
        AlertaPlaza alerta = notificaciones.crearAlerta(1, LAT, LON, 200);
        assertFalse(notificaciones.desactivarAlerta(9, alerta.getId()));
        assertEquals(1, publicador.getObservadores().size());
    }

    // Al arrancar el servidor se recuperan las alertas que ya estaban guardadas
    @Test
    void testSuscribirAlertasGuardadas() {
        dao.alertas.add(new AlertaPlaza(8, 1, LAT, LON, 200, true, LocalDateTime.now()));
        assertEquals(1, notificaciones.suscribirAlertasGuardadas());

        aparcamientos.desaparcar(2);
        assertEquals(List.of("8-50"), dao.avisos);
    }

    @Test
    void testCrearAlertaConDatosNoValidos() {
        assertThrows(IllegalArgumentException.class, () -> notificaciones.crearAlerta(1, LAT, LON, 0));
        assertThrows(IllegalArgumentException.class, () -> notificaciones.crearAlerta(1, LAT, LON, 5000));
        assertThrows(IllegalArgumentException.class, () -> notificaciones.crearAlerta(1, 95, LON, 200));
        assertThrows(IllegalArgumentException.class, () -> notificaciones.crearAlerta(1, Double.NaN, LON, 200));
        assertTrue(dao.alertas.isEmpty());
    }

    @Test
    void testGetAlertasDevuelveSoloLasPropias() {
        notificaciones.crearAlerta(1, LAT, LON, 200);
        notificaciones.crearAlerta(3, LAT, LON, 300);
        assertEquals(1, notificaciones.getAlertas(3).size());
        assertEquals(300, notificaciones.getAlertas(3).get(0).getRadioMetros());
    }
}
