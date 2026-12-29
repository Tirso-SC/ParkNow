package icai.dtc.isw.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Comprueba los umbrales de puntos de cada nivel
class NivelUsuarioTest {

    @Test
    void testCeroPuntosEsNovato() {
        assertEquals(NivelUsuario.NOVATO, NivelUsuario.desdePuntos(0));
    }

    @Test
    void test49PuntosEsNovato() {
        assertEquals(NivelUsuario.NOVATO, NivelUsuario.desdePuntos(49));
    }

    @Test
    void test50PuntosEsColaborador() {
        assertEquals(NivelUsuario.COLABORADOR, NivelUsuario.desdePuntos(50));
    }

    @Test
    void test199PuntosEsColaborador() {
        assertEquals(NivelUsuario.COLABORADOR, NivelUsuario.desdePuntos(199));
    }

    @Test
    void test200PuntosEsExperto() {
        assertEquals(NivelUsuario.EXPERTO, NivelUsuario.desdePuntos(200));
    }

    @Test
    void test499PuntosEsExperto() {
        assertEquals(NivelUsuario.EXPERTO, NivelUsuario.desdePuntos(499));
    }

    @Test
    void test500PuntosEsLeyenda() {
        assertEquals(NivelUsuario.LEYENDA, NivelUsuario.desdePuntos(500));
    }
}
