package icai.dtc.isw.ui;

import java.awt.AWTException;
import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import javax.swing.SwingUtilities;

import icai.dtc.isw.client.Client;
import icai.dtc.isw.domain.AvisoPlaza;

/**
 * Pregunta cada 30 segundos al servidor si hay avisos de plaza liberada
 * y los muestra como notificación del sistema operativo.
 * Trabaja en un hilo aparte para que la ventana no se quede bloqueada.
 */
public class NotificadorEscritorio {

    private static final long INTERVALO_MS = 30_000;

    private final Image icono;
    private final Runnable alPulsar;
    private final IntConsumer alCambiarPendientes;

    // Hilo de la sesión actual. Es null cuando no hay ningún conductor conectado
    private volatile Thread hilo;
    private TrayIcon iconoBandeja;

    /**
     * Crea el notificador, todavía parado.
     *
     * @param icono imagen que se ve en la barra de tareas
     * @param alPulsar qué hacer cuando se pulsa la notificación
     * @param alCambiarPendientes recibe cuántos avisos hay sin leer después de cada consulta
     */
    public NotificadorEscritorio(Image icono, Runnable alPulsar, IntConsumer alCambiarPendientes) {
        this.icono = icono;
        this.alPulsar = alPulsar;
        this.alCambiarPendientes = alCambiarPendientes;
    }

    /**
     * Empieza a preguntar por los avisos de un conductor.
     *
     * @param idUsuario id del conductor que ha iniciado sesión
     */
    public void iniciar(int idUsuario) {
        parar();
        ponerIconoEnBandeja();
        Thread nuevo = new Thread(() -> consultarHastaParar(idUsuario), "avisos-plaza");
        nuevo.setDaemon(true); // no impide que se cierre la aplicación
        hilo = nuevo;
        nuevo.start();
    }

    /** Deja de preguntar y quita el icono de la barra de tareas. */
    public void parar() {
        Thread anterior = hilo;
        hilo = null;
        if (anterior != null) {
            anterior.interrupt();
        }
        if (iconoBandeja != null) {
            SystemTray.getSystemTray().remove(iconoBandeja);
            iconoBandeja = null;
        }
    }

    // En algunos Linux no hay barra de tareas: entonces solo se actualiza el botón "Avisos"
    private void ponerIconoEnBandeja() {
        if (!SystemTray.isSupported()) {
            return;
        }
        TrayIcon nuevo = new TrayIcon(icono, "ParkNow");
        nuevo.setImageAutoSize(true);
        nuevo.addActionListener(e -> alPulsar.run());
        try {
            SystemTray.getSystemTray().add(nuevo);
            iconoBandeja = nuevo;
        } catch (AWTException ex) {
            System.err.println("No se pudo poner el icono en la barra de tareas: " + ex.getMessage());
        }
    }

    private void consultarHastaParar(int idUsuario) {
        // Avisos ya enseñados: siguen sin leer hasta abrir la pantalla, pero no se repiten
        Set<Integer> mostrados = new HashSet<>();
        Thread yo = Thread.currentThread();
        while (hilo == yo) {
            try {
                List<AvisoPlaza> pendientes = pedirPendientes(idUsuario);
                SwingUtilities.invokeLater(() -> {
                    // Si mientras tanto se ha cerrado la sesión, no se enseña nada
                    if (hilo == yo) {
                        mostrar(pendientes, mostrados);
                    }
                });
            } catch (RuntimeException ex) {
                System.err.println("No se pudieron consultar los avisos: " + ex.getMessage());
            }
            try {
                Thread.sleep(INTERVALO_MS);
            } catch (InterruptedException ex) {
                return;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<AvisoPlaza> pedirPendientes(int idUsuario) {
        HashMap<String, Object> session = new HashMap<>();
        session.put("idUsuario", idUsuario);
        session = new Client().sentMessage("/getAvisosPendientes", session);
        return (List<AvisoPlaza>) session.get("avisos");
    }

    // Se ejecuta siempre en el hilo de Swing
    private void mostrar(List<AvisoPlaza> pendientes, Set<Integer> mostrados) {
        alCambiarPendientes.accept(pendientes.size());

        AvisoPlaza primero = null;
        int nuevos = 0;
        for (AvisoPlaza aviso : pendientes) {
            if (mostrados.add(aviso.getId())) {
                nuevos++;
                if (primero == null) {
                    primero = aviso;
                }
            }
        }
        if (nuevos > 0 && iconoBandeja != null) {
            iconoBandeja.displayMessage("Plaza liberada", textoNotificacion(nuevos, primero),
                    TrayIcon.MessageType.INFO);
        }
    }

    /**
     * Escribe el texto de la notificación.
     *
     * @param nuevos número de avisos nuevos
     * @param masReciente el más reciente de ellos
     * @return texto que ve el conductor
     */
    static String textoNotificacion(int nuevos, AvisoPlaza masReciente) {
        if (nuevos > 1) {
            return "Se han liberado " + nuevos + " plazas cerca de tus alertas.";
        }
        return "Se ha liberado una plaza a " + masReciente.getDistanciaMetros()
                + " m de tu alerta (" + textoHace(masReciente.getMinutos()) + ").";
    }

    /**
     * Escribe cuánto tiempo ha pasado.
     *
     * @param minutos minutos que han pasado
     * @return por ejemplo "ahora mismo", "hace 5 min" o "hace 2 h"
     */
    static String textoHace(int minutos) {
        if (minutos < 1) {
            return "ahora mismo";
        }
        return minutos < 60 ? "hace " + minutos + " min" : "hace " + minutos / 60 + " h";
    }
}
