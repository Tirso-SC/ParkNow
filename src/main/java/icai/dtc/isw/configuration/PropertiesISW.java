package icai.dtc.isw.configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Properties;

/**
 * Configuración de la aplicación (cliente y servidor).
 *
 * Los valores se leen en este orden, y cada uno sobrescribe al anterior:
 * 1. properties.xml dentro del jar (valores por defecto, sin contraseñas).
 * 2. parknow.properties en la carpeta desde la que se ejecuta el jar (opcional),
 *    para cambiar por ejemplo el host del servidor sin recompilar.
 * 3. Variables de entorno: DB_URL, DB_USER, DB_PASSWORD, PARKNOW_HOST, PARKNOW_PORT.
 * 4. Propiedades de sistema con el mismo nombre de clave (java -Dhost=... -jar ...).
 */
public class PropertiesISW extends Properties {

	private static final long serialVersionUID = 1L;
	private static PropertiesISW prop;
	private static final String path = "properties.xml";
	private static final String FICHERO_EXTERNO = "parknow.properties";

	/** Clave de configuración -> variable de entorno que la sobrescribe. */
	private static final Map<String, String> VARIABLES_ENTORNO = Map.of(
			"ddbb.connection", "DB_URL",
			"ddbb.user", "DB_USER",
			"ddbb.password", "DB_PASSWORD",
			"host", "PARKNOW_HOST",
			"port", "PARKNOW_PORT");

	private PropertiesISW() {
		cargarDelJar();
		cargarFicheroExterno();
		aplicarEntornoYSistema();
	}

	private void cargarDelJar() {
		try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("No se encuentra " + path + " en el classpath");
			}
			this.loadFromXML(in);
		} catch (IOException e) {
			throw new IllegalStateException("No se pudo leer " + path, e);
		}
	}

	private void cargarFicheroExterno() {
		Path fichero = Paths.get(FICHERO_EXTERNO);
		if (!Files.isRegularFile(fichero)) {
			return;
		}
		try (InputStream in = new FileInputStream(fichero.toFile())) {
			this.load(in);
		} catch (IOException e) {
			System.err.println("No se pudo leer " + fichero.toAbsolutePath() + ": " + e.getMessage());
		}
	}

	private void aplicarEntornoYSistema() {
		for (Map.Entry<String, String> entrada : VARIABLES_ENTORNO.entrySet()) {
			String valorEntorno = System.getenv(entrada.getValue());
			if (valorEntorno != null && !valorEntorno.isBlank()) {
				setProperty(entrada.getKey(), valorEntorno);
			}
			String valorSistema = System.getProperty(entrada.getKey());
			if (valorSistema != null && !valorSistema.isBlank()) {
				setProperty(entrada.getKey(), valorSistema);
			}
		}
	}

	public static synchronized PropertiesISW getInstance() {
		if (prop == null) {
			prop = new PropertiesISW();
		}
		return prop;
	}

}
