package icai.dtc.isw.controler;

import java.util.ArrayList;
import java.util.List;

import icai.dtc.isw.dao.NotificacionDAO;
import icai.dtc.isw.domain.Aparcamiento;
import icai.dtc.isw.domain.AvisoPlaza;
import icai.dtc.isw.domain.ObservadorPlaza;

/**
 * Publicador del patrón Observer: cuando se libera una plaza, avisa a todas las alertas suscritas.
 * Los métodos son synchronized porque cada cliente se atiende en un hilo distinto.
 */
public class PublicadorPlazas {

    private final List<ObservadorPlaza> observadores = new ArrayList<>();

    NotificacionDAO notificacionDAO = new NotificacionDAO();

    /**
     * Añade un observador.
     *
     * @param observador observador que quiere recibir las plazas liberadas
     */
    public synchronized void suscribir(ObservadorPlaza observador) {
        observadores.add(observador);
    }

    /**
     * Quita un observador.
     *
     * @param observador observador que deja de recibir las plazas liberadas
     */
    public synchronized void desuscribir(ObservadorPlaza observador) {
        observadores.remove(observador);
    }

    /**
     * Devuelve los observadores suscritos.
     *
     * @return copia de la lista
     */
    public synchronized List<ObservadorPlaza> getObservadores() {
        return new ArrayList<>(observadores);
    }

    /**
     * Avisa a todos los observadores de que se ha liberado una plaza y guarda los avisos que generen.
     * Si un aviso no se puede guardar, sigue con los demás.
     *
     * @param aparcamiento aparcamiento que acaba de terminar
     */
    public synchronized void notificar(Aparcamiento aparcamiento) {
        for (ObservadorPlaza observador : observadores) {
            observador.actualizar(aparcamiento);
            AvisoPlaza aviso = observador.recogerAviso();
            if (aviso != null) {
                try {
                    notificacionDAO.guardarAvisoPlaza(aviso.getIdAlerta(), aviso.getIdAparcamiento());
                } catch (RuntimeException ex) {
                    System.err.println("No se pudo avisar a la alerta " + aviso.getIdAlerta()
                            + ": " + ex.getMessage());
                }
            }
        }
    }
}
