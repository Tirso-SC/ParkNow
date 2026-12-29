package icai.dtc.isw.controler;

import icai.dtc.isw.dao.CustomerDAO;
import icai.dtc.isw.dao.NotificacionDAO;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.NivelUsuario;
import icai.dtc.isw.domain.NotificacionEstado;

/**
 * Concede los puntos de colaboración y actualiza el nivel de los usuarios.
 */
public class GestorPuntos {

    /** Puntos que da un aviso validado. */
    public static final int PUNTOS_POR_AVISO = 10;

    CustomerDAO customerDAO = new CustomerDAO();
    NotificacionDAO notificacionDAO = new NotificacionDAO();

    /**
     * Guarda el aviso como validado y da los puntos a su autor.
     * Si el aviso ya había dado puntos, no hace nada.
     *
     * @param aviso aviso que se valida
     * @return puntos concedidos, o 0 si ya los tenía
     */
    public int concederPuntos(NotificacionEstado aviso) {
        if (aviso.getPuntosConcedidos() > 0) {
            return 0;
        }
        // Primero se marca el aviso: si en la base de datos ya no estaba pendiente, no da puntos
        if (!notificacionDAO.cambiarEstado(aviso.getId(), EstadoValidacion.VALIDADO, PUNTOS_POR_AVISO)) {
            return 0;
        }
        aviso.setPuntosConcedidos(PUNTOS_POR_AVISO);

        int total = customerDAO.getPuntos(aviso.getIdUsuario()) + PUNTOS_POR_AVISO;
        customerDAO.sumarPuntos(aviso.getIdUsuario(), PUNTOS_POR_AVISO, NivelUsuario.desdePuntos(total));
        return PUNTOS_POR_AVISO;
    }
}
