package io.moviles.IPN_Tycoon

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Stage
import com.kotcrab.vis.ui.widget.VisWindow
import io.moviles.IPN_Tycoon.engine.ResumenAusencia
import ktx.actors.onChange
import ktx.scene2d.*

/** Ventana "Mientras no estabas": resume la producción terminada y permite cobrarla toda. */
class ResumenAusenciaWindow(
    resumen: ResumenAusencia,
    private val onCobrarTodo: () -> Unit
) : VisWindow("Mientras no estabas") {

    init {
        addCloseButton()
        closeOnEscape()
        isModal = true

        add(scene2d.table {
            defaults().padBottom(8f)

            label("Estuviste fuera ${duracion(resumen.segundosFuera)}") { color = Color.LIGHT_GRAY }
            row()
            label("Edificios que terminaron su ciclo: ${resumen.edificiosCompletados}") { color = Color.CYAN }
            row()
            label("Por cobrar: \$${resumen.montoPorCobrar}") { color = Color.GOLD }
            row()

            textButton("COBRAR TODO") {
                onChange {
                    onCobrarTodo()
                    this@ResumenAusenciaWindow.remove()
                }
            }.cell(fillX = true, padTop = 8f)
        }).pad(18f).minWidth(300f)

        pack()
        centerWindow()
    }

    fun show(stage: Stage) { stage.addActor(this) }

    private fun duracion(segundos: Long): String {
        val horas = segundos / 3600
        val minutos = (segundos % 3600) / 60
        return when {
            horas >= 24 -> "${horas / 24} d ${horas % 24} h"
            horas > 0   -> "$horas h $minutos min"
            else        -> "$minutos min"
        }
    }
}
