package icai.dtc.isw.dao;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ConfiguracionDAOTest {

    @Test
    void testClaveQueNoExiste() {
        assertNull(new ConfiguracionDAO().getValor("clave.que.no.existe"));
    }
}
