package io.moviles.IPN_Tycoon.engine

import io.moviles.IPN_Tycoon.GameState
import io.moviles.IPN_Tycoon.PropiedadRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProgresoAusenciaTest {

    private val cafeteria get() = PropiedadRepository.getPropiedad("cafeteria")!!

    @Before
    fun preparar() = limpiar()

    @After
    fun limpiar() {
        GameState.reset()
        PropiedadRepository.resetProgress()
    }

    private fun comprarCafeteria() {
        cafeteria.comprada = true
        cafeteria.nivel = 1
    }

    @Test
    fun `el avance se conserva al guardar y restaurar`() {
        comprarCafeteria()
        BuildingIncomeManager.actualizar(20f)
        val guardado = BuildingIncomeManager.exportarProduccion()

        BuildingIncomeManager.reiniciar()
        BuildingIncomeManager.restaurarProduccion(guardado)

        assertEquals(25f, BuildingIncomeManager.obtenerTiempoRestante(cafeteria), 0.01f)
    }

    @Test
    fun `una burbuja lista sigue lista despues de restaurar`() {
        comprarCafeteria()
        BuildingIncomeManager.actualizar(60f)
        val guardado = BuildingIncomeManager.exportarProduccion()

        BuildingIncomeManager.reiniciar()
        BuildingIncomeManager.restaurarProduccion(guardado)

        assertEquals(10_000L, BuildingIncomeManager.obtenerGananciasListas("cafeteria"))
    }

    @Test
    fun `cargar otra partida no hereda las ganancias de la anterior`() {
        comprarCafeteria()
        BuildingIncomeManager.actualizar(60f)

        BuildingIncomeManager.restaurarProduccion("")

        assertFalse(BuildingIncomeManager.tieneIngresoListo("cafeteria"))
        assertEquals(0L, BuildingIncomeManager.totalPorCobrar())
    }

    @Test
    fun `ignora datos invalidos y edificios no comprados`() {
        comprarCafeteria()

        BuildingIncomeManager.restaurarProduccion("basura,cafeteria:abc:0,cafeteria:NaN:0,auditorio:10:1,x:1:1")

        assertEquals(45f, BuildingIncomeManager.obtenerTiempoRestante(cafeteria), 0.01f)
        assertFalse(BuildingIncomeManager.tieneIngresoListo("auditorio"))
    }

    @Test
    fun `una ausencia larga genera un solo ciclo y un resumen`() {
        comprarCafeteria()

        val resumen = ProgresoAusencia.aplicar(0L, 3_600_000L)

        assertEquals(1, resumen.edificiosCompletados)
        assertEquals(10_000L, resumen.montoPorCobrar)
        assertNotNull(ProgresoAusencia.consumirResumen())
        assertNull(ProgresoAusencia.consumirResumen())
    }

    @Test
    fun `una ausencia corta avanza sin mostrar resumen`() {
        comprarCafeteria()

        ProgresoAusencia.aplicar(0L, 50_000L)

        assertTrue(BuildingIncomeManager.tieneIngresoListo("cafeteria"))
        assertNull(ProgresoAusencia.consumirResumen())
    }

    @Test
    fun `si el reloj retrocede no avanza`() {
        comprarCafeteria()

        val resumen = ProgresoAusencia.aplicar(100_000L, 0L)

        assertEquals(0L, resumen.segundosFuera)
        assertEquals(45f, BuildingIncomeManager.obtenerTiempoRestante(cafeteria), 0.01f)
    }
}
