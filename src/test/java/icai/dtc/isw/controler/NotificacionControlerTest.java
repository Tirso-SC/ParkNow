package icai.dtc.isw.controler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import icai.dtc.isw.dao.CustomerDAO;
import icai.dtc.isw.dao.NotificacionDAO;
import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.NivelUsuario;
import icai.dtc.isw.domain.NotificacionEstado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Estos tests no usan la base de datos: los DAO son simulados con Mockito
class NotificacionControlerTest {

    private static final double LAT = 40.4168;
    private static final double LON = -3.7038;
    private static final int ID_NUEVO = 99;

    private NotificacionControler controler;
    private NotificacionDAO notificacionDAO;
    private CustomerDAO customerDAO;

    @BeforeEach
    void setUp() {
        notificacionDAO = mock(NotificacionDAO.class);
        customerDAO = mock(CustomerDAO.class);
        controler = new NotificacionControler();
        controler.notificacionDAO = notificacionDAO;
        controler.gestorPuntos.notificacionDAO = notificacionDAO;
        controler.gestorPuntos.customerDAO = customerDAO;
    }

    private NotificacionEstado aviso(int idUsuario, EstadoPlaza estado) {
        return new NotificacionEstado(idUsuario, LAT, LON, estado);
    }

    // Aviso ya guardado en la base de datos
    private NotificacionEstado guardado(int id, int idUsuario, EstadoPlaza estado,
                                        EstadoValidacion validacion, int puntos) {
        return new NotificacionEstado(id, idUsuario, LAT, LON, estado, null, validacion, puntos);
    }

    // Prepara el DAO simulado para que devuelva estos avisos recientes
    private void prepararRecientes(NotificacionEstado... avisos) {
        when(notificacionDAO.getRecientesCerca(anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(new ArrayList<>(List.of(avisos)));
        when(notificacionDAO.insertar(any())).thenReturn(ID_NUEVO);
        when(notificacionDAO.cambiarEstado(anyInt(), any(), anyInt())).thenReturn(true);
    }

    // ---------- Los 5 casos de la memoria (solo la lógica) ----------

    // Caso 1: un solo aviso queda pendiente
    @Test
    void testUnSoloAvisoQuedaPendiente() {
        NotificacionEstado nuevo = aviso(1, EstadoPlaza.LIBRE);
        assertTrue(controler.decidirValidacion(new ArrayList<>(), nuevo).isEmpty());
        assertEquals(EstadoValidacion.PENDIENTE, nuevo.getEstadoValidacion());
    }

    // Caso 2: dos avisos "Libre" de conductores distintos se validan
    @Test
    void testDosAvisosIgualesSeValidan() {
        NotificacionEstado primero = aviso(1, EstadoPlaza.LIBRE);
        NotificacionEstado nuevo = aviso(2, EstadoPlaza.LIBRE);
        assertEquals(2, controler.decidirValidacion(List.of(primero), nuevo).size());
        assertEquals(EstadoValidacion.VALIDADO, primero.getEstadoValidacion());
        assertEquals(EstadoValidacion.VALIDADO, nuevo.getEstadoValidacion());
    }

    // Caso 3: "Libre" y luego "Ocupada" quedan los dos pendientes
    @Test
    void testAvisosContrariosQuedanPendientes() {
        NotificacionEstado libre = aviso(1, EstadoPlaza.LIBRE);
        NotificacionEstado nuevo = aviso(2, EstadoPlaza.OCUPADA);
        assertTrue(controler.decidirValidacion(List.of(libre), nuevo).isEmpty());
        assertEquals(EstadoValidacion.PENDIENTE, libre.getEstadoValidacion());
        assertEquals(EstadoValidacion.PENDIENTE, nuevo.getEstadoValidacion());
    }

    // Caso 4: un tercer aviso "Ocupada" valida los "Ocupada" y rechaza el "Libre"
    @Test
    void testTercerAvisoDesempata() {
        NotificacionEstado libre = aviso(1, EstadoPlaza.LIBRE);
        NotificacionEstado ocupada = aviso(2, EstadoPlaza.OCUPADA);
        NotificacionEstado nuevo = aviso(3, EstadoPlaza.OCUPADA);
        controler.decidirValidacion(List.of(libre, ocupada), nuevo);
        assertEquals(EstadoValidacion.RECHAZADO, libre.getEstadoValidacion());
        assertEquals(EstadoValidacion.VALIDADO, ocupada.getEstadoValidacion());
        assertEquals(EstadoValidacion.VALIDADO, nuevo.getEstadoValidacion());
    }

    // Caso 5: el mismo conductor dos veces da "repetido", aunque cambie el estado
    @Test
    void testMismoConductorEsRepetido() {
        List<NotificacionEstado> recientes = List.of(aviso(1, EstadoPlaza.LIBRE));
        assertTrue(controler.esRepetido(recientes, aviso(1, EstadoPlaza.LIBRE)));
        assertTrue(controler.esRepetido(recientes, aviso(1, EstadoPlaza.OCUPADA)));
        assertFalse(controler.esRepetido(recientes, aviso(2, EstadoPlaza.LIBRE)));
    }

    // Un aviso rechazado no sirve para confirmar otro
    @Test
    void testAvisoRechazadoNoConfirma() {
        NotificacionEstado rechazado =
                guardado(5, 1, EstadoPlaza.LIBRE, EstadoValidacion.RECHAZADO, 0);
        NotificacionEstado nuevo = aviso(2, EstadoPlaza.LIBRE);
        assertTrue(controler.decidirValidacion(List.of(rechazado), nuevo).isEmpty());
        assertEquals(EstadoValidacion.PENDIENTE, nuevo.getEstadoValidacion());
    }

    // ---------- notificarEstado con los DAO simulados ----------

    // Un aviso repetido no se guarda
    @Test
    void testRepetidoNoSeGuarda() {
        prepararRecientes(guardado(5, 1, EstadoPlaza.LIBRE, EstadoValidacion.PENDIENTE, 0));
        HashMap<String, Object> respuesta = controler.notificarEstado(1, LAT, LON, EstadoPlaza.LIBRE);
        assertEquals(false, respuesta.get("exito"));
        assertEquals("Ya has avisado de esta plaza", respuesta.get("mensaje"));
        verify(notificacionDAO, never()).insertar(any());
    }

    // Un aviso que nadie confirma se guarda y no da puntos
    @Test
    void testPendienteNoDaPuntos() {
        prepararRecientes();
        HashMap<String, Object> respuesta = controler.notificarEstado(1, LAT, LON, EstadoPlaza.LIBRE);
        assertEquals(true, respuesta.get("exito"));
        assertEquals("Aviso pendiente de confirmar", respuesta.get("mensaje"));
        assertFalse(respuesta.containsKey("puntosGanados"));
        verify(notificacionDAO).insertar(any());
        verify(customerDAO, never()).sumarPuntos(anyInt(), anyInt(), any());
    }

    // Al validarse, los dos conductores ganan 10 puntos y se recalcula su nivel
    @Test
    void testValidadoDaPuntosALosDos() {
        prepararRecientes(guardado(5, 1, EstadoPlaza.LIBRE, EstadoValidacion.PENDIENTE, 0));
        when(customerDAO.getPuntos(1)).thenReturn(40);
        when(customerDAO.getPuntos(2)).thenReturn(0);

        HashMap<String, Object> respuesta = controler.notificarEstado(2, LAT, LON, EstadoPlaza.LIBRE);

        assertEquals("Aviso validado, +10 puntos", respuesta.get("mensaje"));
        assertEquals(10, respuesta.get("puntosGanados"));
        verify(notificacionDAO).cambiarEstado(5, EstadoValidacion.VALIDADO, 10);
        verify(notificacionDAO).cambiarEstado(ID_NUEVO, EstadoValidacion.VALIDADO, 10);
        verify(customerDAO).sumarPuntos(1, 10, NivelUsuario.COLABORADOR);
        verify(customerDAO).sumarPuntos(2, 10, NivelUsuario.NOVATO);
    }

    // Un aviso que ya estaba validado confirma el nuevo, pero no vuelve a dar puntos a su autor
    @Test
    void testYaValidadoNoDaPuntosOtraVez() {
        prepararRecientes(guardado(5, 1, EstadoPlaza.LIBRE, EstadoValidacion.VALIDADO, 10));
        controler.notificarEstado(2, LAT, LON, EstadoPlaza.LIBRE);
        verify(customerDAO, never()).sumarPuntos(1, 10, NivelUsuario.NOVATO);
        verify(customerDAO).sumarPuntos(2, 10, NivelUsuario.NOVATO);
    }
}
