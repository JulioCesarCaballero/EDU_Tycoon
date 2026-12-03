package io.moviles.IPN_Tycoon

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Revisa que toda propiedad comprable exista en el mapa y tenga imagen en cada nivel. */
class MapaPropiedadesTest {

    private val assets = listOf(File("../assets"), File("assets")).first { it.isDirectory }

    private fun idsEnCapa(capa: String): Set<String> {
        val documento = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(assets, "Mapa/Mapa_General.tmx"))
        val grupos = documento.getElementsByTagName("objectgroup")
        val grupo = (0 until grupos.length)
            .map { grupos.item(it) as Element }
            .first { it.getAttribute("name") == capa }
        val objetos = grupo.getElementsByTagName("object")
        return (0 until objetos.length)
            .map { (objetos.item(it) as Element).getAttribute("name") }
            .mapNotNull { PropiedadRepository.getPropiedad(it)?.id }
            .toSet()
    }

    @Test
    fun `cada propiedad tiene zona tactil en el mapa`() {
        assertEquals(emptySet<String>(), PropiedadRepository.propiedades.keys - idsEnCapa("Logica_Clics"))
    }

    @Test
    fun `cada propiedad tiene punto de origen para dibujarse`() {
        assertEquals(emptySet<String>(), PropiedadRepository.propiedades.keys - idsEnCapa("Puntos_origen"))
    }

    @Test
    fun `cada nivel de cada propiedad tiene imagen`() {
        val faltantes = PropiedadRepository.propiedades.values.flatMap { propiedad ->
            (1..propiedad.mejoraMax)
                .map { "${propiedad.texturePrefix}lvl$it.png" }
                .filterNot { File(assets, "Mapa/Edificios/$it").isFile }
        }
        assertEquals(emptyList<String>(), faltantes)
    }
}
