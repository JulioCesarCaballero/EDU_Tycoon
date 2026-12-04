package io.moviles.IPN_Tycoon.engine

import kotlin.random.Random

/**
 * Tipos de vegetación y rocas que cubren los terrenos sin construir.
 *
 * @param archivo    Sprite en assets/Mapa/Naturaleza/.
 * @param altoMundo  Alto de dibujo en unidades de mundo (el ancho sale del sprite).
 */
enum class TipoNatural(val archivo: String, val altoMundo: Float) {
    ARBOL("arbol_1.png", 300f),
    ARBOL_CLARO("arbol_2.png", 270f),
    PINO("pino.png", 320f),
    ARBUSTO("arbusto.png", 110f),
    ROCA("roca_1.png", 110f),
    ROCA_CHICA("roca_2.png", 80f)
}

/**
 * Un árbol, arbusto o roca de un terreno. [x] y [y] son coordenadas de mundo de la base del sprite.
 * [animSalida] lo usa GameScreen para desvanecerlo cuando se compra el terreno.
 */
class ElementoNatural(
    val tipo: TipoNatural,
    val x: Float,
    val y: Float,
    val escala: Float = 1f
) {
    /** Terreno (id de propiedad) al que pertenece. */
    var terrenoId: String = ""
        internal set

    /** true cuando el terreno ya se compró (puede seguir desvaneciéndose). */
    var quitado: Boolean = false
        internal set

    /** Progreso 0..1 de la animación de salida; en 1 ya no se dibuja. */
    var animSalida: Float = 0f

    val visible: Boolean get() = !quitado || animSalida < 1f
}

/** Genera la vegetación de un terreno siempre igual (semilla fija por terreno). */
object GeneradorVegetacion {

    /** Área de mapa (en px de Tiled) por cada elemento. */
    private const val AREA_POR_ELEMENTO = 260_000f
    const val MIN_ELEMENTOS = 6
    const val MAX_ELEMENTOS = 26

    private val pesos = listOf(
        TipoNatural.ARBOL to 4,
        TipoNatural.ARBOL_CLARO to 3,
        TipoNatural.PINO to 2,
        TipoNatural.ARBUSTO to 4,
        TipoNatural.ROCA to 2,
        TipoNatural.ROCA_CHICA to 2
    )

    fun cantidadPara(ancho: Float, alto: Float): Int =
        (ancho * alto / AREA_POR_ELEMENTO).toInt().coerceIn(MIN_ELEMENTOS, MAX_ELEMENTOS)

    /**
     * Crea los elementos dentro del rectángulo de Tiled ([rx], [ry], [ancho], [alto])
     * y los convierte a coordenadas de mundo isométricas (igual que GameScreen).
     */
    fun generar(
        semilla: Int,
        rx: Float, ry: Float, ancho: Float, alto: Float
    ): List<ElementoNatural> {
        val random = Random(semilla)
        val margenX = ancho * 0.08f
        val margenY = alto * 0.08f
        return List(cantidadPara(ancho, alto)) {
            val tx = rx + margenX + random.nextFloat() * (ancho - 2 * margenX)
            val ty = ry + margenY + random.nextFloat() * (alto - 2 * margenY)
            ElementoNatural(
                tipo   = elegirTipo(random),
                x      = tx + ty,
                y      = (ty - tx) * 0.5f,
                escala = 0.85f + random.nextFloat() * 0.3f
            )
        }
    }

    internal fun elegirTipo(random: Random): TipoNatural {
        val total = pesos.sumOf { it.second }
        var r = random.nextInt(total)
        for ((tipo, peso) in pesos) {
            if (r < peso) return tipo
            r -= peso
        }
        return TipoNatural.ARBOL
    }
}

/**
 * Vegetación de cada terreno. Los terrenos sin comprar la muestran;
 * al comprarlos, sus árboles y rocas se quitan de inmediato.
 */
class TerrenosNaturales {

    private val elementos = mutableMapOf<String, List<ElementoNatural>>()

    /** Todos los elementos de todos los terrenos, de atrás hacia adelante (y mayor primero). */
    var todos: List<ElementoNatural> = emptyList()
        private set

    /** Registra un terreno. Si ya estaba comprado, empieza sin vegetación. */
    fun registrar(propiedadId: String, comprado: Boolean, lista: List<ElementoNatural>) {
        lista.forEach {
            it.terrenoId = propiedadId
            if (comprado) {
                it.quitado = true
                it.animSalida = 1f
            }
        }
        elementos[propiedadId] = lista
        todos = elementos.values.flatten().sortedByDescending { it.y }
    }

    fun reiniciar() {
        elementos.clear()
        todos = emptyList()
    }

    fun elementosDe(propiedadId: String): List<ElementoNatural> =
        elementos[propiedadId].orEmpty()

    fun tieneVegetacion(propiedadId: String): Boolean =
        elementosDe(propiedadId).any { !it.quitado }

    /**
     * Se llama al comprar el terreno: quita todos sus árboles y rocas.
     * @return cuántos elementos se quitaron (0 si ya estaba limpio).
     */
    fun alComprar(propiedadId: String): Int {
        val pendientes = elementosDe(propiedadId).filter { !it.quitado }
        pendientes.forEach { it.quitado = true }
        return pendientes.size
    }
}
