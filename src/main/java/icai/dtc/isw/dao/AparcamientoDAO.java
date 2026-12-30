package icai.dtc.isw.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;

import icai.dtc.isw.domain.Aparcamiento;

/**
 * Lee y guarda los aparcamientos que terminan, en la tabla aparcamientos.
 */
public class AparcamientoDAO {

    private static final String COLUMNAS =
            "id_aparcamiento, id_usuario, latitud, longitud, hora_inicio, hora_fin";

    /**
     * Pone la hora de salida al aparcamiento activo de un conductor.
     *
     * @param idUsuario id del conductor
     * @return aparcamiento que ha terminado, o null si no tenía ninguno activo
     */
    public Aparcamiento finalizar(int idUsuario) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "UPDATE public.aparcamientos SET hora_fin = CURRENT_TIMESTAMP " +
                "WHERE id_usuario = ? AND hora_fin IS NULL RETURNING " + COLUMNAS;

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, idUsuario);

            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? leerAparcamiento(rs) : null;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo finalizar el aparcamiento del usuario " + idUsuario, ex);
        }
    }

    /**
     * Devuelve los aparcamientos que han terminado en los últimos 10 minutos.
     *
     * @return aparcamientos, del más reciente al más antiguo
     */
    public ArrayList<Aparcamiento> getLiberadosRecientes() {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = "SELECT " + COLUMNAS + " FROM public.aparcamientos " +
                "WHERE hora_fin >= now() - interval '10 minutes' ORDER BY hora_fin DESC";
        ArrayList<Aparcamiento> liberados = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(consulta);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                liberados.add(leerAparcamiento(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron buscar las plazas liberadas", ex);
        }
        return liberados;
    }

    // Convierte la fila actual de la consulta en un objeto
    private Aparcamiento leerAparcamiento(ResultSet rs) throws SQLException {
        Timestamp fin = rs.getTimestamp("hora_fin");
        return new Aparcamiento(
                rs.getInt("id_aparcamiento"),
                rs.getInt("id_usuario"),
                rs.getDouble("latitud"),
                rs.getDouble("longitud"),
                rs.getTimestamp("hora_inicio").toLocalDateTime(),
                fin == null ? null : fin.toLocalDateTime());
    }
}
