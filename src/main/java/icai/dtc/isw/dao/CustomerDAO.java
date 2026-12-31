package icai.dtc.isw.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import icai.dtc.isw.domain.Customer;
import icai.dtc.isw.domain.NivelUsuario;

public class CustomerDAO {

    public void getClientes(ArrayList<Customer> lista) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        try (PreparedStatement pst = con.prepareStatement("SELECT id, nombre FROM public.usuarios");
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                lista.add(new Customer(rs.getString("id"), rs.getString("nombre")));
            }

        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron recuperar los usuarios de la base de datos", ex);
        }
    }

    public Customer getCliente(int id) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        Customer cu = null;
        String consulta = "SELECT id, nombre, puntos, nivel FROM public.usuarios WHERE id = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setInt(1, id);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    cu = leerConPuntos(rs);
                }
            }

        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo recuperar el usuario con id " + id, ex);
        }
        return cu;
    }

    // Busca el usuario por nombre y, si no existe en la base de datos, lo crea automáticamente
    public Customer getClientePorNombre(String nombre) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        Customer cu = null;
        String consulta = "SELECT id, nombre FROM public.usuarios WHERE nombre = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, nombre);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    cu = new Customer(rs.getString("id"), rs.getString("nombre"));
                } else {
                    String sqlInsert = "INSERT INTO public.usuarios (nombre) VALUES (?) RETURNING id, nombre";
                    try (PreparedStatement pstIns = con.prepareStatement(sqlInsert)) {
                        pstIns.setString(1, nombre);
                        try (ResultSet rsIns = pstIns.executeQuery()) {
                            if (rsIns.next()) {
                                cu = new Customer(rsIns.getString("id"), rsIns.getString("nombre"));
                            }
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo recuperar o crear el usuario con nombre " + nombre, ex);
        }
        return cu;
    }

    // Devuelve true si ya hay un usuario registrado con ese email
    public boolean existeEmail(String email) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = "SELECT id FROM public.usuarios WHERE email = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, email);

            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo comprobar el email " + email, ex);
        }
    }

    // Devuelve true si ya hay un usuario registrado con ese nombre
    public boolean existeNombre(String nombre) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = "SELECT id FROM public.usuarios WHERE nombre = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, nombre);

            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo comprobar el nombre " + nombre, ex);
        }
    }

    // Inserta un usuario nuevo. Recibe la contraseña ya cifrada (hash), nunca la original
    public boolean registrarCliente(String nombre, String email, String passwordHash) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "INSERT INTO public.usuarios (nombre, email, contrasena) VALUES (?, ?, ?)";

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, nombre);
            pst.setString(2, email);
            pst.setString(3, passwordHash);
            return pst.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // Busca un usuario con ese email y ese hash de contraseña. Si no hay ninguno devuelve null
    public Customer login(String email, String passwordHash) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        Customer cu = null;
        String consulta = "SELECT id, nombre, email FROM public.usuarios WHERE email = ? AND contrasena = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, email);
            pst.setString(2, passwordHash);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    cu = new Customer(rs.getString("id"), rs.getString("nombre"), rs.getString("email"));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo hacer login con el email " + email, ex);
        }
        return cu;
    }

    // Código de PostgreSQL cuando un INSERT incumple un índice único
    private static final String VALOR_DUPLICADO = "23505";

    // Guarda un aparcamiento nuevo. Devuelve false si el usuario ya tenía otro activo:
    // la base de datos solo admite uno por usuario
    public boolean aparcarCoche(int idUsuario, double latitud, double longitud) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "INSERT INTO public.aparcamientos (id_usuario, latitud, longitud) VALUES (?, ?, ?)";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            pst.setDouble(2, latitud);
            pst.setDouble(3, longitud);
            return pst.executeUpdate() > 0;
        } catch (SQLException ex) {
            if (VALOR_DUPLICADO.equals(ex.getSQLState())) {
                return false;
            }
            throw new IllegalStateException("No se pudo guardar el aparcamiento del usuario " + idUsuario, ex);
        }
    }

    // Poner la hora de salida al marcharse
    public boolean desaparcarCoche(int idUsuario) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "UPDATE public.aparcamientos SET hora_fin = CURRENT_TIMESTAMP " +
                "WHERE id_usuario = ? AND hora_fin IS NULL";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            return pst.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public Map<String, Object> getAparcamientoActivo(int idUsuario) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "SELECT latitud, longitud, hora_inicio FROM public.aparcamientos " +
                "WHERE id_usuario = ? AND hora_fin IS NULL ORDER BY hora_inicio DESC LIMIT 1";
        Map<String, Object> aparcamiento = new HashMap<>();

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    aparcamiento.put("latitud", rs.getDouble("latitud"));
                    aparcamiento.put("longitud", rs.getDouble("longitud"));
                    aparcamiento.put("horaInicio", rs.getTimestamp("hora_inicio").toString());
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo recuperar el aparcamiento del usuario " + idUsuario, ex);
        }
        return aparcamiento;
    }

    // Coches aparcados ahora y plazas que se han liberado en los últimos 10 minutos
    public String getAparcamientos() {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "SELECT latitud, longitud, hora_inicio, hora_fin " +
                "FROM public.aparcamientos " +
                "WHERE hora_fin IS NULL OR hora_fin >= now() - interval '10 minutes' " +
                "ORDER BY hora_inicio DESC";
        String texto = "";

        try (PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                if (rs.getTimestamp("hora_fin") == null) {
                    texto += "Coche aparcado en (" + rs.getDouble("latitud") + ", "
                            + rs.getDouble("longitud") + ") desde "
                            + rs.getTimestamp("hora_inicio") + "\n";
                } else {
                    texto += "Aparcamiento libre en (" + rs.getDouble("latitud") + ", "
                            + rs.getDouble("longitud") + ") desde "
                            + rs.getTimestamp("hora_fin") + "\n";
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return texto;
    }

    // Devuelve las coordenadas de los coches que están aparcados ahora (sin hora de salida).
    // Cada elemento de la lista es un array {latitud, longitud}
    public ArrayList<double[]> getCochesAparcadosAhora() {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "SELECT latitud, longitud FROM public.aparcamientos WHERE hora_fin IS NULL";
        ArrayList<double[]> coches = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                coches.add(new double[]{rs.getDouble("latitud"), rs.getDouble("longitud")});
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron recuperar los coches aparcados", ex);
        }
        return coches;
    }

    // ---------- Recuperar contraseña ----------

    // Busca el usuario que tiene ese correo. Devuelve null si no hay ninguno
    public Customer buscarPorEmail(String email) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        Customer cu = null;
        String consulta = "SELECT id, nombre, email FROM public.usuarios WHERE email = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, email);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    cu = new Customer(rs.getString("id"), rs.getString("nombre"), rs.getString("email"));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo buscar el usuario con el email " + email, ex);
        }
        return cu;
    }

    // Guarda un código de recuperación nuevo para el usuario, que caduca a los 15 minutos.
    // La hora de caducidad la calcula la base de datos para no depender de la hora del servidor
    public boolean guardarCodigo(int idUsuario, String codigo) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "INSERT INTO public.codigos_recuperacion (id_usuario, codigo, fecha_caducidad, usado) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP + INTERVAL '15 minutes', false)";

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            pst.setString(2, codigo);
            return pst.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // Comprueba que el código es de ese correo, que no ha caducado y que no se ha usado ya
    public boolean comprobarCodigo(String email, String codigo) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = "SELECT c.id FROM public.codigos_recuperacion c " +
                "JOIN public.usuarios u ON u.id = c.id_usuario " +
                "WHERE u.email = ? AND c.codigo = ? AND c.usado = false " +
                "AND c.fecha_caducidad > CURRENT_TIMESTAMP";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setString(1, email);
            pst.setString(2, codigo);

            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo comprobar el código del email " + email, ex);
        }
    }

    // Guarda el hash de la contraseña nueva y marca como usados los códigos del usuario,
    // para que el mismo código no se pueda volver a utilizar
    public boolean cambiarContrasena(String email, String passwordHash) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sqlContrasena = "UPDATE public.usuarios SET contrasena = ? WHERE email = ?";
        String sqlCodigos = "UPDATE public.codigos_recuperacion SET usado = true " +
                "WHERE usado = false AND id_usuario = (SELECT id FROM public.usuarios WHERE email = ?)";

        try (PreparedStatement pstContrasena = con.prepareStatement(sqlContrasena);
             PreparedStatement pstCodigos = con.prepareStatement(sqlCodigos)) {
            pstContrasena.setString(1, passwordHash);
            pstContrasena.setString(2, email);
            boolean cambiada = pstContrasena.executeUpdate() > 0;

            pstCodigos.setString(1, email);
            pstCodigos.executeUpdate();
            return cambiada;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // ---------- Puntos de colaboración ----------

    /**
     * Devuelve los puntos de un usuario.
     *
     * @param idUsuario id del usuario
     * @return puntos actuales, o 0 si el usuario no existe
     */
    public int getPuntos(int idUsuario) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = "SELECT puntos FROM public.usuarios WHERE id = ?";

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setInt(1, idUsuario);

            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getInt("puntos") : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron leer los puntos del usuario " + idUsuario, ex);
        }
    }

    /**
     * Suma puntos a un usuario y guarda su nivel.
     *
     * @param idUsuario id del usuario
     * @param puntos puntos que se suman
     * @param nivel nivel que tiene con los puntos ya sumados
     */
    public void sumarPuntos(int idUsuario, int puntos, NivelUsuario nivel) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String sql = "UPDATE public.usuarios SET puntos = COALESCE(puntos, 0) + ?, nivel = ? WHERE id = ?";

        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, puntos);
            pst.setString(2, nivel.name());
            pst.setInt(3, idUsuario);
            pst.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron sumar los puntos al usuario " + idUsuario, ex);
        }
    }

    /**
     * Devuelve los usuarios con más puntos. No incluye su correo.
     *
     * @param limite número máximo de usuarios
     * @return usuarios de más a menos puntos; los empates, por orden alfabético
     */
    public ArrayList<Customer> getRanking(int limite) {
        Connection con = ConnectionDAO.getInstance().getConnection();
        String consulta = "SELECT id, nombre, puntos, nivel FROM public.usuarios " +
                "ORDER BY puntos DESC, nombre LIMIT ?";
        ArrayList<Customer> ranking = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(consulta)) {
            pst.setInt(1, limite);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    ranking.add(leerConPuntos(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo consultar el ranking", ex);
        }
        return ranking;
    }

    private Customer leerConPuntos(ResultSet rs) throws SQLException {
        return new Customer(rs.getString("id"), rs.getString("nombre"),
                rs.getInt("puntos"), NivelUsuario.valueOf(rs.getString("nivel")));
    }

    public static void main(String[] args) {
        CustomerDAO customerDAO = new CustomerDAO();
        ArrayList<Customer> lista = new ArrayList<>();
        customerDAO.getClientes(lista);

        for (Customer customer : lista) {
            System.out.println("He leído el id: " + customer.getId() + " con nombre: " + customer.getName());
        }
    }
}
