package io.moviles.IPN_Tycoon

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.kotcrab.vis.ui.widget.VisProgressBar
import com.kotcrab.vis.ui.widget.VisScrollPane
import com.kotcrab.vis.ui.widget.VisWindow
import io.moviles.IPN_Tycoon.engine.EstadoLogro
import io.moviles.IPN_Tycoon.engine.GestorLogros
import io.moviles.IPN_Tycoon.engine.Logro
import ktx.actors.onChange
import ktx.scene2d.Scene2DSkin

/** Lista de logros con su barra de avance y el botón para cobrar cada recompensa. */
class LogrosWindow(
    private val altoLista: Float,
    private val onRecompensa: () -> Unit
) : VisWindow("Logros") {

    private val skin = Scene2DSkin.defaultSkin
    private val lista = Table()
    private val scroll: VisScrollPane

    init {
        addCloseButton()
        closeOnEscape()
        isModal = true

        scroll = VisScrollPane(lista).apply {
            setScrollingDisabled(true, false)
            setFadeScrollBars(false)
        }
        add(scroll).width(520f).height(altoLista).pad(12f)
        llenar()
        pack()
        centerWindow()
    }

    fun show(stage: Stage) {
        stage.addActor(this)
        stage.scrollFocus = scroll
    }

    private fun llenar() {
        lista.clearChildren()
        val estado = GestorLogros.estadoActual()
        // Primero los que se pueden reclamar y al final los ya cobrados
        val ordenados = GestorLogros.CATALOGO.sortedBy {
            when (GestorLogros.estadoDe(it)) {
                EstadoLogro.POR_RECLAMAR -> 0
                EstadoLogro.EN_PROGRESO  -> 1
                EstadoLogro.RECLAMADO    -> 2
            }
        }
        ordenados.forEach { logro -> agregarFila(logro, GestorLogros.avance(logro, estado)) }
    }

    private fun agregarFila(logro: Logro, avance: Long) {
        val estadoLogro = GestorLogros.estadoDe(logro)
        val datos = Table().apply {
            defaults().left()
            add(texto(logro.titulo, if (estadoLogro == EstadoLogro.RECLAMADO) Color.GRAY else Color.GOLD)).row()
            add(texto(logro.descripcion, Color.LIGHT_GRAY)).row()
            val barra = VisProgressBar(0f, 1f, 0.01f, false)
            barra.value = (avance.toDouble() / logro.meta).toFloat()
            add(barra).width(220f).row()
            add(texto("$avance / ${logro.meta}", Color.CYAN))
        }
        val boton = TextButton(
            when (estadoLogro) {
                EstadoLogro.POR_RECLAMAR -> "COBRAR $${logro.recompensa}"
                EstadoLogro.EN_PROGRESO  -> "Premio $${logro.recompensa}"
                EstadoLogro.RECLAMADO    -> "COBRADO"
            },
            skin
        )
        boton.isDisabled = estadoLogro != EstadoLogro.POR_RECLAMAR
        boton.color = if (boton.isDisabled) Color.GRAY else Color.GREEN
        boton.onChange {
            if (GestorLogros.reclamar(logro) > 0L) {
                onRecompensa()
                llenar()
            }
        }
        lista.add(datos).expandX().left().pad(8f)
        lista.add(boton).width(180f).height(40f).pad(8f).row()
    }

    private fun texto(contenido: String, tono: Color) =
        Label(contenido, skin).apply { color = tono }
}
