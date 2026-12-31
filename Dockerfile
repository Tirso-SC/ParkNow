# Imagen base con Java 17 (la imagen openjdk está obsoleta)
FROM eclipse-temurin:17-jre

# Establece el directorio de trabajo en /app
WORKDIR /app

# Copia el JAR en el contenedor
COPY target/server_isw.jar server_isw.jar

# Exponer el puerto 8081.
EXPOSE 8081

# Comando para ejecutar la aplicación.
# La contraseña de la base de datos se pasa al arrancar el contenedor:
#   docker run -d -p 8081:8081 -e DB_PASSWORD=... --restart unless-stopped parknow-server
CMD ["java", "-jar", "server_isw.jar"]
