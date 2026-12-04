package io.moviles.IPN_Tycoon

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Stage
import com.kotcrab.vis.ui.widget.VisWindow
import io.moviles.IPN_Tycoon.engine.EscuelaVecina
import ktx.scene2d.*

/** Ficha de una escuela vecina del IPN: nombre, dato curioso y aviso de "Próximamente". */
class EscuelaVecinaWindow(escuela: EscuelaVecina) : VisWindow(escuela.siglas) {

    init {
        addCloseButton()
        closeOnEscape()
        isModal = false

        add(scene2d.table {
            label(escuela.nombreCompleto) {
                setWrap(true)
                color = Color.GOLD
            }.cell(width = 300f, padBottom = 8f)
            row()

            label(escuela.dato) {
                setWrap(true)
                color = Color.LIGHT_GRAY
            }.cell(width = 300f, padBottom = 12f)
            row()

            label("Próximamente: podrás expandir tu Politécnico hasta aquí.") {
                setWrap(true)
                color = Color.CYAN
            }.cell(width = 300f)
        }).pad(16f)

        pack()
        centerWindow()
    }

    fun show(stage: Stage) { stage.addActor(this) }
}
