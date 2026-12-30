package icai.dtc.isw.domain;

/**
 * Observador del patrón Observer: quiere enterarse de las plazas que se liberan.
 * Está en domain para que el dominio no dependa de los controladores.
 */
public interface ObservadorPlaza {

    /**
     * Se llama cada vez que un conductor deja libre una plaza.
     *
     * @param aparcamiento aparcamiento que acaba de terminar
     */
    void actualizar(Aparcamiento aparcamiento);

    /**
     * Entrega el aviso que ha generado la última plaza liberada y lo olvida.
     *
     * @return aviso generado, o null si la plaza no le interesaba
     */
    AvisoPlaza recogerAviso();
}
