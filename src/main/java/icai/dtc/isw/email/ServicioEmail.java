package icai.dtc.isw.email;

import java.util.Properties;

import icai.dtc.isw.dao.ConfiguracionDAO;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

// Envía correos desde la cuenta de Gmail del proyecto.
// Solo se usa para mandar el código de recuperación de la contraseña.
public class ServicioEmail {

    private static final String SERVIDOR_SMTP = "smtp.gmail.com";
    private static final String PUERTO_SMTP = "587";

    // Envía el código de 6 cifras al correo del usuario.
    // Devuelve true si se ha enviado y false si ha fallado algo
    public boolean enviarCodigo(String email, String codigo) {
        // El correo y la contraseña de aplicación de Gmail se leen de la tabla configuracion
        ConfiguracionDAO configuracion = new ConfiguracionDAO();
        String usuario = configuracion.getValor("mail.usuario");
        String password = configuracion.getValor("mail.password");
        if (usuario == null || usuario.isEmpty() || password == null || password.isEmpty()) {
            System.out.println("Falta configurar mail.usuario y mail.password en la tabla configuracion");
            return false;
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", SERVIDOR_SMTP);
        props.put("mail.smtp.port", PUERTO_SMTP);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true"); // TLS, como pide Gmail en el puerto 587

        Session sesion = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(usuario, password);
            }
        });

        try {
            Message mensaje = new MimeMessage(sesion);
            mensaje.setFrom(new InternetAddress(usuario));
            mensaje.setRecipients(Message.RecipientType.TO, InternetAddress.parse(email));
            mensaje.setSubject("ParkNow - Código para recuperar tu contraseña");
            mensaje.setText("Hola,\n\n"
                    + "Tu código para cambiar la contraseña de ParkNow es: " + codigo + "\n\n"
                    + "El código caduca en 15 minutos. Si no has pedido cambiar la contraseña, ignora este correo.\n\n"
                    + "El equipo de ParkNow");
            Transport.send(mensaje);
            return true;
        } catch (MessagingException ex) {
            ex.printStackTrace();
            return false;
        }
    }
}
