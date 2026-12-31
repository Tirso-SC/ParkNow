package icai.dtc.isw.controler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Solo probamos los casos en los que registrar devuelve un error
// ANTES de llamar a la base de datos, así estos tests no la usan.
class CustomerControlerTest {

    private CustomerControler controler;

    @BeforeEach
    void setUp() {
        controler = new CustomerControler();
    }

    // Comprueba que un nombre vacío da error
    @Test
    void testRegistrarNombreVacio() {
        String error = controler.registrar("", "ana@gmail.com", "Password123");
        assertNotNull(error);
    }

    // Comprueba que un nombre de más de 50 caracteres da error
    @Test
    void testRegistrarNombreDemasiadoLargo() {
        String nombreLargo = "a".repeat(51);
        String error = controler.registrar(nombreLargo, "ana@gmail.com", "Password123");
        assertNotNull(error);
    }

    // Comprueba que un correo sin "@" da error
    @Test
    void testRegistrarEmailSinArroba() {
        String error = controler.registrar("Ana", "anagmail.com", "Password123");
        assertNotNull(error);
    }

    // Comprueba que un correo sin "." da error
    @Test
    void testRegistrarEmailSinPunto() {
        String error = controler.registrar("Ana", "ana@gmailcom", "Password123");
        assertNotNull(error);
    }

    // Comprueba que una contraseña de menos de 8 caracteres da error
    @Test
    void testRegistrarPasswordCorta() {
        String error = controler.registrar("Ana", "ana@gmail.com", "abc123");
        assertNotNull(error);
    }

    // ---------- Recuperar contraseña ----------

    // Comprueba que el código generado tiene siempre 6 cifras (lo probamos varias veces porque es aleatorio)
    @Test
    void testGenerarCodigoTieneSeisCifras() {
        for (int i = 0; i < 100; i++) {
            String codigo = controler.generarCodigo();
            assertTrue(codigo.matches("\\d{6}"), "Código no válido: " + codigo);
        }
    }

    // Comprueba que pedir el código sin escribir el correo da error
    @Test
    void testRecuperarContrasenaEmailVacio() {
        String error = controler.recuperarContrasena("  ");
        assertNotNull(error);
    }

    // Comprueba que un código que no tiene 6 cifras da error
    @Test
    void testCambiarContrasenaCodigoNoValido() {
        String error = controler.cambiarContrasena("ana@gmail.com", "12ab", "Password123");
        assertNotNull(error);
    }

    // Comprueba que una contraseña nueva de menos de 8 caracteres da error
    @Test
    void testCambiarContrasenaPasswordCorta() {
        String error = controler.cambiarContrasena("ana@gmail.com", "123456", "abc123");
        assertNotNull(error);
    }
}
