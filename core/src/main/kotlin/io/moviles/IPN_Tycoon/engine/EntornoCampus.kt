package io.moviles.IPN_Tycoon.engine

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Forma de rombo del mapa isométrico en coordenadas de mundo.
 * Un punto está dentro si |x - cx| / semiAncho + |y - cy| / semiAlto <= 1.
 */
data class RomboMapa(
    val centroX: Float,
    val centroY: Float,
    val semiAncho: Float,
    val semiAlto: Float
) {
    /** 0 en el centro, 1 en el borde del mapa, > 1 afuera. */
    fun distanciaNormalizada(x: Float, y: Float): Float =
        abs(x - centroX) / semiAncho + abs(y - centroY) / semiAlto

    fun contiene(x: Float, y: Float): Boolean = distanciaNormalizada(x, y) <= 1f

    /** Punto a partir de una posición relativa (u, v): u = ±1 esquinas izq/der, v = ±1 arriba/abajo. */
    fun punto(u: Float, v: Float): Pair<Float, Float> =
        Pair(centroX + u * semiAncho, centroY + v * semiAlto)

    /**
     * Limita la cámara para no alejarse más de [limite] (distancia normalizada) del mapa.
     * Si está fuera, la acerca al centro en línea recta.
     */
    fun limitar(x: Float, y: Float, limite: Float): Pair<Float, Float> {
        val d = distanciaNormalizada(x, y)
        if (d <= limite || d == 0f) return Pair(x, y)
        val f = limite / d
        return Pair(centroX + (x - centroX) * f, centroY + (y - centroY) * f)
    }

    companion object {
        /**
         * Rombo de un mapa isométrico de [columnas] × [filas] tiles, igual que lo dibuja
         * IsometricTiledMapRenderer: x = (col + fila) * anchoTile/2, y = (fila - col) * altoTile/2.
         */
        fun desdeMapa(columnas: Int, filas: Int, anchoTile: Float, altoTile: Float): RomboMapa {
            val mx = anchoTile / 2f
            val my = altoTile / 2f
            return RomboMapa(
                centroX   = (columnas + filas) * mx / 2f,
                centroY   = (filas - columnas) * my / 2f,
                semiAncho = (columnas + filas) * mx / 2f,
                semiAlto  = (columnas + filas) * my / 2f
            )
        }
    }
}

/**
 * Escuela del IPN vecina al campus. Es decorativa: se ve fuera del mapa,
 * en gris, y al tocarla muestra un dato curioso.
 *
 * @param textura  Sprite reutilizado de Mapa/Edificios/ (se dibuja en gris azulado).
 * @param u, v     Posición relativa al rombo del mapa (ver [RomboMapa.punto]).
 */
data class EscuelaVecina(
    val id: String,
    val siglas: String,
    val nombreCompleto: String,
    val dato: String,
    val textura: String,
    val u: Float,
    val v: Float,
    val ancho: Float = 3600f
)

object EntornoCampus {

    /** Distancia normalizada máxima a la que puede alejarse la cámara. */
    const val LIMITE_CAMARA = 1.35f

    val ESCUELAS_VECINAS = listOf(
        EscuelaVecina(
            id = "cic", siglas = "CIC",
            nombreCompleto = "Centro de Investigación en Computación",
            dato = "Vecino de la ESCOM: aquí se investiga inteligencia artificial, robótica y redes.",
            textura = "Edificio1lvl1.png", u = -1.12f, v = 0.10f, ancho = 2600f
        ),
        EscuelaVecina(
            id = "esime", siglas = "ESIME Zacatenco",
            nombreCompleto = "Escuela Superior de Ingeniería Mecánica y Eléctrica",
            dato = "Forma ingenieros electricistas, en comunicaciones y electrónica, y en control y automatización.",
            textura = "Matematicaslvl1.png", u = -0.82f, v = 0.44f
        ),
        EscuelaVecina(
            id = "esiqie", siglas = "ESIQIE",
            nombreCompleto = "Escuela Superior de Ingeniería Química e Industrias Extractivas",
            dato = "Forma ingenieros químicos, petroleros y metalúrgicos.",
            textura = "Bioquimicalvl1.png", u = -0.46f, v = 0.74f
        ),
        EscuelaVecina(
            id = "planetario", siglas = "Planetario",
            nombreCompleto = "Planetario Luis Enrique Erro",
            dato = "Lleva el nombre de un astrónomo mexicano y ofrece funciones de domo para el público.",
            textura = "Museolvl1.png", u = 0.15f, v = 1.05f
        ),
        EscuelaVecina(
            id = "esfm", siglas = "ESFM",
            nombreCompleto = "Escuela Superior de Física y Matemáticas",
            dato = "Aquí se estudian Física y Matemáticas, y Matemática Algorítmica.",
            textura = "Arquitecturalvl1.png", u = -0.80f, v = -0.52f
        ),
        EscuelaVecina(
            id = "esia", siglas = "ESIA Zacatenco",
            nombreCompleto = "Escuela Superior de Ingeniería y Arquitectura",
            dato = "En la unidad Zacatenco forma ingenieros civiles.",
            textura = "Turismolvl1.png", u = -0.40f, v = -0.92f
        )
    )

    /** Distancia perpendicular aproximada (en unidades de mundo) de un punto afuera hasta el borde del mapa. */
    fun distanciaAlBorde(rombo: RomboMapa, x: Float, y: Float): Float {
        val k = rombo.semiAncho * rombo.semiAlto /
            sqrt(rombo.semiAncho * rombo.semiAncho + rombo.semiAlto * rombo.semiAlto)
        return (rombo.distanciaNormalizada(x, y) - 1f) * k
    }

    /**
     * Nubes de neblina alrededor del mapa (siempre las mismas).
     * Nunca entran al mapa: cada nube queda a más de su radio del borde,
     * para que no tape terrenos ni se confunda con zonas que se pueden comprar.
     */
    fun nubesNiebla(
        rombo: RomboMapa,
        cantidad: Int = 140,
        distanciaMax: Float = 2.2f,
        semilla: Int = 2026
    ): List<NubeNiebla> {
        val random = Random(semilla)
        val lista = mutableListOf<NubeNiebla>()
        var intentos = 0
        while (lista.size < cantidad && intentos < cantidad * 30) {
            intentos++
            val u = random.nextFloat() * 2f * distanciaMax - distanciaMax
            val v = random.nextFloat() * 2f * distanciaMax - distanciaMax
            val (x, y) = rombo.punto(u, v)
            if (rombo.distanciaNormalizada(x, y) > distanciaMax) continue
            val radio = 1_500f + random.nextFloat() * 1_500f
            if (distanciaAlBorde(rombo, x, y) < radio + MARGEN_NIEBLA) continue
            lista += NubeNiebla(x, y, radio, fase = random.nextFloat() * 6.28f)
        }
        return lista
    }

    /** Espacio libre (unidades de mundo) entre la nube más cercana y el borde del mapa. */
    const val MARGEN_NIEBLA = 200f
}

/** Nube de neblina decorativa; [fase] desfasa su movimiento lento. */
data class NubeNiebla(val x: Float, val y: Float, val radio: Float, val fase: Float)
