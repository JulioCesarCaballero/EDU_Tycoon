package io.moviles.IPN_Tycoon.engine

/** Lo que ocurrió en el campus mientras el jugador no estaba. */
data class ResumenAusencia(
    val segundosFuera: Long,
    val edificiosCompletados: Int,
    val montoPorCobrar: Long
)

/**
 * Avanza la producción de los edificios según el tiempo real transcurrido fuera del juego.
 * Cada edificio acumula como máximo un ciclo, igual que durante la partida: la ganancia
 * queda en su burbuja hasta que el jugador la cobra.
 *
 * No depende de libGDX, así que se puede probar con pruebas unitarias.
 */
object ProgresoAusencia {

    /** Ausencias más cortas no muestran la ventana de resumen. */
    const val SEGUNDOS_MINIMOS_RESUMEN = 60L

    /** Resumen que todavía no se ha mostrado al jugador. */
    private var pendiente: ResumenAusencia? = null

    /**
     * Aplica la ausencia entre [desdeMillis] y [ahoraMillis].
     * Si el reloj del dispositivo retrocedió, no avanza nada.
     */
    fun aplicar(desdeMillis: Long, ahoraMillis: Long): ResumenAusencia {
        val segundos = ((ahoraMillis - desdeMillis) / 1000L).coerceAtLeast(0L)
        val completados = if (segundos > 0L) BuildingIncomeManager.actualizar(segundos.toFloat()) else emptyList()
        val resumen = ResumenAusencia(
            segundosFuera        = segundos,
            edificiosCompletados = completados.size,
            montoPorCobrar       = BuildingIncomeManager.totalPorCobrar()
        )
        if (segundos >= SEGUNDOS_MINIMOS_RESUMEN && completados.isNotEmpty()) pendiente = resumen
        return resumen
    }

    /** Devuelve el resumen pendiente (una sola vez), o null si no hay nada que mostrar. */
    fun consumirResumen(): ResumenAusencia? = pendiente.also { pendiente = null }

    fun descartar() { pendiente = null }
}
