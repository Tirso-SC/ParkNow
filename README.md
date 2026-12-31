# 🚗 ParkNow

**ParkNow** es una aplicación de escritorio diseñada para facilitar la búsqueda y gestión de estacionamiento en Madrid. Permite a los usuarios autenticarse, consultar en tiempo real las plazas libres en el mapa, validar si una ubicación corresponde a una zona de estacionamiento regulado (SER) y registrar la entrada o salida de su vehículo.

---

## ✨ Funcionalidades principales

* **Autenticación de usuarios:** Sistema de inicio de sesión, registro de cuentas y recuperación de la contraseña con un código enviado por correo.
* **Mapa interactivo en tiempo real:** Visualización cartográfica (OpenStreetMap) con pines diferenciados por colores:
  * 🟢 **Libre:** Última liberación comunicada; la plaza puede haberse ocupado después.
  * 🔴 **Ocupada:** Plaza utilizada por otro conductor.
  * 🔵 **La mía:** Ubicación activa del vehículo del usuario actual.
* **Validación de zona regulada (SER):** Control de restricciones que impide aparcar fuera de los límites autorizados (si seleccionas un punto no habilitado, la app te avisa con el mensaje: *"Ese punto no está en una calle con plazas SER. Elige otro punto"*).
* **Gestión de estancia:**
  * Selección de plaza manual por clic o mediante coordenadas (latitud/longitud).
  * Botón **"He aparcado aquí"**, con confirmación del punto y comprobación de que no hay otro coche registrado a menos de 5 m.
  * Indicador del estado actual con registro de hora exacta (*"Aparcado desde las HH:mm [Activo]"*).
  * Finalización de la estancia mediante el botón **"Ya me he marchado"**.
* **Avisos de estado y puntos:** Al avisar de que una plaza está libre u ocupada, el aviso queda pendiente hasta que otro conductor lo confirma; entonces cada uno gana 10 puntos.
* **Ranking:** Puntos y nivel propios (Novato, Colaborador, Experto o Leyenda) y los 10 conductores con más puntos.
* **Alertas:** Notificación en el escritorio cuando se libera una plaza dentro del radio elegido.
* **Navegación rápida:** Botón para centrar la vista en el mapa de Madrid y filtro para consultar plazas por zona/barrio.

---

## 🛠️ Tecnologías utilizadas

* **Lenguaje & GUI:** Java 17 (Swing)
* **Base de datos:** PostgreSQL
* **Gestor de dependencias:** Apache Maven
* **Mapas:** Integración OpenStreetMap
* **CI/CD & Calidad:** GitHub Actions, Jenkins & Qodana


---

## 🚀 Cómo ejecutarlo

### Usuarios: solo el cliente
1. Instala **Java 17 o superior** (por ejemplo, [Eclipse Temurin](https://adoptium.net/)).
2. Descarga `client_isw.jar` de la [última versión publicada](https://github.com/Tirso-SC/ParkNow/releases/latest) y ábrelo con doble clic o con `java -jar client_isw.jar`.

El cliente se conecta al servidor de ParkNow en AWS. No hace falta instalar nada más.

### Equipo: servidor en AWS (EC2)
El servidor (`server_isw.jar`) escucha en el puerto **8081** y es el único que se conecta a PostgreSQL. La contraseña de la base de datos **no** está en el código: se pasa con la variable de entorno `DB_PASSWORD`.

```bash
mvn package -DskipTests                   # genera target/server_isw.jar y target/client_isw.jar
docker build -t parknow-server .
docker run -d -p 8081:8081 -e DB_PASSWORD=... --restart unless-stopped --name parknow parknow-server
```

En el Security Group de la EC2 tienen que estar abiertos el puerto **8081** (para cualquier IP, para los clientes) y el **5432** (para el servidor y para quien ejecute los tests).

### Configuración
Los valores por defecto están en `src/main/resources/properties.xml`. Se pueden sobrescribir sin recompilar, de menor a mayor prioridad:

| Clave             | Variable de entorno | Para qué sirve                        |
|-------------------|---------------------|---------------------------------------|
| `host`            | `PARKNOW_HOST`      | Dirección del servidor (cliente)      |
| `port`            | `PARKNOW_PORT`      | Puerto del servidor                   |
| `ddbb.connection` | `DB_URL`            | URL JDBC de PostgreSQL (servidor)     |
| `ddbb.user`       | `DB_USER`           | Usuario de la base de datos           |
| `ddbb.password`   | `DB_PASSWORD`       | Contraseña de la base de datos        |

1. Un fichero `parknow.properties` en la carpeta desde la que se ejecuta el jar (por ejemplo, `host=127.0.0.1`).
2. La variable de entorno de la tabla.
3. Una propiedad de sistema: `java -Dhost=127.0.0.1 -jar client_isw.jar`.

Para desarrollar en local: arranca el servidor con `DB_PASSWORD` definida y el cliente con `-Dhost=127.0.0.1`.

El fichero `parknow.properties` está en `.gitignore`. Para crearlo, copia `parknow.example.properties` y pon la contraseña.

### Base de datos
Las tablas están en `db/esquema.sql`. Para trabajar con una base de datos propia:

```bash
docker run -d -p 5432:5432 -e POSTGRES_DB=parknow -e POSTGRES_PASSWORD=parknow --name parknow-db postgres:18
psql -h localhost -U postgres -d parknow -f db/esquema.sql
```

Después, define `DB_URL=jdbc:postgresql://localhost:5432/parknow`, `DB_USER=postgres` y `DB_PASSWORD=parknow`.

### Tests y CI
* **GitHub Actions** pasa los tests en cada Pull Request con una base de datos temporal creada a partir de `db/esquema.sql`. Al actualizar `production`, además, genera `server_isw.jar` y `client_isw.jar` y los publica en [Releases](https://github.com/Tirso-SC/ParkNow/releases).
* **Jenkins** pasa los tests contra la base de datos de develop, con la contraseña guardada en la credencial `parknow-db-password` (tipo *Secret text*).
* **En local**, `mvn test` usa la base de datos configurada en `parknow.properties` o en las variables de entorno.

