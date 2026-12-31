package icai.dtc.isw.dao;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import icai.dtc.isw.domain.Customer;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankingTest {

    private final CustomerDAO customerDAO = new CustomerDAO();

    @Test
    void testVaDeMasAMenosPuntos() {
        ArrayList<Customer> ranking = customerDAO.getRanking(10);
        assertTrue(ranking.size() <= 10);
        for (int i = 1; i < ranking.size(); i++) {
            assertTrue(ranking.get(i - 1).getPuntos() >= ranking.get(i).getPuntos());
        }
    }

    @Test
    void testRespetaElLimite() {
        assertTrue(customerDAO.getRanking(1).size() <= 1);
    }

    // El ranking lo ven todos los conductores: no puede llevar datos privados de los demás
    @Test
    void testNoIncluyeElCorreo() {
        for (Customer conductor : customerDAO.getRanking(10)) {
            assertNull(conductor.getEmail());
        }
    }
}
