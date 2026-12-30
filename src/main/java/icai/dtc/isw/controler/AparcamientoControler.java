package icai.dtc.isw.controler;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import icai.dtc.isw.dao.AparcamientoDAO;
import icai.dtc.isw.dao.CustomerDAO;
import icai.dtc.isw.dao.NotificacionDAO;
import icai.dtc.isw.domain.Aparcamiento;
import icai.dtc.isw.domain.EstadoPlaza;
import icai.dtc.isw.domain.EstadoValidacion;
import icai.dtc.isw.domain.NotificacionEstado;
import icai.dtc.isw.domain.PlazaLibre;
import icai.dtc.isw.util.Distancia;

/**
 * Termina los aparcamientos y busca las plazas que se han liberado cerca de un punto.
 */
public class AparcamientoControler {

    /** Distancia máxima entre el punto consultado y una plaza libre. */
    public static final double RADIO_PLAZAS_LIBRES_METROS = 300;

    /** Dos coches a menos de esta distancia están en la misma plaza (el largo de un coche). */
    public static final double DISTANCIA_MISMO_COCHE_METROS = 5;

    AparcamientoDAO aparcamientoDAO = new AparcamientoDAO();
    CustomerDAO customerDAO = new CustomerDAO();
    NotificacionDAO notificacionDAO = new NotificacionDAO();

    private final PublicadorPlazas publicador;

    /**
     * Crea el controlador.
     *
     * @param publicador el que avisa a las alertas cuando se libera una plaza
     */
    public AparcamientoControler(PublicadorPlazas publicador) {
        this.publicador = publicador;
    }

    /**
     * Termina el aparcamiento activo del conductor y avisa a las alertas cercanas.
     *
     * @param idUsuario id del conductor
     * @return aparcamiento que ha terminado, o null si no tenía ninguno activo
     */
    public Aparcamiento desaparcar(int idUsuario) {
        Aparcamiento terminado = aparcamientoDAO.finalizar(idUsuario);
        if (terminado != null) {
            publicador.notificar(terminado);
        }
        return terminado;
    }

    /**
     * Busca las plazas liberadas en los últimos 10 minutos a menos de 300 m de un punto.
     *
     * @param lat latitud del punto, en grados
     * @param lon longitud del punto, en grados
     * @return plazas libres, de la más cercana a la más lejana
     */
    public ArrayList<PlazaLibre> getPlazasLibresCerca(double lat, double lon) {
        return elegirPlazasLibres(lat, lon, aparcamientoDAO.getLiberadosRecientes(),
                notificacionDAO.getRecientes(), customerDAO.getCochesAparcadosAhora(), LocalDateTime.now());
    }

    /**
     * Elige las plazas libres cercanas. No usa la base de datos.
     * Una plaza cuenta como libre si un conductor se ha ido de ella o si hay un aviso "Libre" validado,
     * salvo que después haya aparcado otro coche o se haya validado un aviso "Ocupada".
     *
     * @param lat latitud del punto consultado, en grados
     * @param lon longitud del punto consultado, en grados
     * @param liberados aparcamientos que han terminado hace poco
     * @param avisos avisos de estado recientes
     * @param coches coordenadas {latitud, longitud} de los coches aparcados ahora
     * @param ahora momento de la consulta
     * @return plazas libres, de la más cercana a la más lejana
     */
    ArrayList<PlazaLibre> elegirPlazasLibres(double lat, double lon, List<Aparcamiento> liberados,
                                             List<NotificacionEstado> avisos, List<double[]> coches,
                                             LocalDateTime ahora) {
        ArrayList<PlazaLibre> libres = new ArrayList<>();

        // 1) Plazas que ha dejado un conductor de ParkNow
        for (Aparcamiento liberado : liberados) {
            anadirSiSigueLibre(libres, lat, lon, liberado.getLatitud(), liberado.getLongitud(),
                    liberado.getHoraFin(), DISTANCIA_MISMO_COCHE_METROS, avisos, coches, ahora);
        }

        // 2) Plazas de las que han avisado varios conductores. El radio para no repetirlas es mayor,
        //    porque quien avisa marca la plaza desde fuera
        for (NotificacionEstado aviso : avisos) {
            if (esValidado(aviso, EstadoPlaza.LIBRE)) {
                anadirSiSigueLibre(libres, lat, lon, aviso.getLatitud(), aviso.getLongitud(),
                        aviso.getFecha(), NotificacionControler.DISTANCIA_MISMA_PLAZA_METROS, avisos, coches, ahora);
            }
        }

        libres.sort(Comparator.comparingInt(PlazaLibre::getDistanciaMetros));
        return libres;
    }

    // Añade la plaza a la lista si está cerca, no está ya en la lista y nadie la ha ocupado después
    private void anadirSiSigueLibre(List<PlazaLibre> libres, double lat, double lon,
                                    double latPlaza, double lonPlaza, LocalDateTime fecha,
                                    double distanciaRepetida, List<NotificacionEstado> avisos,
                                    List<double[]> coches, LocalDateTime ahora) {
        double distancia = Distancia.distanciaMetros(lat, lon, latPlaza, lonPlaza);
        if (distancia >= RADIO_PLAZAS_LIBRES_METROS) {
            return;
        }
        for (PlazaLibre libre : libres) {
            if (Distancia.distanciaMetros(latPlaza, lonPlaza,
                    libre.getLatitud(), libre.getLongitud()) < distanciaRepetida) {
                return;
            }
        }
        for (double[] coche : coches) {
            if (Distancia.distanciaMetros(latPlaza, lonPlaza, coche[0], coche[1]) < DISTANCIA_MISMO_COCHE_METROS) {
                return;
            }
        }
        for (NotificacionEstado aviso : avisos) {
            if (esValidado(aviso, EstadoPlaza.OCUPADA) && aviso.getFecha().isAfter(fecha)
                    && Distancia.distanciaMetros(latPlaza, lonPlaza, aviso.getLatitud(), aviso.getLongitud())
                    < NotificacionControler.DISTANCIA_MISMA_PLAZA_METROS) {
                return;
            }
        }
        int minutos = (int) Math.max(0, Duration.between(fecha, ahora).toMinutes());
        libres.add(new PlazaLibre(latPlaza, lonPlaza, (int) Math.round(distancia), minutos));
    }

    private boolean esValidado(NotificacionEstado aviso, EstadoPlaza estado) {
        return aviso.getEstadoValidacion() == EstadoValidacion.VALIDADO && aviso.getEstadoNotificado() == estado;
    }
}
