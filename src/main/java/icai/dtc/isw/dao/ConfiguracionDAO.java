package icai.dtc.isw.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Lee los datos de configuración que están guardados en la base de datos
public class ConfiguracionDAO {

    // Devuelve el valor de una clave, o null si no existe
    public String getValor(String clave) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String valor = null;
        String consulta = "SELECT valor FROM public.configuracion WHERE clave = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, clave);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    valor = rs.getString("valor");
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo leer la configuración " + clave, ex);
        }
        return valor;
    }
}
