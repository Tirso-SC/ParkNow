package icai.dtc.isw.domain;

/**
 * Nivel de un usuario según sus puntos de colaboración.
 */
public enum NivelUsuario {
    // Tienen que estar ordenados de menos a más puntos
    /** Nivel inicial, desde 0 puntos. */
    NOVATO("Novato", 0, "🚗"),
    /** Desde 50 puntos. */
    COLABORADOR("Colaborador", 50, "🅿️"),
    /** Desde 200 puntos. */
    EXPERTO("Experto", 200, "⭐"),
    /** Desde 500 puntos. */
    LEYENDA("Leyenda", 500, "🏆");

    private final String nombre;
    private final int puntosMinimos;
    private final String emoticono;

    NivelUsuario(String nombre, int puntosMinimos, String emoticono) {
        this.nombre = nombre;
        this.puntosMinimos = puntosMinimos;
        this.emoticono = emoticono;
    }

    /**
     * Calcula el nivel que corresponde a unos puntos.
     *
     * @param puntos puntos totales del usuario
     * @return el nivel más alto que alcanza
     */
    public static NivelUsuario desdePuntos(int puntos) {
        NivelUsuario nivel = NOVATO;
        for (NivelUsuario candidato : values()) {
            if (puntos >= candidato.puntosMinimos) {
                nivel = candidato;
            }
        }
        return nivel;
    }

    /**
     * Devuelve el nombre del nivel tal como se enseña al usuario.
     *
     * @return por ejemplo "Colaborador"
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Devuelve los puntos necesarios para tener este nivel.
     *
     * @return puntos mínimos
     */
    public int getPuntosMinimos() {
        return puntosMinimos;
    }

    /**
     * Devuelve el emoticono del nivel.
     *
     * @return emoticono
     */
    public String getEmoticono() {
        return emoticono;
    }
}
