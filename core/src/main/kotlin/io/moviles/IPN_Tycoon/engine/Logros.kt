package io.moviles.IPN_Tycoon.engine

import io.moviles.IPN_Tycoon.GameState
import io.moviles.IPN_Tycoon.PropiedadRepository

/** Foto de los datos del campus con los que se miden los logros. */
data class EstadoCampus(
    val edificios: Long = 0,
    val mejoras: Long = 0,
    val alumnos: Long = 0,
    val dinero: Long = 0,
    val reputacionDecisiones: Long = 0,
    val cobros: Long = 0,
    val ciclos: Long = 0
)

data class Logro(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val meta: Long,
    val recompensa: Long,
    val valor: (EstadoCampus) -> Long
)

enum class EstadoLogro { EN_PROGRESO, POR_RECLAMAR, RECLAMADO }

/**
 * Logros de la partida. Un logro completado se queda completado aunque después
 * bajen los datos (por ejemplo, al gastar dinero), y su recompensa se cobra una sola vez.
 *
 * No depende de libGDX, así que se puede probar con pruebas unitarias.
 */
object GestorLogros {

    val CATALOGO = listOf(
        Logro("primer_edificio", "Primera piedra", "Compra tu primer edificio", 1, 25_000L) { it.edificios },
        Logro("campus_en_marcha", "Campus en marcha", "Ten 3 edificios", 3, 75_000L) { it.edificios },
        Logro("ciudad_politecnica", "Ciudad politécnica", "Ten 8 edificios", 8, 400_000L) { it.edificios },
        Logro("remodelacion", "Remodelación", "Mejora edificios 3 veces", 3, 100_000L) { it.mejoras },
        Logro("mil_alumnos", "Matrícula creciente", "Alcanza 1000 alumnos", 1_000, 100_000L) { it.alumnos },
        Logro("tres_mil_alumnos", "Cupo lleno", "Alcanza 3000 alumnos", 3_000, 300_000L) { it.alumnos },
        Logro("cobrador", "Caja abierta", "Cobra 10 burbujas", 10, 50_000L) { it.cobros },
        Logro("tesorero", "Tesorero experto", "Cobra 100 burbujas", 100, 500_000L) { it.cobros },
        Logro("millonario", "Presupuesto sano", "Junta 2 millones", 2_000_000L, 100_000L) { it.dinero },
        Logro("prestigio", "Prestigio", "Gana 20 puntos de reputación con decisiones", 20, 150_000L) { it.reputacionDecisiones },
        Logro("veterano", "Dirección constante", "Completa 20 ciclos", 20, 100_000L) { it.ciclos }
    )

    private val completados = mutableSetOf<String>()
    private val reclamados = mutableSetOf<String>()

    /** Burbujas de ingresos cobradas en esta partida. */
    var cobros: Long = 0
        private set

    fun registrarCobro() { cobros++ }

    fun estadoActual(): EstadoCampus {
        val comprados = PropiedadRepository.propiedades.values.filter { it.comprada }
        return EstadoCampus(
            edificios            = comprados.size.toLong(),
            mejoras              = comprados.sumOf { (it.nivel - 1).coerceAtLeast(0) }.toLong(),
            alumnos              = comprados.sumOf { it.baseAlumnos * it.nivel }.toLong(),
            dinero               = GameState.dinero,
            reputacionDecisiones = GameState.reputacionBonus.toLong(),
            cobros               = cobros,
            ciclos               = GameState.ciclosJugados.toLong()
        )
    }

    /** Marca los logros que acaban de cumplirse y los devuelve. */
    fun revisar(estado: EstadoCampus = estadoActual()): List<Logro> =
        CATALOGO.filter { it.id !in completados && it.valor(estado) >= it.meta }
            .onEach { completados += it.id }

    fun estadoDe(logro: Logro): EstadoLogro = when (logro.id) {
        in reclamados  -> EstadoLogro.RECLAMADO
        in completados -> EstadoLogro.POR_RECLAMAR
        else           -> EstadoLogro.EN_PROGRESO
    }

    /** Avance visible del logro, entre 0 y su meta. */
    fun avance(logro: Logro, estado: EstadoCampus = estadoActual()): Long =
        if (logro.id in completados) logro.meta else logro.valor(estado).coerceIn(0L, logro.meta)

    fun porReclamar(): Int = completados.count { it !in reclamados }

    /** Acredita la recompensa. Devuelve 0 si no está completado o ya se cobró. */
    fun reclamar(logro: Logro): Long {
        if (estadoDe(logro) != EstadoLogro.POR_RECLAMAR) return 0L
        reclamados += logro.id
        GameState.acreditar(logro.recompensa)
        return logro.recompensa
    }

    fun reiniciar() {
        completados.clear()
        reclamados.clear()
        cobros = 0
    }

    /** Formato: "cobros|completado1,completado2|reclamado1". */
    fun exportar(): String =
        "$cobros|${completados.joinToString(",")}|${reclamados.joinToString(",")}"

    fun restaurar(texto: String) {
        reiniciar()
        val partes = texto.split("|")
        if (partes.size != 3) return
        val validos = CATALOGO.map { it.id }.toSet()
        cobros = partes[0].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        completados += partes[1].split(",").filter { it in validos }
        reclamados += partes[2].split(",").filter { it in validos }
        completados += reclamados
    }
}
