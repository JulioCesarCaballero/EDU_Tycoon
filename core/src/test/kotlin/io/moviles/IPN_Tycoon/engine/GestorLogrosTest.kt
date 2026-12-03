package io.moviles.IPN_Tycoon.engine

import io.moviles.IPN_Tycoon.GameState
import io.moviles.IPN_Tycoon.PropiedadRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GestorLogrosTest {

    private val primero = GestorLogros.CATALOGO.first { it.id == "primer_edificio" }

    @Before
    fun preparar() = limpiar()

    @After
    fun limpiar() {
        GameState.reset()
        PropiedadRepository.resetProgress()
    }

    @Test
    fun `un logro se completa una sola vez`() {
        val estado = EstadoCampus(edificios = 1)

        assertEquals(listOf("primer_edificio"), GestorLogros.revisar(estado).map { it.id })
        assertTrue(GestorLogros.revisar(estado).isEmpty())
    }

    @Test
    fun `sigue completado aunque los datos bajen`() {
        GestorLogros.revisar(EstadoCampus(edificios = 1))
        GestorLogros.revisar(EstadoCampus())

        assertEquals(EstadoLogro.POR_RECLAMAR, GestorLogros.estadoDe(primero))
        assertEquals(1L, GestorLogros.avance(primero, EstadoCampus()))
    }

    @Test
    fun `la recompensa se cobra una sola vez`() {
        GestorLogros.revisar(EstadoCampus(edificios = 1))
        val antes = GameState.dinero

        assertEquals(25_000L, GestorLogros.reclamar(primero))
        assertEquals(0L, GestorLogros.reclamar(primero))
        assertEquals(antes + 25_000L, GameState.dinero)
    }

    @Test
    fun `no se puede reclamar sin completarlo`() {
        assertEquals(0L, GestorLogros.reclamar(primero))
        assertEquals(EstadoLogro.EN_PROGRESO, GestorLogros.estadoDe(primero))
    }

    @Test
    fun `se conserva al guardar y restaurar`() {
        GestorLogros.registrarCobro()
        GestorLogros.revisar(EstadoCampus(edificios = 3))
        GestorLogros.reclamar(primero)
        val guardado = GestorLogros.exportar()

        GestorLogros.reiniciar()
        GestorLogros.restaurar(guardado)

        assertEquals(1L, GestorLogros.cobros)
        assertEquals(EstadoLogro.RECLAMADO, GestorLogros.estadoDe(primero))
        assertEquals(1, GestorLogros.porReclamar())
    }

    @Test
    fun `una partida nueva o datos invalidos empiezan en cero`() {
        GestorLogros.revisar(EstadoCampus(edificios = 1))

        GestorLogros.restaurar("basura")

        assertEquals(0, GestorLogros.porReclamar())
        assertEquals(0L, GestorLogros.cobros)
    }

    @Test
    fun `cobrar una burbuja cuenta para los logros`() {
        val cafeteria = PropiedadRepository.getPropiedad("cafeteria")!!
        cafeteria.comprada = true
        cafeteria.nivel = 1
        BuildingIncomeManager.actualizar(60f)

        BuildingIncomeManager.recolectar("cafeteria")

        assertEquals(1L, GestorLogros.cobros)
    }
}
