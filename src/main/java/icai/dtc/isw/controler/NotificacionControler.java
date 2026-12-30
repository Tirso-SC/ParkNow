package icai.dtc.isw.controler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import icai.dtc.isw.dao.NotificacionDAO;
import icai.dtc.isw.domain.AlertaPlaza;
import icai.dtc.isw.domain.AvisoPlaza;
import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.NotificacionEstado;
import icai.dtc.isw.domain.ObservadorPlaza;

/**
 * Recibe los avisos de estado de las plazas y decide cuáles se validan.
 * También gestiona las alertas de plaza liberada y los avisos que generan.
 */
public class NotificacionControler {

    /** Dos avisos a menos de esta distancia son de la misma plaza. */
    public static final double DISTANCIA_MISMA_PLAZA_METROS = 20;

    NotificacionDAO notificacionDAO = new NotificacionDAO();
    GestorPuntos gestorPuntos = new GestorPuntos();

    /** Radio mínimo y máximo de una alerta, en metros. */
    public static final int RADIO_MINIMO_METROS = 50;
    public static final int RADIO_MAXIMO_METROS = 1000;

    private final PublicadorPlazas publicador;

    /** Crea el controlador con su propio publicador. */
    public NotificacionControler() {
        this(new PublicadorPlazas());
    }

    /**
     * Crea el controlador.
     *
     * @param publicador publicador al que se suscriben las alertas
     */
    public NotificacionControler(PublicadorPlazas publicador) {
        this.publicador = publicador;
    }

    /**
     * Procesa el aviso de un conductor sobre una plaza.
     * Es synchronized para que dos avisos a la vez no den puntos dos veces.
     * Solo funciona si todas las peticiones usan el mismo objeto NotificacionControler.
     *
     * @param idUsuario id del conductor que avisa
     * @param lat latitud de la plaza, en grados
     * @param lon longitud de la plaza, en grados
     * @param estado estado del que avisa
     * @return "exito" (false si es repetido), "mensaje" y, si gana puntos, "puntosGanados"
     */
    public synchronized HashMap<String, Object> notificarEstado(int idUsuario, double lat, double lon,
                                                                EstadoPlaza estado) {
        HashMap<String, Object> respuesta = new HashMap<>();
        NotificacionEstado nuevo = new NotificacionEstado(idUsuario, lat, lon, estado);

        // 1) Caducamos los avisos antiguos y buscamos los recientes de esta plaza
        notificacionDAO.caducarPendientes();
        ArrayList<NotificacionEstado> recientes =
                notificacionDAO.getRecientesCerca(lat, lon, DISTANCIA_MISMA_PLAZA_METROS);

        if (esRepetido(recientes, nuevo)) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Ya has avisado de esta plaza");
            return respuesta;
        }

        // 2) Guardamos el aviso como pendiente y decidimos qué avisos cambian
        nuevo.setId(notificacionDAO.insertar(nuevo));
        int puntosGanados = 0;
        for (NotificacionEstado aviso : decidirValidacion(recientes, nuevo)) {
            // 3) Guardamos cada cambio. Los validados dan puntos a su autor
            if (aviso.getEstadoValidacion() == EstadoValidacion.VALIDADO) {
                int puntos = gestorPuntos.concederPuntos(aviso);
                if (aviso == nuevo) {
                    puntosGanados = puntos;
                }
            } else {
                notificacionDAO.cambiarEstado(aviso.getId(), aviso.getEstadoValidacion(), 0);
            }
        }

        respuesta.put("exito", true);
        if (nuevo.getEstadoValidacion() == EstadoValidacion.VALIDADO) {
            respuesta.put("mensaje", "Aviso validado, +" + GestorPuntos.PUNTOS_POR_AVISO + " puntos");
            respuesta.put("puntosGanados", puntosGanados);
        } else {
            respuesta.put("mensaje", "Aviso pendiente de confirmar");
        }
        return respuesta;
    }

    /**
     * Devuelve los avisos de los últimos 10 minutos.
     *
     * @return avisos, del más antiguo al más nuevo
     */
    public ArrayList<NotificacionEstado> getAvisosRecientes() {
        return notificacionDAO.getRecientes();
    }

    /**
     * Comprueba si el conductor ya había avisado de la plaza. No usa la base de datos.
     *
     * @param recientes avisos recientes de la misma plaza
     * @param nuevo aviso que acaba de llegar
     * @return true si ya hay un aviso del mismo conductor
     */
    public boolean esRepetido(List<NotificacionEstado> recientes, NotificacionEstado nuevo) {
        for (NotificacionEstado aviso : recientes) {
            if (aviso.getIdUsuario() == nuevo.getIdUsuario()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Decide qué avisos se validan y cuáles se rechazan. No usa la base de datos:
     * solo cambia el estado de los objetos que recibe.
     *
     * @param recientes avisos recientes de la misma plaza, sin el nuevo
     * @param nuevo aviso que acaba de llegar, todavía pendiente
     * @return avisos que han cambiado de estado (vacía si nadie confirma el nuevo)
     */
    public ArrayList<NotificacionEstado> decidirValidacion(List<NotificacionEstado> recientes,
                                                           NotificacionEstado nuevo) {
        ArrayList<NotificacionEstado> cambiados = new ArrayList<>();

        // Hace falta que otro conductor haya avisado de lo mismo y que su aviso no esté rechazado
        boolean confirmado = false;
        for (NotificacionEstado aviso : recientes) {
            if (aviso.getIdUsuario() != nuevo.getIdUsuario()
                    && aviso.getEstadoNotificado() == nuevo.getEstadoNotificado()
                    && aviso.getEstadoValidacion() != EstadoValidacion.RECHAZADO) {
                confirmado = true;
            }
        }
        if (!confirmado) {
            return cambiados;
        }

        // Solo cambian los pendientes: los que coinciden se validan y los contrarios se rechazan
        for (NotificacionEstado aviso : recientes) {
            if (aviso.getEstadoValidacion() == EstadoValidacion.PENDIENTE) {
                if (aviso.getEstadoNotificado() == nuevo.getEstadoNotificado()) {
                    aviso.setEstadoValidacion(EstadoValidacion.VALIDADO);
                } else {
                    aviso.setEstadoValidacion(EstadoValidacion.RECHAZADO);
                }
                cambiados.add(aviso);
            }
        }
        nuevo.setEstadoValidacion(EstadoValidacion.VALIDADO);
        cambiados.add(nuevo);
        return cambiados;
    }

    // ---------- Alertas de plaza liberada ----------

    /**
     * Suscribe las alertas activas guardadas. Se llama una vez, al arrancar el servidor.
     *
     * @return número de alertas suscritas
     */
    public int suscribirAlertasGuardadas() {
        List<AlertaPlaza> alertas = notificacionDAO.getAlertasActivas();
        for (AlertaPlaza alerta : alertas) {
            publicador.suscribir(alerta);
        }
        return alertas.size();
    }

    /**
     * Crea una alerta y la suscribe a las plazas que se liberen.
     *
     * @param idUsuario id del conductor
     * @param lat latitud del punto, en grados
     * @param lon longitud del punto, en grados
     * @param radio distancia máxima a la que interesa una plaza, en metros
     * @return alerta creada
     * @throws IllegalArgumentException si el punto o el radio no son válidos
     */
    public AlertaPlaza crearAlerta(int idUsuario, double lat, double lon, int radio) {
        // Escrito con "!" para que también se rechacen los valores NaN
        if (!(Math.abs(lat) <= 90 && Math.abs(lon) <= 180)) {
            throw new IllegalArgumentException("Coordenadas no válidas.");
        }
        if (radio < RADIO_MINIMO_METROS || radio > RADIO_MAXIMO_METROS) {
            throw new IllegalArgumentException("El radio tiene que estar entre " + RADIO_MINIMO_METROS
                    + " y " + RADIO_MAXIMO_METROS + " metros.");
        }
        AlertaPlaza alerta = new AlertaPlaza(idUsuario, lat, lon, radio);
        alerta.setId(notificacionDAO.guardarAlerta(alerta));
        publicador.suscribir(alerta);
        return alerta;
    }

    /**
     * Desactiva una alerta del conductor, que deja de recibir avisos de ella.
     *
     * @param idUsuario id del conductor
     * @param idAlerta id de la alerta
     * @return false si la alerta no existe, no es suya o ya estaba desactivada
     */
    public boolean desactivarAlerta(int idUsuario, int idAlerta) {
        if (!notificacionDAO.desactivarAlerta(idAlerta, idUsuario)) {
            return false;
        }
        for (ObservadorPlaza observador : publicador.getObservadores()) {
            if (observador instanceof AlertaPlaza && ((AlertaPlaza) observador).getId() == idAlerta) {
                ((AlertaPlaza) observador).desactivar();
                publicador.desuscribir(observador);
            }
        }
        return true;
    }

    /**
     * Devuelve las alertas activas de un conductor.
     *
     * @param idUsuario id del conductor
     * @return alertas, de la más antigua a la más nueva
     */
    public ArrayList<AlertaPlaza> getAlertas(int idUsuario) {
        ArrayList<AlertaPlaza> alertas = notificacionDAO.getAlertasActivas();
        alertas.removeIf(alerta -> alerta.getIdUsuario() != idUsuario);
        return alertas;
    }

    /**
     * Devuelve los avisos de plaza liberada que el conductor no ha leído.
     *
     * @param idUsuario id del conductor
     * @return avisos, del más nuevo al más antiguo
     */
    public ArrayList<AvisoPlaza> getAvisosPendientes(int idUsuario) {
        return notificacionDAO.getAvisosPlaza(idUsuario, true);
    }

    /**
     * Devuelve los avisos de las últimas 24 horas y los marca como leídos.
     * En la lista devuelta, los que eran nuevos siguen apareciendo como no leídos.
     *
     * @param idUsuario id del conductor
     * @return avisos, del más nuevo al más antiguo
     */
    public ArrayList<AvisoPlaza> leerAvisos(int idUsuario) {
        ArrayList<AvisoPlaza> avisos = notificacionDAO.getAvisosPlaza(idUsuario, false);
        if (!avisos.isEmpty()) {
            notificacionDAO.marcarAvisosLeidos(idUsuario, avisos.get(0).getId());
        }
        return avisos;
    }
}
