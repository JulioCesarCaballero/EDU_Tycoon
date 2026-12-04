package io.moviles.IPN_Tycoon.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntornoCampusTest {

    // Mapa del juego: 500 × 500 tiles de 64 × 32
    private val rombo = RomboMapa.desdeMapa(500, 500, 64f, 32f)

    @Test
    fun `el rombo coincide con el mapa isometrico`() {
        assertEquals(16_000f, rombo.centroX, 0.01f)
        assertEquals(0f, rombo.centroY, 0.01f)
        assertEquals(16_000f, rombo.semiAncho, 0.01f)
        assertEquals(8_000f, rombo.semiAlto, 0.01f)
        assertTrue(rombo.contiene(16_000f, 0f))
        assertTrue(rombo.contiene(100f, 0f))          // cerca de la esquina izquierda
        assertFalse(rombo.contiene(-500f, 0f))
        assertFalse(rombo.contiene(16_000f, 8_500f))
    }

    @Test
    fun `la camara no se aleja mas del limite`() {
        val (x, y) = rombo.limitar(-40_000f, 30_000f, EntornoCampus.LIMITE_CAMARA)
        assertEquals(EntornoCampus.LIMITE_CAMARA, rombo.distanciaNormalizada(x, y), 0.001f)
        // Dentro del límite no se mueve
        assertEquals(Pair(16_000f, 0f), rombo.limitar(16_000f, 0f, EntornoCampus.LIMITE_CAMARA))
    }

    @Test
    fun `la posicion inicial de la camara queda permitida`() {
        assertTrue(rombo.distanciaNormalizada(-436f, 1360f) <= EntornoCampus.LIMITE_CAMARA)
    }

    @Test
    fun `las escuelas vecinas estan fuera del mapa pero al alcance de la camara`() {
        EntornoCampus.ESCUELAS_VECINAS.forEach { escuela ->
            val (x, y) = rombo.punto(escuela.u, escuela.v)
            val d = rombo.distanciaNormalizada(x, y)
            assertTrue("${escuela.id} debe estar fuera del mapa", d > 1.1f)
            assertTrue("${escuela.id} debe poder verse", d <= EntornoCampus.LIMITE_CAMARA)
        }
    }

    @Test
    fun `la neblina rodea el mapa sin entrar a el`() {
        val a = EntornoCampus.nubesNiebla(rombo)
        val b = EntornoCampus.nubesNiebla(rombo)
        assertEquals(a, b)                     // siempre la misma
        assertTrue(a.isNotEmpty())
        a.forEach { nube ->
            assertFalse(rombo.contiene(nube.x, nube.y))
            // Ni el borde de la nube llega al mapa
            assertTrue(EntornoCampus.distanciaAlBorde(rombo, nube.x, nube.y) >= nube.radio)
        }
    }
}
