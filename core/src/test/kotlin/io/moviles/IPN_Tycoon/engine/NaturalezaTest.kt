package io.moviles.IPN_Tycoon.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NaturalezaTest {

    private fun lote(semilla: Int = 42) =
        GeneradorVegetacion.generar(semilla, rx = 1000f, ry = 2000f, ancho = 2000f, alto = 1500f)

    // ── Generación ────────────────────────────────────────────────────

    @Test
    fun `la misma semilla genera exactamente la misma vegetacion`() {
        val a = lote(7)
        val b = lote(7)
        assertEquals(a.map { Triple(it.tipo, it.x, it.y) }, b.map { Triple(it.tipo, it.x, it.y) })
    }

    @Test
    fun `la cantidad depende del tamano del terreno con minimo y maximo`() {
        assertEquals(GeneradorVegetacion.MIN_ELEMENTOS, GeneradorVegetacion.cantidadPara(100f, 100f))
        assertEquals(GeneradorVegetacion.MAX_ELEMENTOS, GeneradorVegetacion.cantidadPara(10_000f, 10_000f))
    }

    @Test
    fun `los elementos quedan dentro del terreno`() {
        lote().forEach { e ->
            // Convertir de mundo isométrico a coordenadas de Tiled (igual que el tap de GameScreen)
            val tx = (e.x - 2f * e.y) / 2f
            val ty = (2f * e.y + e.x) / 2f
            assertTrue(tx in 1000f..3000f && ty in 2000f..3500f)
        }
    }

    // ── Compra ────────────────────────────────────────────────────────

    @Test
    fun `un terreno sin comprar muestra su vegetacion`() {
        val t = TerrenosNaturales()
        val lista = lote()
        t.registrar("escom", comprado = false, lista = lista)
        assertTrue(t.tieneVegetacion("escom"))
        assertTrue(lista.all { it.visible })
    }

    @Test
    fun `al comprar se quitan todos los arboles y rocas de inmediato`() {
        val t = TerrenosNaturales()
        val lista = lote()
        t.registrar("escom", comprado = false, lista = lista)

        assertEquals(lista.size, t.alComprar("escom"))
        assertFalse(t.tieneVegetacion("escom"))
        assertTrue(lista.all { it.quitado })
        // Comprar otra vez (mejoras de nivel) ya no quita nada
        assertEquals(0, t.alComprar("escom"))
    }

    @Test
    fun `comprar un terreno no afecta a los demas`() {
        val t = TerrenosNaturales()
        t.registrar("a", false, lote(1))
        t.registrar("b", false, lote(2))
        t.alComprar("a")
        assertFalse(t.tieneVegetacion("a"))
        assertTrue(t.tieneVegetacion("b"))
    }

    @Test
    fun `un terreno que ya estaba comprado empieza sin vegetacion visible`() {
        val t = TerrenosNaturales()
        val lista = lote()
        t.registrar("escom", comprado = true, lista = lista)
        assertFalse(t.tieneVegetacion("escom"))
        assertTrue(lista.none { it.visible })
    }

    @Test
    fun `todos los elementos se ordenan de atras hacia adelante`() {
        val t = TerrenosNaturales()
        t.registrar("a", false, lote(1))
        t.registrar("b", false, lote(2))
        val ys = t.todos.map { it.y }
        assertEquals(ys.sortedDescending(), ys)
    }
}
