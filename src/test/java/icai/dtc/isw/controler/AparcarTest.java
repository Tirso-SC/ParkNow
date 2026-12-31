package icai.dtc.isw.controler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import icai.dtc.isw.dao.CustomerDAO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba las comprobaciones de RF-01 antes de guardar un aparcamiento, sin usar la base de datos
class AparcarTest {

    private static final double LAT = 40.4168;
    private static final double LON = -3.7038;
    private static final double METRO = 1 / 111195.0; // un metro en grados de latitud

    private static class CustomerDAOFalso extends CustomerDAO {
        private final Map<Integer, double[]> aparcados = new HashMap<>();
        private boolean admiteOtro = true;

        @Override
        public Map<String, Object> getAparcamientoActivo(int idUsuario) {
            Map<String, Object> activo = new HashMap<>();
            if (aparcados.containsKey(idUsuario)) {
                activo.put("latitud", aparcados.get(idUsuario)[0]);
                activo.put("longitud", aparcados.get(idUsuario)[1]);
            }
            return activo;
        }

        @Override
        public ArrayList<double[]> getCochesAparcadosAhora() {
            return new ArrayList<>(aparcados.values());
        }

        @Override
        public boolean aparcarCoche(int idUsuario, double latitud, double longitud) {
            if (admiteOtro) {
                aparcados.put(idUsuario, new double[]{latitud, longitud});
            }
            return admiteOtro;
        }
    }

    private CustomerDAOFalso dao;
    private AparcamientoControler controler;

    @BeforeEach
    void setUp() {
        dao = new CustomerDAOFalso();
        controler = new AparcamientoControler(new PublicadorPlazas());
        controler.customerDAO = dao;
        controler.validador = new ValidadorSinRestriccion();
    }

    @Test
    void testGuardaElPuntoSiTodoEsCorrecto() {
        assertNull(controler.aparcar(1, LAT, LON));
        assertEquals(LAT, dao.aparcados.get(1)[0]);
        assertEquals(LON, dao.aparcados.get(1)[1]);
    }

    @Test
    void testNoDejaTenerDosAparcamientosActivos() {
        controler.aparcar(1, LAT, LON);

        String error = controler.aparcar(1, LAT + 100 * METRO, LON);
        assertTrue(error.contains("Ya me he marchado"));
        assertEquals(LAT, dao.aparcados.get(1)[0]);
    }

    @Test
    void testNoGuardaSiLaUbicacionNoEsApta() {
        controler.validador = (lat, lon) -> "No es una calle";

        assertEquals("No es una calle", controler.aparcar(1, LAT, LON));
        assertTrue(dao.aparcados.isEmpty());
    }

    @Test
    void testNoGuardaSiHayOtroCocheAMenosDeCincoMetros() {
        controler.aparcar(1, LAT, LON);

        String error = controler.aparcar(2, LAT + 4 * METRO, LON);
        assertTrue(error.contains("Ya hay un coche"));
        assertEquals(1, dao.aparcados.size());
    }

    @Test
    void testDejaAparcarEnLaPlazaDeAlLado() {
        controler.aparcar(1, LAT, LON);
        assertNull(controler.aparcar(2, LAT + 6 * METRO, LON));
    }

    // Otro servidor puede guardar un aparcamiento del mismo conductor entre la comprobación y el INSERT
    @Test
    void testAvisaSiLaBaseDeDatosRechazaElSegundoAparcamiento() {
        dao.admiteOtro = false;
        assertTrue(controler.aparcar(1, LAT, LON).contains("Ya me he marchado"));
    }
}
