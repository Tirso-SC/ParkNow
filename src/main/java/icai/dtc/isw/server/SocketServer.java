package icai.dtc.isw.server;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import icai.dtc.isw.configuration.PropertiesISW;
import icai.dtc.isw.controler.AparcamientoControler;
import icai.dtc.isw.controler.CustomerControler;
import icai.dtc.isw.controler.NotificacionControler;
import icai.dtc.isw.controler.PublicadorPlazas;
import icai.dtc.isw.domain.Customer;
import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.NotificacionEstado;
import icai.dtc.isw.message.Message;

public class SocketServer extends Thread {
    public static int port = Integer.parseInt(PropertiesISW.getInstance().getProperty("port"));

    // Es el mismo para todos los clientes: así el synchronized de notificarEstado
    // hace que los avisos se procesen de uno en uno
    // El publicador también es único, porque guarda las alertas suscritas
    private static final PublicadorPlazas publicador = new PublicadorPlazas();
    private static final NotificacionControler notificacionControler = new NotificacionControler(publicador);
    private static final AparcamientoControler aparcamientoControler = new AparcamientoControler(publicador);

    protected Socket socket;

    private SocketServer(Socket socket) {
        this.socket = socket;
        System.out.println("New client connected from " + socket.getInetAddress().getHostAddress());
        start();
    }

    public void run() {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = socket.getInputStream();
            out = socket.getOutputStream();

            ObjectInputStream objectInputStream = new ObjectInputStream(in);
            Message mensajeIn = (Message) objectInputStream.readObject();

            ObjectOutputStream objectOutputStream = new ObjectOutputStream(out);
            Message mensajeOut = new Message();
            HashMap<String, Object> session = mensajeIn.getSession();
            CustomerControler customerControler;

            try {
                switch (mensajeIn.getContext()) {
                    case "/getCustomers":
                        customerControler = new CustomerControler();
                        ArrayList<Customer> lista = new ArrayList<Customer>();
                        customerControler.getCustomers(lista);
                        mensajeOut.setContext("/getCustomersResponse");
                        session.put("Customer", lista);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/getCustomer":
                        int id = (int) session.get("id");
                        customerControler = new CustomerControler();
                        Customer cu = customerControler.getCustomer(id);
                        if (cu != null) {
                            System.out.println("id:" + cu.getId());
                        } else {
                            System.out.println("No encontrado en la base de datos");
                        }
    
                        mensajeOut.setContext("/getCustomerResponse");
                        session.put("Customer", cu);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/login":
                        String emailLogin = (String) session.get("email");
                        String passwordLogin = (String) session.get("password");
                        customerControler = new CustomerControler();
                        Customer cuLogin = customerControler.login(emailLogin, passwordLogin);
    
                        mensajeOut.setContext("/loginResponse");
                        session.remove("password"); // la contraseña no vuelve al cliente
                        session.put("Customer", cuLogin);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/registro":
                        String nombreRegistro = (String) session.get("nombre");
                        String emailRegistro = (String) session.get("email");
                        String passwordRegistro = (String) session.get("password");
                        customerControler = new CustomerControler();
                        String error = customerControler.registrar(nombreRegistro, emailRegistro, passwordRegistro);
    
                        mensajeOut.setContext("/registroResponse");
                        session.remove("password"); // la contraseña no vuelve al cliente
                        session.put("exito", error == null);
                        session.put("error", error);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/recuperar":
                        String emailRecuperar = (String) session.get("email");
                        customerControler = new CustomerControler();
                        String errorRecuperar = customerControler.recuperarContrasena(emailRecuperar);

                        mensajeOut.setContext("/recuperarResponse");
                        session.put("exito", errorRecuperar == null);
                        session.put("error", errorRecuperar);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/cambiarContrasena":
                        String emailCambio = (String) session.get("email");
                        String codigoCambio = (String) session.get("codigo");
                        String nuevaPassword = (String) session.get("password");
                        customerControler = new CustomerControler();
                        String errorCambio = customerControler.cambiarContrasena(emailCambio, codigoCambio, nuevaPassword);

                        mensajeOut.setContext("/cambiarContrasenaResponse");
                        session.remove("password"); // la contraseña no vuelve al cliente
                        session.put("exito", errorCambio == null);
                        session.put("error", errorCambio);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/aparcar":
                        int idAparcar = (int) session.get("idUsuario");
                        double lat = (double) session.get("latitud");
                        double lon = (double) session.get("longitud");
                        customerControler = new CustomerControler();

                        // Antes de aparcar comprobamos que el punto está en una calle.
                        // Se hace aquí, en el servidor, para que no se pueda saltar desde el cliente
                        String errorUbicacion = customerControler.validarUbicacionAparcar(lat, lon);
                        boolean okAparcar = false;
                        if (errorUbicacion == null) {
                            okAparcar = customerControler.aparcar(idAparcar, lat, lon);
                        } else {
                            session.put("error", errorUbicacion);
                        }

                        mensajeOut.setContext("/aparcarResponse");
                        session.put("exito", okAparcar);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/desaparcar":
                        int idDesaparcar = (int) session.get("idUsuario");
                        // Al terminar el aparcamiento se avisa a las alertas cercanas
                        boolean okDesaparcar = aparcamientoControler.desaparcar(idDesaparcar) != null;
    
                        mensajeOut.setContext("/desaparcarResponse");
                        session.put("exito", okDesaparcar);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/getAparcamientos":
                        customerControler = new CustomerControler();
                        String aparcamientos = customerControler.getAparcamientos();
                        mensajeOut.setContext("/getAparcamientosResponse");
                        session.put("aparcamientos", aparcamientos);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/getAparcamientoActivo":
                        int idUsuarioActivo = (int) session.get("idUsuario");
                        customerControler = new CustomerControler();
                        Map<String, Object> aparcamientoActivo =
                                customerControler.getAparcamientoActivo(idUsuarioActivo);
                        mensajeOut.setContext("/getAparcamientoActivoResponse");
                        session.putAll(aparcamientoActivo);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/infoBarrio":
                        double latBarrio = (double) session.get("latitud");
                        double lonBarrio = (double) session.get("longitud");
                        customerControler = new CustomerControler();
                        // Devuelve barrio, distrito, totalPlazas, plazasVerdes, plazasAzules,
                        // plazasOtras y cochesAparcados; o solo "error" si no hay plazas SER cerca
                        HashMap<String, Object> infoBarrio = customerControler.infoBarrio(latBarrio, lonBarrio);
                        mensajeOut.setContext("/infoBarrioResponse");
                        session.putAll(infoBarrio);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;
    
                    case "/notificarEstado":
                        int idAviso = (int) session.get("idUsuario");
                        double latAviso = (double) session.get("latitud");
                        double lonAviso = (double) session.get("longitud");
                        EstadoPlaza estadoAviso = EstadoPlaza.valueOf((String) session.get("estado"));
                        // Devuelve exito, mensaje y, si el aviso queda validado, puntosGanados
                        HashMap<String, Object> resultadoAviso =
                                notificacionControler.notificarEstado(idAviso, latAviso, lonAviso, estadoAviso);

                        mensajeOut.setContext("/notificarEstadoResponse");
                        session.putAll(resultadoAviso);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/getAvisosRecientes":
                        // Solo se envía lo que necesita el mapa, no quién ha hecho cada aviso
                        ArrayList<HashMap<String, Object>> avisos = new ArrayList<>();
                        for (NotificacionEstado aviso : notificacionControler.getAvisosRecientes()) {
                            HashMap<String, Object> datosAviso = new HashMap<>();
                            datosAviso.put("latitud", aviso.getLatitud());
                            datosAviso.put("longitud", aviso.getLongitud());
                            datosAviso.put("estadoNotificado", aviso.getEstadoNotificado().name());
                            datosAviso.put("estadoValidacion", aviso.getEstadoValidacion().name());
                            avisos.add(datosAviso);
                        }

                        mensajeOut.setContext("/getAvisosRecientesResponse");
                        session.put("avisos", avisos);
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/getPlazasLibres":
                        mensajeOut.setContext("/getPlazasLibresResponse");
                        session.put("plazas", aparcamientoControler.getPlazasLibresCerca(
                                (double) session.get("latitud"), (double) session.get("longitud")));
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/crearAlerta":
                        mensajeOut.setContext("/crearAlertaResponse");
                        try {
                            session.put("alerta", notificacionControler.crearAlerta((int) session.get("idUsuario"),
                                    (double) session.get("latitud"), (double) session.get("longitud"),
                                    (int) session.get("radio")));
                        } catch (IllegalArgumentException ex) {
                            session.put("error", ex.getMessage());
                        }
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/desactivarAlerta":
                        mensajeOut.setContext("/desactivarAlertaResponse");
                        session.put("exito", notificacionControler.desactivarAlerta(
                                (int) session.get("idUsuario"), (int) session.get("idAlerta")));
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/getAvisosPendientes":
                        // Lo pide el cliente cada 30 segundos
                        mensajeOut.setContext("/getAvisosPendientesResponse");
                        session.put("avisos", notificacionControler.getAvisosPendientes(
                                (int) session.get("idUsuario")));
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    case "/leerAvisos":
                        // Lo pide la pantalla de avisos: los avisos quedan leídos
                        int idAvisos = (int) session.get("idUsuario");
                        mensajeOut.setContext("/leerAvisosResponse");
                        session.put("alertas", notificacionControler.getAlertas(idAvisos));
                        session.put("avisos", notificacionControler.leerAvisos(idAvisos));
                        mensajeOut.setSession(session);
                        objectOutputStream.writeObject(mensajeOut);
                        break;

                    default:
                        System.out.println("\nParámetro no encontrado");
                        enviarError(objectOutputStream, "Petición desconocida: " + mensajeIn.getContext());
                        break;
                }
            } catch (RuntimeException ex) {
                // Si algo falla (por ejemplo la base de datos), avisamos al cliente
                // en vez de cerrar sin contestar, que el cliente confundiría con "no hay conexión"
                ex.printStackTrace();
                enviarError(objectOutputStream, "Error en el servidor: " + ex.getMessage());
            }

        } catch (IOException ex) {
            System.out.println("Unable to get streams from client");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } finally {
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null) socket.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    // Envía al cliente un mensaje "/errorServidor" con la explicación del fallo
    private void enviarError(ObjectOutputStream salida, String texto) throws IOException {
        Message mensajeError = new Message();
        mensajeError.setContext("/errorServidor");
        mensajeError.getSession().put("errorServidor", texto);
        salida.writeObject(mensajeError);
    }

    public static void main(String[] args) {
        System.out.println("SocketServer Example - Listening port " + port);
        try {
            System.out.println("Alertas activas: " + notificacionControler.suscribirAlertasGuardadas());
        } catch (RuntimeException ex) {
            System.err.println("No se han podido cargar las alertas guardadas. "
                    + "Reinicia el servidor cuando funcione la base de datos: " + ex.getMessage());
        }
        ServerSocket server = null;
        try {
            server = new ServerSocket(port);
            while (true) {
                new SocketServer(server.accept());
            }
        } catch (IOException ex) {
            System.out.println("Unable to start server.");
        } finally {
            try {
                if (server != null)
                    server.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }
}