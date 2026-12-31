package icai.dtc.isw.ui;

import icai.dtc.isw.client.Client;
import icai.dtc.isw.domain.AlertaPlaza;
import icai.dtc.isw.domain.AvisoPlaza;
import icai.dtc.isw.domain.Customer;
import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.PlazaLibre;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

public class JVentana extends JFrame {

    // Colores al estilo Apple: si se cambia uno aquí, cambia en todas las pantallas
    static final Color AZUL = new Color(0, 113, 227);
    private static final Color AZUL_OSCURO = new Color(0, 94, 190);
    static final Color FONDO = new Color(245, 245, 247);
    private static final Color GRIS_BOTON = new Color(232, 232, 237);
    private static final Color GRIS_BOTON_OSCURO = new Color(218, 218, 224);
    static final Color TEXTO = new Color(29, 29, 31);
    static final Color TEXTO_SUAVE = new Color(134, 134, 139);
    private static final Color DESACTIVADO = new Color(238, 238, 240);
    private static final Color VERDE = new Color(52, 199, 89);
    private static final Color NARANJA = new Color(255, 149, 0);
    private static final Color ROJO = new Color(255, 59, 48);

    // Fuente parecida a la de Apple: se usa la primera que esté instalada en el ordenador
    static final String FUENTE = elegirFuente();

    private static String elegirFuente() {
        List<String> instaladas = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        String[] preferidas = {"SF Pro Text", "Helvetica Neue", "Segoe UI", "Arial"};
        for (String fuente : preferidas) {
            if (instaladas.contains(fuente)) {
                return fuente;
            }
        }
        return "SansSerif";
    }

    // Coordenadas que salen escritas al abrir la aplicación, antes de elegir un punto
    private static final String LATITUD_INICIAL = "40.41680";
    private static final String LONGITUD_INICIAL = "-3.70380";

    // Tipos de aviso: cada uno tiene su color y su símbolo
    private enum TipoAviso { ERROR, AVISO, EXITO }

    private CardLayout cardLayout;
    private JPanel pnlContenedorPrincipal;

    // Componentes Login
    private JTextField txtCorreo;
    private JPasswordField txtPassword;

    // Componentes Registro
    private JTextField txtRegNombre;
    private JTextField txtRegCorreo;
    private JPasswordField txtRegPassword;
    private JPasswordField txtRegPassword2;

    // Componentes Recuperar contraseña
    private JTextField txtRecCorreo;
    private JTextField txtRecCodigo;
    private JPasswordField txtRecPassword;
    private JPasswordField txtRecPassword2;

    // Componentes Aparcar
    private JLabel lblSaludo;
    private JTextField txtLatitud;
    private JTextField txtLongitud;
    private JButton btnAparcar;
    private JLabel lblEstadoTexto;
    private JButton btnDesaparcar;
    private JLabel lblInfoZona;
    private MadridMapPanel mapaMadrid;

    // Alertas de plaza liberada
    private JButton btnAvisos;
    private NotificadorEscritorio notificador;

    // Usuario activo en la sesión
    private Customer usuarioActual;
    private boolean estaAparcado = false;
    private String horaAparcado = "";

    public static void main(String[] args) {
        new JVentana();
    }

    public JVentana() {
        super("ParkNow");

        cardLayout = new CardLayout();
        pnlContenedorPrincipal = new JPanel(cardLayout);

        pnlContenedorPrincipal.add(crearPanelLogin(), "PANTALLA_LOGIN");
        pnlContenedorPrincipal.add(crearPanelRegistro(), "PANTALLA_REGISTRO");
        // Va dentro de un scroll porque es la pantalla con más campos y en ventanas bajas no cabría
        JScrollPane scrollRecuperar = new JScrollPane(crearPanelRecuperar());
        scrollRecuperar.setBorder(null);
        pnlContenedorPrincipal.add(scrollRecuperar, "PANTALLA_RECUPERAR");
        JScrollPane scrollAparcar = new JScrollPane(crearPanelAparcar());
        scrollAparcar.setBorder(null);
        scrollAparcar.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pnlContenedorPrincipal.add(scrollAparcar, "PANTALLA_APARCAR");

        this.setContentPane(pnlContenedorPrincipal);
        this.setSize(1120, 760);
        this.setMinimumSize(new Dimension(980, 680));
        this.setResizable(true);
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setVisible(true);

        cardLayout.show(pnlContenedorPrincipal, "PANTALLA_LOGIN");
    }

    // ---------------------------------------------------------------
    // Pantalla de login
    // ---------------------------------------------------------------

    private JPanel crearPanelLogin() {
        JPanel tarjeta = crearTarjetaFormulario("Bienvenido de nuevo", "Inicia sesión para encontrar aparcamiento en Madrid.");

        txtCorreo = new JTextField();
        anadirCampo(tarjeta, "Correo electrónico", txtCorreo);

        txtPassword = new JPasswordField();
        anadirCampo(tarjeta, "Contraseña", txtPassword);
        tarjeta.add(Box.createVerticalStrut(6));

        JButton btnEntrar = crearBoton("Entrar", true);
        anadirBotonAncho(tarjeta, btnEntrar);
        btnEntrar.addActionListener(e -> iniciarSesion());

        // Pulsar Enter en cualquiera de los dos campos es lo mismo que pulsar "Entrar"
        txtCorreo.addActionListener(e -> btnEntrar.doClick());
        txtPassword.addActionListener(e -> btnEntrar.doClick());

        tarjeta.add(Box.createVerticalStrut(14));
        JButton btnIrRegistro = crearBotonEnlace("¿No tienes cuenta? Regístrate");
        btnIrRegistro.addActionListener(e -> cardLayout.show(pnlContenedorPrincipal, "PANTALLA_REGISTRO"));
        tarjeta.add(btnIrRegistro);

        tarjeta.add(Box.createVerticalStrut(8));
        JButton btnIrRecuperar = crearBotonEnlace("¿Olvidaste tu contraseña?");
        btnIrRecuperar.addActionListener(e -> cardLayout.show(pnlContenedorPrincipal, "PANTALLA_RECUPERAR"));
        tarjeta.add(btnIrRecuperar);

        return centrarEnPantalla(tarjeta);
    }

    private void iniciarSesion() {
        String email = txtCorreo.getText().trim();
        String password = new String(txtPassword.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            mostrarAviso(TipoAviso.AVISO, "Faltan datos", "Escribe tu correo y tu contraseña.");
            return;
        }
        if (!email.contains("@") || !email.contains(".")) {
            mostrarAviso(TipoAviso.AVISO, "Correo no válido", "Revisa que el correo esté bien escrito.");
            return;
        }

        try {
            Client cliente = new Client();
            HashMap<String, Object> session = new HashMap<>();
            session.put("email", email);
            session.put("password", password);
            session = cliente.sentMessage("/login", session);

            usuarioActual = (Customer) session.get("Customer");

            if (usuarioActual != null) {
                txtPassword.setText("");
                lblSaludo.setText("Hola, " + usuarioActual.getName());
                cardLayout.show(pnlContenedorPrincipal, "PANTALLA_APARCAR");
                cargarAparcamientosEnMapa();
                cargarMiAparcamiento();
                notificador.iniciar(Integer.parseInt(usuarioActual.getId()));
            } else {
                mostrarAviso(TipoAviso.ERROR, "No se ha podido iniciar sesión", "Correo o contraseña incorrectos.");
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // ---------------------------------------------------------------
    // Pantalla de registro
    // ---------------------------------------------------------------

    private JPanel crearPanelRegistro() {
        JPanel tarjeta = crearTarjetaFormulario("Crear cuenta", "Regístrate en unos segundos y empieza a aparcar.");

        txtRegNombre = new JTextField();
        anadirCampo(tarjeta, "Nombre", txtRegNombre);

        txtRegCorreo = new JTextField();
        anadirCampo(tarjeta, "Correo electrónico", txtRegCorreo);

        txtRegPassword = new JPasswordField();
        anadirCampo(tarjeta, "Contraseña (mínimo 8 caracteres)", txtRegPassword);

        txtRegPassword2 = new JPasswordField();
        anadirCampo(tarjeta, "Repetir contraseña", txtRegPassword2);
        tarjeta.add(Box.createVerticalStrut(6));

        JButton btnRegistrarme = crearBoton("Registrarme", true);
        anadirBotonAncho(tarjeta, btnRegistrarme);
        btnRegistrarme.addActionListener(e -> registrarse());
        txtRegPassword2.addActionListener(e -> btnRegistrarme.doClick());

        tarjeta.add(Box.createVerticalStrut(14));
        JButton btnVolver = crearBotonEnlace("← Ya tengo cuenta, volver al login");
        btnVolver.addActionListener(e -> {
            limpiarRegistro();
            cardLayout.show(pnlContenedorPrincipal, "PANTALLA_LOGIN");
        });
        tarjeta.add(btnVolver);

        return centrarEnPantalla(tarjeta);
    }

    private void registrarse() {
        String nombre = txtRegNombre.getText().trim();
        String email = txtRegCorreo.getText().trim();
        String password = new String(txtRegPassword.getPassword());
        String password2 = new String(txtRegPassword2.getPassword());

        // Esta comprobación se hace aquí porque el servidor solo recibe una contraseña
        if (!password.equals(password2)) {
            mostrarAviso(TipoAviso.AVISO, "Las contraseñas no coinciden", "Escribe la misma contraseña en los dos campos.");
            return;
        }

        try {
            Client cliente = new Client();
            HashMap<String, Object> session = new HashMap<>();
            session.put("nombre", nombre);
            session.put("email", email);
            session.put("password", password);
            session = cliente.sentMessage("/registro", session);

            boolean exito = (boolean) session.get("exito");
            if (exito) {
                mostrarAviso(TipoAviso.EXITO, "Cuenta creada", "Ya puedes iniciar sesión con tu correo.");
                txtCorreo.setText(email);
                limpiarRegistro();
                cardLayout.show(pnlContenedorPrincipal, "PANTALLA_LOGIN");
            } else {
                mostrarAviso(TipoAviso.ERROR, "No se ha podido crear la cuenta", (String) session.get("error"));
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // Vacía los campos de la pantalla de registro
    private void limpiarRegistro() {
        txtRegNombre.setText("");
        txtRegCorreo.setText("");
        txtRegPassword.setText("");
        txtRegPassword2.setText("");
    }

    // ---------------------------------------------------------------
    // Pantalla de recuperar contraseña
    // ---------------------------------------------------------------

    // Arriba se pide el código con el correo y abajo se pone el código y la contraseña nueva
    private JPanel crearPanelRecuperar() {
        JPanel tarjeta = crearTarjetaFormulario("Recuperar contraseña", "Te enviaremos un código de 6 cifras a tu correo.");

        txtRecCorreo = new JTextField();
        anadirCampo(tarjeta, "Correo electrónico", txtRecCorreo);

        JButton btnEnviarCodigo = crearBoton("Enviarme el código", false);
        anadirBotonAncho(tarjeta, btnEnviarCodigo);
        btnEnviarCodigo.addActionListener(e -> pedirCodigo());
        txtRecCorreo.addActionListener(e -> btnEnviarCodigo.doClick());
        tarjeta.add(Box.createVerticalStrut(18));

        txtRecCodigo = new JTextField();
        anadirCampo(tarjeta, "Código recibido", txtRecCodigo);

        txtRecPassword = new JPasswordField();
        anadirCampo(tarjeta, "Contraseña nueva (mínimo 8 caracteres)", txtRecPassword);

        txtRecPassword2 = new JPasswordField();
        anadirCampo(tarjeta, "Repetir contraseña nueva", txtRecPassword2);

        JButton btnCambiar = crearBoton("Cambiar contraseña", true);
        anadirBotonAncho(tarjeta, btnCambiar);
        btnCambiar.addActionListener(e -> cambiarContrasena());
        txtRecPassword2.addActionListener(e -> btnCambiar.doClick());

        tarjeta.add(Box.createVerticalStrut(14));
        JButton btnVolver = crearBotonEnlace("← Volver al login");
        btnVolver.addActionListener(e -> {
            limpiarRecuperar();
            cardLayout.show(pnlContenedorPrincipal, "PANTALLA_LOGIN");
        });
        tarjeta.add(btnVolver);

        return centrarEnPantalla(tarjeta);
    }

    private void pedirCodigo() {
        String email = txtRecCorreo.getText().trim();
        if (email.isEmpty()) {
            mostrarAviso(TipoAviso.AVISO, "Falta el correo", "Escribe el correo con el que te registraste.");
            return;
        }

        try {
            HashMap<String, Object> session = new HashMap<>();
            session.put("email", email);
            session = new Client().sentMessage("/recuperar", session);

            boolean exito = (boolean) session.get("exito");
            if (exito) {
                mostrarAviso(TipoAviso.EXITO, "Revisa tu correo", "Te hemos enviado un código que vale 15 minutos.");
                txtRecCodigo.requestFocus();
            } else {
                mostrarAviso(TipoAviso.ERROR, "No se ha podido enviar el código", (String) session.get("error"));
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void cambiarContrasena() {
        String email = txtRecCorreo.getText().trim();
        String codigo = txtRecCodigo.getText().trim();
        String password = new String(txtRecPassword.getPassword());
        String password2 = new String(txtRecPassword2.getPassword());

        if (!password.equals(password2)) {
            mostrarAviso(TipoAviso.AVISO, "Las contraseñas no coinciden", "Escribe la misma contraseña en los dos campos.");
            return;
        }

        try {
            HashMap<String, Object> session = new HashMap<>();
            session.put("email", email);
            session.put("codigo", codigo);
            session.put("password", password);
            session = new Client().sentMessage("/cambiarContrasena", session);

            boolean exito = (boolean) session.get("exito");
            if (exito) {
                mostrarAviso(TipoAviso.EXITO, "Contraseña cambiada", "Ya puedes iniciar sesión con la contraseña nueva.");
                txtCorreo.setText(email);
                limpiarRecuperar();
                cardLayout.show(pnlContenedorPrincipal, "PANTALLA_LOGIN");
            } else {
                mostrarAviso(TipoAviso.ERROR, "No se ha podido cambiar la contraseña", (String) session.get("error"));
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // Vacía los campos de la pantalla de recuperar contraseña
    private void limpiarRecuperar() {
        txtRecCorreo.setText("");
        txtRecCodigo.setText("");
        txtRecPassword.setText("");
        txtRecPassword2.setText("");
    }

    // ---------------------------------------------------------------
    // Piezas reutilizables para login y registro
    // ---------------------------------------------------------------

    // Crea la tarjeta blanca redondeada del formulario con el logo, el título y una frase debajo
    private JPanel crearTarjetaFormulario(String titulo, String subtitulo) {
        PanelRedondeado tarjeta = new PanelRedondeado(Color.WHITE, 24);
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBorder(new EmptyBorder(36, 40, 32, 40));

        tarjeta.add(crearLogo());
        tarjeta.add(Box.createVerticalStrut(28));

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font(FUENTE, Font.BOLD, 24));
        lblTitulo.setForeground(TEXTO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(lblTitulo);
        tarjeta.add(Box.createVerticalStrut(6));

        JLabel lblSub = new JLabel(subtitulo);
        lblSub.setFont(new Font(FUENTE, Font.PLAIN, 14));
        lblSub.setForeground(TEXTO_SUAVE);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(lblSub);
        tarjeta.add(Box.createVerticalStrut(24));
        return tarjeta;
    }

    // Logo: un cuadrado azul redondeado con una "P" (como el icono de una app) y el nombre al lado
    private JPanel crearLogo() {
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        fila.setOpaque(false);
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);

        PanelRedondeado icono = new PanelRedondeado(AZUL, 12);
        icono.setLayout(new GridBagLayout());
        icono.setPreferredSize(new Dimension(38, 38));
        JLabel letra = new JLabel("P");
        letra.setFont(new Font(FUENTE, Font.BOLD, 21));
        letra.setForeground(Color.WHITE);
        icono.add(letra);

        JLabel nombre = new JLabel("ParkNow");
        nombre.setFont(new Font(FUENTE, Font.BOLD, 22));
        nombre.setForeground(TEXTO);

        fila.add(icono);
        fila.add(Box.createHorizontalStrut(10));
        fila.add(nombre);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        return fila;
    }

    // Pone la tarjeta en el centro de la ventana sobre el fondo gris claro
    private JPanel centrarEnPantalla(JPanel tarjeta) {
        JPanel fondo = new JPanel(new GridBagLayout()); // GridBagLayout centra solo a su único hijo
        fondo.setBackground(FONDO);
        fondo.add(tarjeta);
        return fondo;
    }

    // Añade al formulario una etiqueta y debajo su campo de texto (dentro de una caja gris redondeada)
    private void anadirCampo(JPanel pnl, String texto, JTextField campo) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font(FUENTE, Font.BOLD, 12));
        lbl.setForeground(TEXTO);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnl.add(lbl);
        pnl.add(Box.createVerticalStrut(6));

        JPanel caja = crearCajaCampo(campo, FONDO);
        caja.setPreferredSize(new Dimension(320, 42));
        caja.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        caja.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnl.add(caja);
        pnl.add(Box.createVerticalStrut(14));
    }

    // Botón que ocupa todo el ancho del formulario
    private void anadirBotonAncho(JPanel pnl, JButton boton) {
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        pnl.add(boton);
    }

    // Botón sin fondo ni borde, que parece un enlace azul
    private JButton crearBotonEnlace(String texto) {
        JButton boton = new JButton(texto);
        boton.setFont(new Font(FUENTE, Font.PLAIN, 13));
        boton.setForeground(AZUL);
        boton.setContentAreaFilled(false);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setBorder(new EmptyBorder(0, 0, 0, 0));
        boton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        return boton;
    }

    // ---------------------------------------------------------------
    // Pantalla principal: mapa + panel lateral
    // ---------------------------------------------------------------

    private JPanel crearPanelAparcar() {
        JPanel pnl = new JPanel(new BorderLayout(18, 18));
        pnl.setBackground(FONDO);
        pnl.setBorder(new EmptyBorder(20, 28, 24, 28));

        // Cabecera: logo y saludo a la izquierda, botón de cerrar sesión a la derecha
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(crearLogo());
        textos.add(Box.createVerticalStrut(6));
        lblSaludo = new JLabel("Hola");
        lblSaludo.setFont(new Font(FUENTE, Font.PLAIN, 14));
        lblSaludo.setForeground(TEXTO_SUAVE);
        lblSaludo.setAlignmentX(Component.LEFT_ALIGNMENT);
        textos.add(lblSaludo);
        cabecera.add(textos, BorderLayout.WEST);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        derecha.setOpaque(false);
        JLabel ciudad = new JLabel("Madrid · Mapa en tiempo real");
        ciudad.setFont(new Font(FUENTE, Font.PLAIN, 13));
        ciudad.setForeground(TEXTO_SUAVE);
        JButton btnCerrarSesion = crearBoton("Cerrar sesión", false);
        btnCerrarSesion.addActionListener(e -> cerrarSesion());
        derecha.add(ciudad);
        derecha.add(btnCerrarSesion);
        cabecera.add(derecha, BorderLayout.EAST);
        pnl.add(cabecera, BorderLayout.NORTH);

        // Mapa dentro de una tarjeta blanca redondeada, con los botones de zoom debajo
        mapaMadrid = new MadridMapPanel();
        PanelRedondeado mapaConControles = new PanelRedondeado(Color.WHITE, 24);
        mapaConControles.setLayout(new BorderLayout());
        mapaConControles.setBorder(new EmptyBorder(8, 8, 0, 8));
        mapaConControles.add(mapaMadrid, BorderLayout.CENTER);
        JPanel controlesMapa = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        controlesMapa.setOpaque(false);
        JButton btnMenosZoom = crearBoton("−", false);
        JButton btnMasZoom = crearBoton("+", false);
        JButton btnCentrarMapa = crearBoton("Centrar Madrid", false);
        btnMenosZoom.setToolTipText("Alejar");
        btnMasZoom.setToolTipText("Acercar");
        btnMenosZoom.addActionListener(e -> mapaMadrid.cambiarZoom(-1));
        btnMasZoom.addActionListener(e -> mapaMadrid.cambiarZoom(1));
        btnCentrarMapa.addActionListener(e -> mapaMadrid.centrar());
        controlesMapa.add(btnMenosZoom);
        controlesMapa.add(btnMasZoom);
        controlesMapa.add(btnCentrarMapa);
        JLabel ayuda = new JLabel("Haz clic para elegir un punto · Arrastra para moverte · Rueda para hacer zoom");
        ayuda.setFont(new Font(FUENTE, Font.PLAIN, 12));
        ayuda.setForeground(TEXTO_SUAVE);
        controlesMapa.add(Box.createHorizontalStrut(8));
        controlesMapa.add(ayuda);
        mapaConControles.add(controlesMapa, BorderLayout.SOUTH);
        pnl.add(mapaConControles, BorderLayout.CENTER);

        // Panel lateral: tarjeta blanca redondeada con secciones grises dentro
        JPanel lateral = new JPanel();
        lateral.setOpaque(false);
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setBorder(new EmptyBorder(0, 0, 0, 4));

        JLabel titulo = new JLabel("Tu aparcamiento");
        titulo.setFont(new Font(FUENTE, Font.BOLD, 21));
        titulo.setForeground(TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(titulo);
        JLabel descripcion = new JLabel("<html>Selecciona una posición en el mapa y<br>confirma dónde has dejado el coche.</html>");
        descripcion.setFont(new Font(FUENTE, Font.PLAIN, 13));
        descripcion.setForeground(TEXTO_SUAVE);
        descripcion.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(Box.createVerticalStrut(6));
        lateral.add(descripcion);
        lateral.add(Box.createVerticalStrut(18));

        // 1) Estado actual (lo primero, porque es lo que más interesa al usuario)
        JPanel estado = crearTarjeta("Estado actual");
        lblEstadoTexto = new JLabel();
        lblEstadoTexto.setFont(new Font(FUENTE, Font.PLAIN, 13));
        estado.add(lblEstadoTexto, BorderLayout.CENTER);
        // Botón "destructivo" al estilo Apple: texto rojo sobre blanco
        btnDesaparcar = new BotonRedondeado("Ya me he marchado", Color.WHITE, new Color(255, 236, 235), ROJO);
        estado.add(btnDesaparcar, BorderLayout.SOUTH);
        btnDesaparcar.addActionListener(e -> desaparcar());
        lateral.add(estado);
        lateral.add(Box.createVerticalStrut(12));

        // 2) Ubicación seleccionada y botones de acción
        JPanel ubicacion = crearTarjeta("Ubicación seleccionada");
        txtLatitud = new JTextField(LATITUD_INICIAL);
        txtLongitud = new JTextField(LONGITUD_INICIAL);
        JPanel coordenadas = new JPanel(new GridLayout(1, 2, 8, 0));
        coordenadas.setOpaque(false);
        coordenadas.add(crearCampoConEtiqueta("Latitud", txtLatitud));
        coordenadas.add(crearCampoConEtiqueta("Longitud", txtLongitud));
        ubicacion.add(coordenadas, BorderLayout.CENTER);
        lateral.add(ubicacion);

        btnAparcar = crearBoton("He aparcado aquí", true);
        btnAparcar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnAparcar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        lateral.add(Box.createVerticalStrut(12));
        lateral.add(btnAparcar);
        btnAparcar.addActionListener(e -> aparcarEnUbicacionSeleccionada());

        // Botón para consultar las plazas SER del barrio del punto seleccionado en el mapa
        JButton btnVerPlazas = crearBoton("Ver plazas de esta zona", false);
        btnVerPlazas.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnVerPlazas.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        lateral.add(Box.createVerticalStrut(8));
        lateral.add(btnVerPlazas);
        btnVerPlazas.addActionListener(e -> verPlazasDeLaZona());

        // Botón para avisar de si la plaza del punto seleccionado está libre u ocupada
        JButton btnAvisarEstado = crearBoton("Avisar del estado", false);
        btnAvisarEstado.addActionListener(e -> avisarDelEstado());
        JButton btnRanking = crearBoton("Ranking y puntos", false);
        btnRanking.addActionListener(e -> verRanking());

        // Botones para crear una alerta en el punto seleccionado y para ver los avisos recibidos
        JButton btnCrearAlerta = crearBoton("Crear alerta", false);
        btnAvisos = crearBoton("Avisos", false);
        btnCrearAlerta.addActionListener(e -> crearAlerta());
        btnAvisos.addActionListener(e -> verAvisos());
        JPanel accesos = new JPanel(new GridLayout(2, 2, 8, 8));
        accesos.setOpaque(false);
        accesos.setAlignmentX(Component.LEFT_ALIGNMENT);
        accesos.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        accesos.add(btnAvisarEstado);
        accesos.add(btnRanking);
        accesos.add(btnCrearAlerta);
        accesos.add(btnAvisos);
        lateral.add(Box.createVerticalStrut(8));
        lateral.add(accesos);
        notificador = new NotificadorEscritorio(mapaMadrid.iconoLibre, this::abrirAvisosDesdeNotificacion,
                this::actualizarBotonAvisos);
        lateral.add(Box.createVerticalStrut(12));

        // 3) Información de la zona: aquí se muestra el resultado de "Ver plazas de esta zona"
        JPanel zona = crearTarjeta("Información de la zona");
        zona.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        lblInfoZona = new JLabel();
        lblInfoZona.setFont(new Font(FUENTE, Font.PLAIN, 12));
        lblInfoZona.setVerticalAlignment(SwingConstants.TOP);
        zona.add(lblInfoZona, BorderLayout.CENTER);
        lateral.add(zona);
        lateral.add(Box.createVerticalGlue());
        reiniciarInfoZona();

        // El contenido va con scroll, porque en ventanas bajas no cabe entero
        JScrollPane scrollLateral = new JScrollPane(lateral);
        scrollLateral.setBorder(null);
        scrollLateral.setOpaque(false);
        scrollLateral.getViewport().setOpaque(false);
        scrollLateral.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollLateral.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        scrollLateral.getVerticalScrollBar().setUnitIncrement(16);
        PanelRedondeado tarjetaLateral = new PanelRedondeado(Color.WHITE, 24);
        tarjetaLateral.setLayout(new BorderLayout());
        tarjetaLateral.setBorder(new EmptyBorder(22, 18, 20, 6));
        tarjetaLateral.setPreferredSize(new Dimension(340, 0));
        tarjetaLateral.add(scrollLateral, BorderLayout.CENTER);
        pnl.add(tarjetaLateral, BorderLayout.EAST);

        mapaMadrid.setClickListener((lat, lon) -> {
            // Mientras estás aparcado el coche se queda donde está
            if (estaAparcado) {
                return;
            }
            mapaMadrid.setMyCar(lat, lon);
            txtLatitud.setText(String.format(Locale.US, "%.5f", lat));
            txtLongitud.setText(String.format(Locale.US, "%.5f", lon));
        });
        actualizarEstadoVisual();
        return pnl;
    }

    // Sección gris redondeada con un título pequeño en mayúsculas (como en los Ajustes del iPhone)
    private JPanel crearTarjeta(String titulo) {
        PanelRedondeado tarjeta = new PanelRedondeado(FONDO, 16);
        tarjeta.setLayout(new BorderLayout(0, 10));
        tarjeta.setBorder(new EmptyBorder(13, 14, 14, 14));
        tarjeta.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        JLabel etiqueta = new JLabel(titulo.toUpperCase());
        etiqueta.setFont(new Font(FUENTE, Font.BOLD, 11));
        etiqueta.setForeground(TEXTO_SUAVE);
        tarjeta.add(etiqueta, BorderLayout.NORTH);
        return tarjeta;
    }

    private JPanel crearCampoConEtiqueta(String etiqueta, JTextField campo) {
        JPanel grupo = new JPanel(new BorderLayout(0, 4));
        grupo.setOpaque(false);
        JLabel titulo = new JLabel(etiqueta);
        titulo.setFont(new Font(FUENTE, Font.PLAIN, 11));
        titulo.setForeground(TEXTO_SUAVE);
        grupo.add(titulo, BorderLayout.NORTH);
        grupo.add(crearCajaCampo(campo, Color.WHITE), BorderLayout.CENTER);
        return grupo;
    }

    // Mete el campo de texto dentro de una caja redondeada; el borde se pone azul al escribir
    private JPanel crearCajaCampo(JTextField campo, Color fondo) {
        PanelRedondeado caja = new PanelRedondeado(fondo, 12);
        caja.setLayout(new BorderLayout());
        caja.setBorder(new EmptyBorder(0, 10, 0, 10));

        campo.setFont(new Font(FUENTE, Font.PLAIN, 14));
        campo.setForeground(TEXTO);
        campo.setCaretColor(AZUL);
        campo.setOpaque(false); // el fondo lo pinta la caja redondeada
        campo.setBorder(new EmptyBorder(8, 0, 8, 0));
        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                caja.setColorBorde(AZUL);
            }

            @Override
            public void focusLost(FocusEvent e) {
                caja.setColorBorde(null);
            }
        });
        caja.add(campo, BorderLayout.CENTER);
        return caja;
    }

    // Botón azul (principal) o gris con texto azul (secundario), como los de Apple
    private JButton crearBoton(String texto, boolean principal) {
        if (principal) {
            return new BotonRedondeado(texto, AZUL, AZUL_OSCURO, Color.WHITE);
        }
        return new BotonRedondeado(texto, GRIS_BOTON, GRIS_BOTON_OSCURO, AZUL);
    }

    // Vuelve a la pantalla de login y olvida los datos del usuario
    private void cerrarSesion() {
        notificador.parar();
        actualizarBotonAvisos(0);
        mapaMadrid.setPlazasLibres(new ArrayList<>());
        usuarioActual = null;
        estaAparcado = false;
        horaAparcado = "";
        mapaMadrid.setMyCar(null, null);
        reiniciarInfoZona();
        actualizarEstadoVisual();
        txtPassword.setText("");
        cardLayout.show(pnlContenedorPrincipal, "PANTALLA_LOGIN");
    }

    private void reiniciarInfoZona() {
        lblInfoZona.setText("<html><div style='width:175px'><font color='#86868b'>"
                + "Elige un punto en el mapa y pulsa <b>Ver plazas de esta zona</b> "
                + "para saber qué plazas se han liberado cerca.</font></div></html>");
    }

    // ---------------------------------------------------------------
    // Avisos y errores al estilo Apple (sustituyen a JOptionPane)
    // ---------------------------------------------------------------

    // Muestra una ventanita centrada con un icono de color, un título, el mensaje y un botón "Aceptar"
    private void mostrarAviso(TipoAviso tipo, String titulo, String mensaje) {
        Color color;
        String simbolo;
        if (tipo == TipoAviso.ERROR) {
            color = ROJO;
            simbolo = "!";
        } else if (tipo == TipoAviso.AVISO) {
            color = NARANJA;
            simbolo = "!";
        } else {
            color = VERDE;
            simbolo = "✓";
        }

        JDialog dialogo = new JDialog(this, true);
        dialogo.setUndecorated(true);
        dialogo.setBackground(new Color(0, 0, 0, 0)); // transparente, para que se vean las esquinas redondeadas

        PanelRedondeado caja = new PanelRedondeado(Color.WHITE, 26);
        caja.setColorBorde(new Color(0, 0, 0, 45));
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBorder(new EmptyBorder(24, 28, 20, 28));

        // Icono: círculo de color con el símbolo en blanco
        PanelRedondeado icono = new PanelRedondeado(color, 46);
        icono.setLayout(new GridBagLayout());
        icono.setPreferredSize(new Dimension(46, 46));
        icono.setMaximumSize(new Dimension(46, 46));
        icono.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblSimbolo = new JLabel(simbolo);
        lblSimbolo.setFont(new Font(Font.DIALOG, Font.BOLD, 24)); // Dialog sí tiene el símbolo ✓ en todos los sistemas
        lblSimbolo.setForeground(Color.WHITE);
        icono.add(lblSimbolo);
        caja.add(icono);
        caja.add(Box.createVerticalStrut(14));

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font(FUENTE, Font.BOLD, 15));
        lblTitulo.setForeground(TEXTO);
        lblTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        caja.add(lblTitulo);
        caja.add(Box.createVerticalStrut(6));

        // Se escapan los caracteres < y > para que el mensaje no se interprete como HTML
        String texto = mensaje == null ? "" : mensaje.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        JLabel lblMensaje = new JLabel("<html><div style='width:220px; text-align:center'>" + texto + "</div></html>");
        lblMensaje.setFont(new Font(FUENTE, Font.PLAIN, 13));
        lblMensaje.setForeground(TEXTO_SUAVE);
        lblMensaje.setAlignmentX(Component.CENTER_ALIGNMENT);
        caja.add(lblMensaje);
        caja.add(Box.createVerticalStrut(20));

        JButton btnAceptar = crearBoton("Aceptar", true);
        btnAceptar.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnAceptar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btnAceptar.addActionListener(e -> dialogo.dispose());
        caja.add(btnAceptar);

        // Enter o Escape también cierran el aviso
        dialogo.getRootPane().setDefaultButton(btnAceptar);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialogo.setContentPane(caja);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true); // al ser modal, el programa espera aquí hasta que se cierra
    }

    private void aparcarEnUbicacionSeleccionada() {
        if (!hayPuntoElegido()) {
            mostrarAviso(TipoAviso.AVISO, "Elige un punto", "Pulsa en el mapa dónde has aparcado.");
            return;
        }
        try {
            double lat = Double.parseDouble(txtLatitud.getText().trim());
            double lon = Double.parseDouble(txtLongitud.getText().trim());
            if (!confirmarAparcamiento(lat, lon)) {
                return;
            }

            int idUser = Integer.parseInt(usuarioActual.getId());
            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", idUser);
            session.put("latitud", lat);
            session.put("longitud", lon);
            session = new Client().sentMessage("/aparcar", session);
            if ((boolean) session.get("exito")) {
                horaAparcado = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                estaAparcado = true;
                actualizarEstadoVisual();
                cargarAparcamientosEnMapa();
            } else {
                mostrarAviso(TipoAviso.AVISO, "No puedes aparcar aquí", (String) session.get("error"));
            }
        } catch (NumberFormatException ex) {
            mostrarAviso(TipoAviso.AVISO, "Coordenadas no válidas", "Introduce coordenadas numéricas válidas.");
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // Marca el punto en el mapa y pregunta si es el correcto. Devuelve false si se cancela
    private boolean confirmarAparcamiento(double lat, double lon) {
        mapaMadrid.setMyCar(lat, lon);
        if (!mapaMadrid.seVe(lat, lon)) {
            mapaMadrid.centrarEn(lat, lon);
        }

        PanelRedondeado caja = new PanelRedondeado(Color.WHITE, 26);
        JDialog dialogo = crearDialogo(caja, "¿Has aparcado aquí?");
        JLabel lblPunto = new JLabel(String.format(Locale.US, "Punto marcado: %.5f, %.5f", lat, lon));
        lblPunto.setFont(new Font(FUENTE, Font.PLAIN, 13));
        lblPunto.setForeground(TEXTO_SUAVE);
        lblPunto.setAlignmentX(Component.LEFT_ALIGNMENT);
        caja.add(lblPunto);
        caja.add(Box.createVerticalStrut(18));

        boolean[] confirmado = {false};
        JButton btnCancelar = crearBoton("Cancelar", false);
        JButton btnConfirmar = crearBoton("Confirmar", true);
        btnCancelar.addActionListener(e -> dialogo.dispose());
        btnConfirmar.addActionListener(e -> {
            confirmado[0] = true;
            dialogo.dispose();
        });
        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnCancelar);
        botones.add(btnConfirmar);
        caja.add(botones);

        dialogo.getRootPane().setDefaultButton(btnConfirmar);
        dialogo.pack();
        dialogo.setLocationRelativeTo(btnAparcar); // para no tapar el punto en el mapa
        dialogo.setVisible(true);
        return confirmado[0];
    }

    // Muestra el motivo del fallo: o no hay conexión con el servidor, o el servidor ha tenido un error
    private void mostrarError(Exception ex) {
        String motivo = ex.getMessage() != null ? ex.getMessage() : "Error desconocido.";
        mostrarAviso(TipoAviso.ERROR, "Algo ha ido mal", motivo);
    }

    // Pide al servidor la información SER del barrio de las coordenadas seleccionadas
    // (las que se rellenan al pulsar en el mapa) y la muestra en la tarjeta "Información de la zona"
    private void verPlazasDeLaZona() {
        try {
            double lat = Double.parseDouble(txtLatitud.getText().trim());
            double lon = Double.parseDouble(txtLongitud.getText().trim());
            HashMap<String, Object> session = new HashMap<>();
            session.put("latitud", lat);
            session.put("longitud", lon);
            session = new Client().sentMessage("/infoBarrio", session);

            // Se usa HTML dentro del JLabel para poder poner negritas, colores y saltos de línea.
            // Si el servidor devuelve "error" es que no hay plazas SER cerca
            String barrio;
            if (session.get("error") != null) {
                barrio = "Esta zona no tiene plazas reguladas (SER) registradas.";
            } else {
                barrio = "<b>" + session.get("barrio") + "</b> <font color='#86868b'>(" + session.get("distrito") + ")</font>"
                        + "<br>Plazas SER: <b>" + session.get("totalPlazas") + "</b>"
                        + "<br><font color='#34c759'>●</font> " + session.get("plazasVerdes") + " verdes"
                        + " &nbsp; <font color='#0071e3'>●</font> " + session.get("plazasAzules") + " azules"
                        + " &nbsp; <font color='#86868b'>●</font> " + session.get("plazasOtras") + " otras"
                        + "<br>Coches de ParkNow ahora: <b>" + session.get("cochesAparcados") + "</b>";
            }
            cargarAparcamientosEnMapa();
            lblInfoZona.setText("<html><div style='width:175px'>" + barrio + "<br><br>"
                    + textoPlazasLibres(pedirPlazasLibres(lat, lon)) + "</div></html>");
            mostrarInfoZona();
        } catch (NumberFormatException ex) {
            mostrarAviso(TipoAviso.AVISO, "Coordenadas no válidas", "Introduce coordenadas numéricas válidas.");
        } catch (Exception ex) {
            // Si el servidor no responde o falla, avisamos pero la aplicación sigue abierta
            mostrarError(ex);
        }
    }

    // Pide las plazas liberadas hace poco cerca del punto y las pinta en verde en el mapa
    @SuppressWarnings("unchecked")
    private List<PlazaLibre> pedirPlazasLibres(double lat, double lon) {
        HashMap<String, Object> session = new HashMap<>();
        session.put("latitud", lat);
        session.put("longitud", lon);
        session = new Client().sentMessage("/getPlazasLibres", session);
        List<PlazaLibre> plazas = (List<PlazaLibre>) session.get("plazas");
        mapaMadrid.setPlazasLibres(plazas);
        return plazas;
    }

    // Resume las plazas liberadas cerca: cuántas hay y las tres más cercanas
    private String textoPlazasLibres(List<PlazaLibre> plazas) {
        if (plazas.isEmpty()) {
            return "Nadie ha comunicado una plaza libre a menos de 300 m en los últimos 10 minutos.";
        }
        StringBuilder texto = new StringBuilder("<font size='+2' color='#34c759'><b>" + plazas.size() + "</b></font> "
                + (plazas.size() == 1 ? "plaza liberada" : "plazas liberadas") + " a menos de 300 m");
        for (PlazaLibre plaza : plazas.subList(0, Math.min(3, plazas.size()))) {
            texto.append("<br><font color='#34c759'>●</font> a ").append(plaza.getDistanciaMetros()).append(" m, ")
                    .append(NotificadorEscritorio.textoHace(plaza.getMinutos()));
        }
        return texto + "<br><font color='#86868b' size='-1'>Últimos 10 minutos. "
                + "Puede que ya se hayan ocupado.</font>";
    }

    // Baja el scroll del panel lateral hasta la información de la zona.
    // Se hace con invokeLater para que Swing calcule antes el tamaño del texto nuevo
    private void mostrarInfoZona() {
        SwingUtilities.invokeLater(() -> lblInfoZona.scrollRectToVisible(
                new Rectangle(0, 0, lblInfoZona.getWidth(), lblInfoZona.getHeight())));
    }

    // Devuelve false si no hay nada marcado en el mapa y siguen escritas las coordenadas iniciales
    private boolean hayPuntoElegido() {
        return mapaMadrid.myLatitude != null
                || !txtLatitud.getText().trim().equals(LATITUD_INICIAL)
                || !txtLongitud.getText().trim().equals(LONGITUD_INICIAL);
    }

    // Pregunta si la plaza seleccionada está libre u ocupada y envía el aviso al servidor
    private void avisarDelEstado() {
        if (!hayPuntoElegido()) {
            mostrarAviso(TipoAviso.AVISO, "Elige un punto", "Pulsa en el mapa la plaza de la que quieres avisar.");
            return;
        }
        try {
            double lat = Double.parseDouble(txtLatitud.getText().trim());
            double lon = Double.parseDouble(txtLongitud.getText().trim());
            EstadoPlaza estado = pedirEstadoPlaza();
            if (estado == null) {
                return; // ha cancelado: no se envía nada
            }

            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
            session.put("latitud", lat);
            session.put("longitud", lon);
            session.put("estado", estado.name());
            session = new Client().sentMessage("/notificarEstado", session);

            String mensaje = (String) session.get("mensaje");
            if (session.get("puntosGanados") != null) {
                mostrarAviso(TipoAviso.EXITO, "¡Gracias por colaborar!", mensaje);
            } else if ((boolean) session.get("exito")) {
                mostrarAviso(TipoAviso.AVISO, "Aviso enviado", mensaje);
            } else {
                mostrarAviso(TipoAviso.AVISO, "Aviso repetido", mensaje);
            }
            cargarAvisosEnMapa();
        } catch (NumberFormatException ex) {
            mostrarAviso(TipoAviso.AVISO, "Coordenadas no válidas", "Introduce coordenadas numéricas válidas.");
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // Ventanita con las opciones "Libre" y "Ocupada". Devuelve la elegida, o null si se cancela
    private EstadoPlaza pedirEstadoPlaza() {
        JDialog dialogo = new JDialog(this, true);
        dialogo.setUndecorated(true);
        dialogo.setBackground(new Color(0, 0, 0, 0)); // transparente, para que se vean las esquinas redondeadas

        PanelRedondeado caja = new PanelRedondeado(Color.WHITE, 26);
        caja.setColorBorde(new Color(0, 0, 0, 45));
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBorder(new EmptyBorder(24, 28, 20, 28));

        JLabel lblTitulo = new JLabel("¿Cómo está la plaza?");
        lblTitulo.setFont(new Font(FUENTE, Font.BOLD, 15));
        lblTitulo.setForeground(TEXTO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        caja.add(lblTitulo);
        caja.add(Box.createVerticalStrut(12));

        JRadioButton rbLibre = crearOpcion("Libre");
        JRadioButton rbOcupada = crearOpcion("Ocupada");
        ButtonGroup grupo = new ButtonGroup(); // solo se puede marcar una de las dos
        grupo.add(rbLibre);
        grupo.add(rbOcupada);
        caja.add(rbLibre);
        caja.add(Box.createVerticalStrut(6));
        caja.add(rbOcupada);
        caja.add(Box.createVerticalStrut(18));

        JButton btnCancelar = crearBoton("Cancelar", false);
        JButton btnConfirmar = crearBoton("Confirmar", true);
        btnConfirmar.setEnabled(false); // hasta que se elige una opción
        rbLibre.addActionListener(e -> btnConfirmar.setEnabled(true));
        rbOcupada.addActionListener(e -> btnConfirmar.setEnabled(true));

        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnCancelar);
        botones.add(btnConfirmar);
        caja.add(botones);

        // Se guarda en un array porque una lambda no puede cambiar una variable local
        EstadoPlaza[] elegido = {null};
        btnConfirmar.addActionListener(e -> {
            elegido[0] = rbLibre.isSelected() ? EstadoPlaza.LIBRE : EstadoPlaza.OCUPADA;
            dialogo.dispose();
        });
        btnCancelar.addActionListener(e -> dialogo.dispose());

        // Enter confirma y Escape cancela
        dialogo.getRootPane().setDefaultButton(btnConfirmar);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialogo.setContentPane(caja);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true); // al ser modal, el programa espera aquí hasta que se cierra
        return elegido[0];
    }

    // Pide los puntos del conductor y el ranking al servidor y los enseña
    @SuppressWarnings("unchecked")
    private void verRanking() {
        try {
            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
            session = new Client().sentMessage("/getRanking", session);

            PanelRedondeado caja = new PanelRedondeado(Color.WHITE, 26);
            JDialog dialogo = crearDialogo(caja, "Ranking y mis puntos");
            caja.add(new PanelRanking((Customer) session.get("conductor"), (List<Customer>) session.get("ranking")));
            caja.add(Box.createVerticalStrut(14));
            JButton btnVolver = crearBoton("Volver", true);
            btnVolver.addActionListener(e -> dialogo.dispose());
            anadirBotonAncho(caja, btnVolver);
            dialogo.getRootPane().setDefaultButton(btnVolver);
            mostrarDialogo(dialogo);
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // ---------------------------------------------------------------
    // Alertas y avisos de plaza liberada
    // ---------------------------------------------------------------

    // Crea una alerta en el punto seleccionado, con el radio que elija el conductor
    private void crearAlerta() {
        if (!hayPuntoElegido()) {
            mostrarAviso(TipoAviso.AVISO, "Elige un punto", "Pulsa en el mapa dónde quieres aparcar.");
            return;
        }
        try {
            double lat = Double.parseDouble(txtLatitud.getText().trim());
            double lon = Double.parseDouble(txtLongitud.getText().trim());
            Integer radio = pedirRadio();
            if (radio == null) {
                return; // ha cancelado: no se crea nada
            }

            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
            session.put("latitud", lat);
            session.put("longitud", lon);
            session.put("radio", radio);
            session = new Client().sentMessage("/crearAlerta", session);

            if (session.get("error") != null) {
                mostrarAviso(TipoAviso.AVISO, "No se ha creado la alerta", (String) session.get("error"));
            } else {
                mostrarAviso(TipoAviso.EXITO, "Alerta creada",
                        "Te avisaremos cuando se libere una plaza a menos de " + radio + " m de ese punto.");
            }
        } catch (NumberFormatException ex) {
            mostrarAviso(TipoAviso.AVISO, "Coordenadas no válidas", "Introduce coordenadas numéricas válidas.");
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // Pregunta el radio de la alerta. Devuelve los metros, o null si se cancela
    private Integer pedirRadio() {
        PanelRedondeado caja = new PanelRedondeado(Color.WHITE, 26);
        JDialog dialogo = crearDialogo(caja, "¿A qué distancia te sirve una plaza?");

        int[] radios = {100, 200, 300, 500};
        ButtonGroup grupo = new ButtonGroup();
        Integer[] elegido = {null}; // en un array porque una lambda no puede cambiar una variable local
        int[] marcado = {200};
        for (int radio : radios) {
            JRadioButton opcion = crearOpcion("A menos de " + radio + " m");
            opcion.setSelected(radio == marcado[0]);
            opcion.addActionListener(e -> marcado[0] = radio);
            grupo.add(opcion);
            caja.add(opcion);
            caja.add(Box.createVerticalStrut(6));
        }
        caja.add(Box.createVerticalStrut(12));

        JButton btnCancelar = crearBoton("Cancelar", false);
        JButton btnCrear = crearBoton("Crear alerta", true);
        btnCancelar.addActionListener(e -> dialogo.dispose());
        btnCrear.addActionListener(e -> {
            elegido[0] = marcado[0];
            dialogo.dispose();
        });
        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnCancelar);
        botones.add(btnCrear);
        caja.add(botones);

        dialogo.getRootPane().setDefaultButton(btnCrear);
        mostrarDialogo(dialogo);
        return elegido[0];
    }

    // Pide los avisos y las alertas al servidor y los enseña. Al abrirlos quedan leídos
    @SuppressWarnings("unchecked")
    private void verAvisos() {
        try {
            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
            session = new Client().sentMessage("/leerAvisos", session);
            actualizarBotonAvisos(0);
            mostrarAvisosYAlertas((List<AvisoPlaza>) session.get("avisos"),
                    (List<AlertaPlaza>) session.get("alertas"));
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    // Se llama al pulsar la notificación del escritorio
    private void abrirAvisosDesdeNotificacion() {
        if (usuarioActual == null) {
            return;
        }
        setExtendedState(getExtendedState() & ~Frame.ICONIFIED);
        toFront();
        // Si ya hay un diálogo abierto no se abre otro encima
        for (Window ventana : getOwnedWindows()) {
            if (ventana instanceof JDialog && ventana.isVisible()) {
                return;
            }
        }
        verAvisos();
    }

    private void mostrarAvisosYAlertas(List<AvisoPlaza> avisos, List<AlertaPlaza> alertas) {
        PanelRedondeado caja = new PanelRedondeado(Color.WHITE, 26);
        JDialog dialogo = crearDialogo(caja, "Avisos de plazas liberadas");

        JPanel lista = new JPanel();
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setBackground(Color.WHITE);

        if (avisos.isEmpty()) {
            anadirFila(lista, "No tienes avisos de las últimas 24 horas.", null);
        }
        for (AvisoPlaza aviso : avisos) {
            JButton btnVer = crearBoton("Ver", false);
            btnVer.addActionListener(e -> {
                dialogo.dispose();
                mapaMadrid.centrarEn(aviso.getLatitud(), aviso.getLongitud());
            });
            anadirFila(lista, (aviso.isLeido() ? "" : "<font color='#0071e3'>●</font> ")
                    + "Plaza a <b>" + aviso.getDistanciaMetros() + " m</b> de tu alerta<br><font color='#86868b'>"
                    + NotificadorEscritorio.textoHace(aviso.getMinutos()) + "</font>", btnVer);
        }

        lista.add(Box.createVerticalStrut(10));
        JLabel tituloAlertas = new JLabel("Tus alertas");
        tituloAlertas.setFont(new Font(FUENTE, Font.BOLD, 15));
        tituloAlertas.setForeground(TEXTO);
        tituloAlertas.setAlignmentX(Component.LEFT_ALIGNMENT);
        lista.add(tituloAlertas);
        lista.add(Box.createVerticalStrut(8));
        if (alertas.isEmpty()) {
            anadirFila(lista, "No tienes ninguna alerta. Elige un punto en el mapa y pulsa <b>Crear alerta</b>.", null);
        }
        for (AlertaPlaza alerta : alertas) {
            JButton btnQuitar = new BotonRedondeado("Quitar", Color.WHITE, new Color(255, 236, 235), ROJO);
            btnQuitar.addActionListener(e -> {
                if (desactivarAlerta(alerta.getId())) {
                    btnQuitar.setText("Quitada");
                    btnQuitar.setEnabled(false);
                }
            });
            anadirFila(lista, "A menos de <b>" + alerta.getRadioMetros() + " m</b><br><font color='#86868b'>"
                    + String.format(Locale.US, "%.5f, %.5f", alerta.getLatitud(), alerta.getLongitud())
                    + "</font>", btnQuitar);
        }

        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(null);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(340, Math.min(380, lista.getPreferredSize().height + 4)));
        caja.add(scroll);
        caja.add(Box.createVerticalStrut(14));

        JButton btnCerrar = crearBoton("Cerrar", true);
        btnCerrar.addActionListener(e -> dialogo.dispose());
        anadirBotonAncho(caja, btnCerrar);
        dialogo.getRootPane().setDefaultButton(btnCerrar);
        mostrarDialogo(dialogo);
    }

    // Añade a la lista una fila con un texto y, si hay, un botón a la derecha
    private void anadirFila(JPanel lista, String html, JButton boton) {
        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setOpaque(false);
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel texto = new JLabel("<html><div style='width:165px'>" + html + "</div></html>");
        texto.setFont(new Font(FUENTE, Font.PLAIN, 13));
        texto.setForeground(TEXTO);
        fila.add(texto, BorderLayout.CENTER);
        if (boton != null) {
            fila.add(boton, BorderLayout.EAST);
        }
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        lista.add(fila);
        lista.add(Box.createVerticalStrut(8));
    }

    private boolean desactivarAlerta(int idAlerta) {
        try {
            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
            session.put("idAlerta", idAlerta);
            session = new Client().sentMessage("/desactivarAlerta", session);
            return (boolean) session.get("exito");
        } catch (Exception ex) {
            mostrarError(ex);
            return false;
        }
    }

    private void actualizarBotonAvisos(int pendientes) {
        btnAvisos.setText(pendientes == 0 ? "Avisos" : "Avisos (" + pendientes + ")");
    }

    // Prepara una ventanita redondeada con un título. Escape la cierra
    private JDialog crearDialogo(PanelRedondeado caja, String titulo) {
        JDialog dialogo = new JDialog(this, true);
        dialogo.setUndecorated(true);
        dialogo.setBackground(new Color(0, 0, 0, 0)); // transparente, para que se vean las esquinas redondeadas
        caja.setColorBorde(new Color(0, 0, 0, 45));
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBorder(new EmptyBorder(24, 28, 20, 28));

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font(FUENTE, Font.BOLD, 15));
        lblTitulo.setForeground(TEXTO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        caja.add(lblTitulo);
        caja.add(Box.createVerticalStrut(12));

        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.setContentPane(caja);
        return dialogo;
    }

    private void mostrarDialogo(JDialog dialogo) {
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true); // al ser modal, el programa espera aquí hasta que se cierra
    }

    private JRadioButton crearOpcion(String texto) {
        JRadioButton opcion = new JRadioButton(texto);
        opcion.setFont(new Font(FUENTE, Font.PLAIN, 14));
        opcion.setForeground(TEXTO);
        opcion.setOpaque(false);
        opcion.setFocusPainted(false);
        opcion.setAlignmentX(Component.LEFT_ALIGNMENT);
        return opcion;
    }

    private void desaparcar() {
        try {
            HashMap<String, Object> session = new HashMap<>();
            session.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
            session = new Client().sentMessage("/desaparcar", session);
            if ((boolean) session.get("exito")) {
                estaAparcado = false;
                horaAparcado = "";
                mapaMadrid.setMyCar(null, null);
                actualizarEstadoVisual();
                cargarAparcamientosEnMapa();
            } else {
                mostrarAviso(TipoAviso.ERROR, "Algo ha ido mal", "No se ha podido liberar la plaza.");
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void cargarMiAparcamiento() {
        HashMap<String, Object> peticion = new HashMap<>();
        peticion.put("idUsuario", Integer.parseInt(usuarioActual.getId()));
        HashMap<String, Object> respuesta = new Client().sentMessage("/getAparcamientoActivo", peticion);
        if (!respuesta.containsKey("latitud")) {
            estaAparcado = false;
            actualizarEstadoVisual();
            return;
        }

        double lat = ((Number) respuesta.get("latitud")).doubleValue();
        double lon = ((Number) respuesta.get("longitud")).doubleValue();
        Object horaInicio = respuesta.get("horaInicio");
        horaAparcado = horaInicio == null ? "" : horaInicio.toString();
        if (horaAparcado.length() >= 16) {
            horaAparcado = horaAparcado.substring(11, 16);
        }
        estaAparcado = true;
        txtLatitud.setText(String.format(Locale.US, "%.5f", lat));
        txtLongitud.setText(String.format(Locale.US, "%.5f", lon));
        mapaMadrid.setMyCar(lat, lon);
        actualizarEstadoVisual();
    }

    private void actualizarEstadoVisual() {
        if (estaAparcado) {
            lblEstadoTexto.setText("<html><font color='#34c759'>●</font> <b>Aparcado</b> desde las <b>"
                    + horaAparcado + "</b><br><font color='#86868b'>Pulsa el botón cuando te vayas.</font></html>");
            btnAparcar.setEnabled(false);
            btnDesaparcar.setEnabled(true);
            txtLatitud.setEnabled(false);
            txtLongitud.setEnabled(false);
        } else {
            lblEstadoTexto.setText("<html><font color='#c7c7cc'>●</font> No hay ningún vehículo aparcado."
                    + "<br><font color='#86868b'>Elige un punto en el mapa.</font></html>");
            btnAparcar.setEnabled(true);
            btnDesaparcar.setEnabled(false);
            txtLatitud.setEnabled(true);
            txtLongitud.setEnabled(true);
        }
    }

    private String cargarAparcamientosEnMapa() {
        Client cliente = new Client();
        HashMap<String, Object> session = cliente.sentMessage("/getAparcamientos", new HashMap<>());
        String aparcamientos = (String) session.get("aparcamientos");
        if (mapaMadrid != null) {
            mapaMadrid.setMarkers(leerCochesActivos(aparcamientos));
            mapaMadrid.setPlazasLibres(new ArrayList<>()); // las de una consulta anterior pueden ser antiguas
        }
        cargarAvisosEnMapa();
        return aparcamientos;
    }

    // Pinta en el mapa los avisos de los últimos 10 minutos.
    // Si falla, el resto de la pantalla sigue funcionando: solo no se actualizan los avisos
    @SuppressWarnings("unchecked")
    private void cargarAvisosEnMapa() {
        try {
            HashMap<String, Object> session = new Client().sentMessage("/getAvisosRecientes", new HashMap<>());
            mapaMadrid.setAvisos(leerAvisos((List<Map<String, Object>>) session.get("avisos")));
        } catch (RuntimeException ex) {
            System.err.println("No se pudieron cargar los avisos: " + ex.getMessage());
        }
    }

    // Elige el color de cada aviso. Los rechazados no se pintan
    private List<AvisoMarker> leerAvisos(List<Map<String, Object>> avisos) {
        List<AvisoMarker> marcas = new ArrayList<>();
        for (Map<String, Object> aviso : avisos) {
            String validacion = (String) aviso.get("estadoValidacion");
            if (validacion.equals(EstadoValidacion.RECHAZADO.name())) {
                continue;
            }
            Color color;
            if (validacion.equals(EstadoValidacion.PENDIENTE.name())) {
                color = MadridMapPanel.COLOR_SIN_CONFIRMAR;
            } else if (aviso.get("estadoNotificado").equals(EstadoPlaza.LIBRE.name())) {
                color = MadridMapPanel.COLOR_LIBRE;
            } else {
                color = MadridMapPanel.COLOR_OCUPADA;
            }
            marcas.add(new AvisoMarker((double) aviso.get("latitud"), (double) aviso.get("longitud"), color));
        }
        return marcas;
    }

    private List<ParkingMarker> leerCochesActivos(String texto) {
        List<ParkingMarker> coches = new ArrayList<>();
        Pattern patron = Pattern.compile(
                "(Coche aparcado|Aparcamiento libre) en \\((-?\\d+(?:\\.\\d+)?),\\s*(-?\\d+(?:\\.\\d+)?)\\)");
        Matcher matcher = patron.matcher(texto == null ? "" : texto);
        while (matcher.find()) {
            coches.add(new ParkingMarker(
                    Double.parseDouble(matcher.group(2)),
                    Double.parseDouble(matcher.group(3)),
                    matcher.group(1).startsWith("Aparcamiento")));
        }
        return coches;
    }

    private static class ParkingMarker {
        private final double latitud;
        private final double longitud;
        private final boolean libre;

        private ParkingMarker(double latitud, double longitud, boolean libre) {
            this.latitud = latitud;
            this.longitud = longitud;
            this.libre = libre;
        }
    }

    // Aviso de un conductor: se pinta como un círculo del color de su estado
    private static class AvisoMarker {
        private final double latitud;
        private final double longitud;
        private final Color color;

        private AvisoMarker(double latitud, double longitud, Color color) {
            this.latitud = latitud;
            this.longitud = longitud;
            this.color = color;
        }
    }

    private static class MadridMapPanel extends JPanel {
        private static final Color COLOR_LIBRE = new Color(35, 165, 85);
        private static final Color COLOR_OCUPADA = new Color(220, 55, 55);
        private static final Color COLOR_SIN_CONFIRMAR = new Color(142, 142, 147);

        private static final double LAT_MIN = 40.30;
        private static final double LAT_MAX = 40.50;
        private static final double LON_MIN = -3.85;
        private static final double LON_MAX = -3.55;

        private List<ParkingMarker> markers = new ArrayList<>();
        private List<AvisoMarker> avisos = new ArrayList<>();
        private List<PlazaLibre> plazasLibres = new ArrayList<>();
        private MapClickListener clickListener;
        private Double myLatitude;
        private Double myLongitude;
        private double zoom = 1;
        private double centroLatitud = 40.4168;
        private double centroLongitud = -3.7038;
        private int ultimoX;
        private int ultimoY;
        private final Map<String, BufferedImage> teselas = new HashMap<>();
        private final Map<String, Boolean> teselasCargando = new HashMap<>();
        private final BufferedImage iconoLibre;
        private final BufferedImage iconoOcupada;
        private final BufferedImage iconoMio;

        private MadridMapPanel() {
            iconoLibre = cargarIcono("/markers/parking_libre.png");
            iconoOcupada = cargarIcono("/markers/parking_ocupado.png");
            iconoMio = cargarIcono("/markers/mi_parking.png");
            setPreferredSize(new Dimension(640, 470));
            setMinimumSize(new Dimension(620, 420));
            setOpaque(false); // las esquinas quedan transparentes para que el mapa se vea redondeado
            setToolTipText("Pulsa en el mapa para elegir una coordenada");
            setBackground(new Color(238, 241, 238));
            java.awt.event.MouseAdapter raton = new java.awt.event.MouseAdapter() {
                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    ultimoX = e.getX();
                    ultimoY = e.getY();
                }

                @Override
                public void mouseDragged(java.awt.event.MouseEvent e) {
                    double centroX = longitudAMundo(centroLongitud)
                            - (e.getX() - ultimoX);
                    double centroY = latitudAMundo(centroLatitud)
                            - (e.getY() - ultimoY);
                    centroLongitud = mundoALongitud(centroX);
                    centroLatitud = mundoALatitud(centroY);
                    ultimoX = e.getX();
                    ultimoY = e.getY();
                    repaint();
                }

                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (e.getClickCount() == 1 && clickListener != null) {
                        double lon = longitudDesdeX(e.getX());
                        double lat = latitudDesdeY(e.getY());
                        clickListener.clicked(lat, lon);
                    }
                }
            };
            addMouseListener(raton);
            addMouseMotionListener(raton);
            addMouseWheelListener(e -> cambiarZoom(e.getWheelRotation() < 0 ? 1 : -1));
        }

        private void setClickListener(MapClickListener clickListener) {
            this.clickListener = clickListener;
        }

        private void setMarkers(List<ParkingMarker> markers) {
            this.markers = markers;
            repaint();
        }

        private void setAvisos(List<AvisoMarker> avisos) {
            this.avisos = avisos;
            repaint();
        }

        private void setPlazasLibres(List<PlazaLibre> plazasLibres) {
            this.plazasLibres = plazasLibres;
            repaint();
        }

        // Mueve el mapa a un punto y lo acerca para que se vea bien la calle
        private void centrarEn(double latitud, double longitud) {
            zoom = Math.max(zoom, 3);
            centroLatitud = latitud;
            centroLongitud = longitud;
            repaint();
        }

        private boolean seVe(double latitud, double longitud) {
            return contains(xDesdeLongitud(longitud), yDesdeLatitud(latitud));
        }

        private void setMyCar(Double latitude, Double longitude) {
            myLatitude = latitude;
            myLongitude = longitude;
            repaint();
        }

        private BufferedImage cargarIcono(String ruta) {
            try (InputStream entrada = JVentana.class.getResourceAsStream(ruta)) {
                if (entrada == null) {
                    throw new IllegalStateException("No se encuentra el icono del mapa: " + ruta);
                }
                BufferedImage imagen = ImageIO.read(entrada);
                if (imagen == null) {
                    throw new IllegalStateException("El icono del mapa no es una imagen válida: " + ruta);
                }
                return imagen;
            } catch (IOException ex) {
                throw new IllegalStateException("No se puede cargar el icono del mapa: " + ruta, ex);
            }
        }

        private void cambiarZoom(int cambio) {
            zoom = Math.max(1, Math.min(5, zoom + cambio));
            repaint();
        }

        private void centrar() {
            zoom = 1;
            centroLatitud = 40.4168;
            centroLongitud = -3.7038;
            repaint();
        }

        private double rangoLatitud() {
            return (LAT_MAX - LAT_MIN) / zoom;
        }

        private double rangoLongitud() {
            return (LON_MAX - LON_MIN) / zoom;
        }

        private double longitudDesdeX(int x) {
            return mundoALongitud(xDesdeMundo(x));
        }

        private double latitudDesdeY(int y) {
            return mundoALatitud(yDesdeMundo(y));
        }

        private int xDesdeLongitud(double longitud) {
            return (int) (longitudAMundo(longitud) - longitudAMundo(centroLongitud) + getWidth() / 2.0);
        }

        private int yDesdeLatitud(double latitud) {
            return (int) (latitudAMundo(latitud) - latitudAMundo(centroLatitud) + getHeight() / 2.0);
        }

        private int xDesdeMundo(int x) {
            return (int) (longitudAMundo(centroLongitud) + x - getWidth() / 2.0);
        }

        private int yDesdeMundo(int y) {
            return (int) (latitudAMundo(centroLatitud) + y - getHeight() / 2.0);
        }

        private int nivelTeselas() {
            return 15 + (int) zoom - 1;
        }

        private double longitudAMundo(double longitud) {
            double tamano = 256 * Math.pow(2, nivelTeselas());
            return (longitud + 180) / 360 * tamano;
        }

        private double latitudAMundo(double latitud) {
            double seno = Math.sin(Math.toRadians(latitud));
            double tamano = 256 * Math.pow(2, nivelTeselas());
            return (0.5 - Math.log((1 + seno) / (1 - seno)) / (4 * Math.PI)) * tamano;
        }

        private double mundoALongitud(double mundo) {
            double tamano = 256 * Math.pow(2, nivelTeselas());
            return mundo / tamano * 360 - 180;
        }

        private double mundoALatitud(double mundo) {
            double tamano = 256 * Math.pow(2, nivelTeselas());
            double n = Math.PI - 2 * Math.PI * mundo / tamano;
            return Math.toDegrees(Math.atan(Math.sinh(n)));
        }

        private void dibujarTeselas(Graphics2D g) {
            int nivel = nivelTeselas();
            double centroX = longitudAMundo(centroLongitud);
            double centroY = latitudAMundo(centroLatitud);
            int inicioX = (int) Math.floor((centroX - getWidth() / 2.0) / 256);
            int finX = (int) Math.floor((centroX + getWidth() / 2.0) / 256);
            int inicioY = (int) Math.floor((centroY - getHeight() / 2.0) / 256);
            int finY = (int) Math.floor((centroY + getHeight() / 2.0) / 256);

            for (int tileX = inicioX; tileX <= finX; tileX++) {
                for (int tileY = inicioY; tileY <= finY; tileY++) {
                    int xNormalizado = Math.floorMod(tileX, 1 << nivel);
                    if (tileY < 0 || tileY >= (1 << nivel)) {
                        continue;
                    }
                    int x = (int) (tileX * 256 - centroX + getWidth() / 2.0);
                    int y = (int) (tileY * 256 - centroY + getHeight() / 2.0);
                    String clave = nivel + "/" + xNormalizado + "/" + tileY;
                    BufferedImage tesela = teselas.get(clave);
                    if (tesela != null) {
                        g.drawImage(tesela, x, y, null);
                    } else {
                        g.setColor(new Color(225, 232, 225));
                        g.fillRect(x, y, 256, 256);
                        cargarTesela(clave, nivel, xNormalizado, tileY);
                    }
                }
            }
        }

        private void cargarTesela(String clave, int nivel, int x, int y) {
            if (teselasCargando.putIfAbsent(clave, Boolean.TRUE) != null) {
                return;
            }
            Thread hilo = new Thread(() -> {
                try {
                    URLConnection conexion = new URL(
                            "https://tile.openstreetmap.org/" + nivel + "/" + x + "/" + y + ".png")
                            .openConnection();
                    conexion.setRequestProperty("User-Agent", "ParkNow/1.0");
                    BufferedImage imagen = ImageIO.read(conexion.getInputStream());
                    if (imagen != null) {
                        teselas.put(clave, imagen);
                    }
                } catch (IOException ex) {
                    System.err.println("No se pudo cargar el mapa: " + ex.getMessage());
                } finally {
                    teselasCargando.remove(clave);
                    SwingUtilities.invokeLater(this::repaint);
                }
            }, "cargar-mapa");
            hilo.setDaemon(true);
            hilo.start();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            // Todo lo que se dibuje a partir de aquí queda recortado con las esquinas redondeadas
            g.clip(new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            dibujarTeselas(g);

            g.setColor(new Color(0, 0, 0, 170));
            g.fillRoundRect(8, 8, 110, 26, 8, 8);
            g.setColor(Color.WHITE);
            g.drawString("Zoom " + (int) zoom + " de 5", 16, 26);
            g.setColor(new Color(50, 50, 50));
            g.drawString("© OpenStreetMap contributors", 8, getHeight() - 8);
            for (ParkingMarker marker : markers) {
                int x = xDesdeLongitud(marker.longitud);
                int y = yDesdeLatitud(marker.latitud);
                if (x < -20 || x > getWidth() + 20 || y < -25 || y > getHeight() + 20) {
                    continue;
                }
                if (marker.libre) {
                    dibujarPlazaLibre(g, x, y);
                    continue;
                }
                boolean isMyCar = myLatitude != null && myLongitude != null
                        && Math.abs(myLatitude - marker.latitud) < 0.00001
                        && Math.abs(myLongitude - marker.longitud) < 0.00001;
                if (!isMyCar) {
                    dibujarCoche(g, x, y, false);
                }
            }
            // Resultado de "Ver plazas de esta zona"
            for (PlazaLibre plaza : plazasLibres) {
                dibujarPlazaLibre(g, xDesdeLongitud(plaza.getLongitud()), yDesdeLatitud(plaza.getLatitud()));
            }
            for (AvisoMarker aviso : avisos) {
                dibujarAviso(g, xDesdeLongitud(aviso.longitud), yDesdeLatitud(aviso.latitud), aviso.color);
            }
            if (myLatitude != null && myLongitude != null) {
                int x = xDesdeLongitud(myLongitude);
                int y = yDesdeLatitud(myLatitude);
                dibujarCoche(g, x, y, true);
            }
            dibujarLeyenda(g);
            g.dispose();
        }

        private void dibujarCoche(Graphics2D g, int x, int y, boolean esMio) {
            dibujarIcono(g, x, y, esMio ? iconoMio : iconoOcupada);
        }

        private void dibujarPlazaLibre(Graphics2D g, int x, int y) {
            dibujarIcono(g, x, y, iconoLibre);
        }

        // Círculo de color con el borde blanco, centrado en el punto
        private void dibujarAviso(Graphics2D g, int x, int y, Color color) {
            g.setColor(Color.WHITE);
            g.fillOval(x - 10, y - 10, 20, 20);
            g.setColor(color);
            g.fillOval(x - 8, y - 8, 16, 16);
        }

        private void dibujarIcono(Graphics2D g, int x, int y, BufferedImage icono) {
            int tamano = 46;
            g.drawImage(icono, x - tamano / 2, y - tamano, tamano, tamano, null);
        }

        private void dibujarLeyenda(Graphics2D g) {
            int x = getWidth() - 172;
            int y = 8;
            g.setColor(new Color(255, 255, 255, 225));
            g.fillRoundRect(x, y, 164, 87, 16, 16);
            g.setColor(new Color(0, 0, 0, 30));
            g.drawRoundRect(x, y, 164, 87, 16, 16);
            g.setColor(TEXTO);
            g.setFont(g.getFont().deriveFont(Font.BOLD, 11f));
            g.drawString("Estado de las plazas", x + 10, y + 15);
            g.setFont(g.getFont().deriveFont(Font.PLAIN, 11f));
            g.setColor(COLOR_OCUPADA);
            g.fillOval(x + 11, y + 23, 12, 12);
            g.setColor(Color.DARK_GRAY);
            g.drawString("Ocupada", x + 30, y + 33);
            g.setColor(new Color(35, 100, 220));
            g.fillOval(x + 85, y + 23, 12, 12);
            g.setColor(Color.DARK_GRAY);
            g.drawString("La mía", x + 103, y + 33);
            g.setColor(COLOR_LIBRE);
            g.fillRoundRect(x + 11, y + 43, 12, 12, 3, 3);
            g.setColor(Color.DARK_GRAY);
            g.drawString("Libre", x + 30, y + 53);
            g.setColor(COLOR_SIN_CONFIRMAR);
            g.fillOval(x + 11, y + 63, 12, 12);
            g.setColor(Color.DARK_GRAY);
            g.drawString("Sin confirmar", x + 30, y + 73);
        }
    }

    // Panel con las esquinas redondeadas: se usa para las tarjetas, las cajas de texto y los iconos
    static class PanelRedondeado extends JPanel {
        private final int radio;
        private Color colorBorde; // null = sin borde

        PanelRedondeado(Color fondo, int radio) {
            this.radio = radio;
            setBackground(fondo);
            setOpaque(false); // el fondo lo pintamos nosotros, redondeado
        }

        private void setColorBorde(Color colorBorde) {
            this.colorBorde = colorBorde;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radio, radio);
            if (colorBorde != null) {
                g2.setColor(colorBorde);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radio, radio);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Botón con las esquinas redondeadas que se oscurece al pasar el ratón por encima
    private static class BotonRedondeado extends JButton {
        private final Color colorNormal;
        private final Color colorEncima;
        private boolean ratonEncima = false;

        private BotonRedondeado(String texto, Color colorNormal, Color colorEncima, Color colorTexto) {
            super(texto);
            this.colorNormal = colorNormal;
            this.colorEncima = colorEncima;
            setForeground(colorTexto);
            setFont(new Font(FUENTE, Font.BOLD, 13));
            setContentAreaFilled(false); // así Swing no pinta el fondo cuadrado
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(10, 16, 10, 16));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    ratonEncima = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    ratonEncima = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (!isEnabled()) {
                g2.setColor(DESACTIVADO);
            } else if (getModel().isPressed()) {
                g2.setColor(colorEncima.darker());
            } else if (ratonEncima) {
                g2.setColor(colorEncima);
            } else {
                g2.setColor(colorNormal);
            }
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g); // pinta el texto encima
        }
    }

    @FunctionalInterface
    private interface MapClickListener {
        void clicked(double latitud, double longitud);
    }
}
