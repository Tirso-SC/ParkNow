package icai.dtc.isw.dao;

import java.sql.*;

import icai.dtc.isw.configuration.PropertiesISW;

public class ConnectionDAO {
	private static ConnectionDAO connectionDAO;
	private Connection con;
	
	private ConnectionDAO() {
		conectar();
	}

	private void conectar() {
		String url = PropertiesISW.getInstance().getProperty("ddbb.connection");
        String user = PropertiesISW.getInstance().getProperty("ddbb.user");
        String password = PropertiesISW.getInstance().getProperty("ddbb.password");
        // La contraseña ya no va en properties.xml: el servidor la recibe por la variable de entorno DB_PASSWORD
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Falta la contraseña de la base de datos: define la variable de entorno DB_PASSWORD");
        }
	    try {
	    	con = DriverManager.getConnection(url, user, password);
	    }catch (SQLException ex) {
            throw new IllegalStateException(
                    "No se pudo conectar con la base de datos usando " + url, ex);
        }
	}
	
	public static synchronized ConnectionDAO getInstance() {
		if (connectionDAO == null) {
			connectionDAO=new ConnectionDAO();
		}
		return connectionDAO;
	}
	
	// La base de datos cierra las conexiones que llevan mucho tiempo sin usarse.
	// Si la nuestra se ha cerrado, abrimos una nueva antes de devolverla.
	public synchronized Connection getConnection() {
		try {
			if (con == null || !con.isValid(2)) {
				conectar();
			}
		} catch (SQLException ex) {
			conectar();
		}
		return con;
	}

    public static void main(String[] args) {

        String url = PropertiesISW.getInstance().getProperty("ddbb.connection");
        String user = PropertiesISW.getInstance().getProperty("ddbb.user");
        String password = PropertiesISW.getInstance().getProperty("ddbb.password");

        try (Connection con = DriverManager.getConnection(url, user, password);
			 PreparedStatement pst = con.prepareStatement("SELECT * FROM usuarios");
			 ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
            
                System.out.print(rs.getString(1));
                System.out.print(": ");
                System.out.println(rs.getString(2));
            }

        } catch (SQLException ex) {

            System.out.println(ex.getMessage());
        }
    }
}