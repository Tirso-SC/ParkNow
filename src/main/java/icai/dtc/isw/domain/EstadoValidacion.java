package icai.dtc.isw.domain;

/**
 * Situación de un aviso: si otro conductor lo ha confirmado o no.
 */
public enum EstadoValidacion {
    /** Nadie lo ha confirmado todavía. */
    PENDIENTE,
    /** Otro conductor ha avisado de lo mismo. */
    VALIDADO,
    /** Ha caducado o se ha confirmado el estado contrario. */
    RECHAZADO
}
