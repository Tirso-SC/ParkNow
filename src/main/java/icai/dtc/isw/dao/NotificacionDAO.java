package icai.dtc.isw.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.NotificacionEstado;
import icai.dtc.isw.util.Distancia;

/**
 * Lee y guarda los avisos de estado en la tabla notificaciones.
 */
public class NotificacionDAO {

    // Las fechas se comparan siempre en la base de datos, para no depender de la hora del servidor
    private static final String HACE_10_MINUTOS = "now() - interval '10 minutes'";

    private static final String SELECT_RECIENTES =
            "SELECT id, id_usuario, latitud, longitud, estado_notificado, fecha, " +
            "estado_validacion, puntos_concedidos FROM public.notificaciones " +
            "WHERE fecha >= " + HACE_10_MINUTOS;

    // Un grado de latitud mide unos 111 km. Redondeamos hacia abajo para que el recuadro
    // sea un poco más grande y no deje fuera ningún aviso
    private static final double METROS_POR_GRADO = 111000;

    /**
     * Rechaza los avisos pendientes de más de 10 minutos.
     *
     * @return número de avisos caducados
     */
    public int caducarPendientes() {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "UPDATE public.notificaciones SET estado_validacion = 'RECHAZADO' " +
                "WHERE estado_validacion = 'PENDIENTE' AND fecha < " + HACE_10_MINUTOS;

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            return pst.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron caducar los avisos antiguos", ex);
        }
    }

    /**
     * Busca los avisos de los últimos 10 minutos cerca de un punto.
     *
     * @param latitud latitud del punto, en grados
     * @param longitud longitud del punto, en grados
     * @param metros distancia máxima (sin incluirla)
     * @return avisos encontrados, del más antiguo al más nuevo
     */
    public ArrayList<NotificacionEstado> getRecientesCerca(double latitud, double longitud, double metros) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = SELECT_RECIENTES +
                " AND latitud BETWEEN ? AND ? AND longitud BETWEEN ? AND ? ORDER BY fecha, id";
        ArrayList<NotificacionEstado> cercanos = new ArrayList<>();

        // 1) La base de datos descarta lo que está fuera de un recuadro alrededor del punto.
        //    Un grado de longitud mide menos que uno de latitud, por eso se divide por el coseno
        double margenLat = metros / METROS_POR_GRADO;
        double margenLon = margenLat / Math.cos(Math.toRadians(latitud));

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setDouble(1, latitud - margenLat);
            pst.setDouble(2, latitud + margenLat);
            pst.setDouble(3, longitud - margenLon);
            pst.setDouble(4, longitud + margenLon);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    // 2) De los que quedan, nos quedamos con los que están cerca de verdad
                    NotificacionEstado aviso = leerAviso(rs);
                    if (Distancia.distanciaMetros(latitud, longitud,
                            aviso.getLatitud(), aviso.getLongitud()) < metros) {
                        cercanos.add(aviso);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron buscar los avisos cercanos", ex);
        }
        return cercanos;
    }

    /**
     * Devuelve todos los avisos de los últimos 10 minutos.
     *
     * @return avisos, del más antiguo al más nuevo
     */
    public ArrayList<NotificacionEstado> getRecientes() {
        Connection con = ConnectionDAO.getInstance().getConnection();
        ArrayList<NotificacionEstado> avisos = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(SELECT_RECIENTES + " ORDER BY fecha, id");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                avisos.add(leerAviso(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron recuperar los avisos recientes", ex);
        }
        return avisos;
    }

    /**
     * Guarda un aviso nuevo. La fecha la pone la base de datos.
     *
     * @param aviso aviso que se guarda
     * @return id del aviso guardado
     */
    public int insertar(NotificacionEstado aviso) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "INSERT INTO public.notificaciones " +
                "(id_usuario, latitud, longitud, estado_notificado, estado_validacion, puntos_concedidos) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING id";

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, aviso.getIdUsuario());
            pst.setDouble(2, aviso.getLatitud());
            pst.setDouble(3, aviso.getLongitud());
            pst.setString(4, aviso.getEstadoNotificado().name());
            pst.setString(5, aviso.getEstadoValidacion().name());
            pst.setInt(6, aviso.getPuntosConcedidos());

            try (ResultSet rs = pst.executeQuery()) {
                rs.next();
                return rs.getInt("id");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo guardar el aviso", ex);
        }
    }

    /**
     * Cambia el estado y los puntos de un aviso, solo si sigue pendiente.
     * Así un aviso ya validado no puede volver a dar puntos.
     *
     * @param id id del aviso
     * @param estado estado nuevo
     * @param puntos puntos que da el aviso
     * @return true si se ha cambiado
     */
    public boolean cambiarEstado(int id, EstadoValidacion estado, int puntos) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "UPDATE public.notificaciones SET estado_validacion = ?, puntos_concedidos = ? " +
                "WHERE id = ? AND estado_validacion = 'PENDIENTE'";

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, estado.name());
            pst.setInt(2, puntos);
            pst.setInt(3, id);
            return pst.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo cambiar el estado del aviso " + id, ex);
        }
    }

    // Convierte la fila actual de la consulta en un objeto
    private NotificacionEstado leerAviso(ResultSet rs) throws SQLException {
        return new NotificacionEstado(
                rs.getInt("id"),
                rs.getInt("id_usuario"),
                rs.getDouble("latitud"),
                rs.getDouble("longitud"),
                EstadoPlaza.valueOf(rs.getString("estado_notificado")),
                rs.getTimestamp("fecha").toLocalDateTime(),
                EstadoValidacion.valueOf(rs.getString("estado_validacion")),
                rs.getInt("puntos_concedidos"));
    }
}
