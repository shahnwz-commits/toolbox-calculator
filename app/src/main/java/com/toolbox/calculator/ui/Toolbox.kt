package com.toolbox.calculator.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.toolbox.calculator.R

/** Colours from the Toolbox design system (tokens/colors.css). */
object Toolbox {
    val Yellow500 = Color(0xFFF3EC19)
    val Ink950 = Color(0xFF040707)
    val Ink800 = Color(0xFF1A1F1F)
    val Ink500 = Color(0xFF5F6666)
    val Ink200 = Color(0xFFD9DCDB)
    val Ink100 = Color(0xFFECEDEB)
    val Ink50 = Color(0xFFF6F6F3)
    val White = Color(0xFFFFFFFF)
    val Red500 = Color(0xFFE1382B)
    val Scrim = Color(0xA3040707) // ink at 64%
}

/**
 * Toolbox type (tokens/typography.css): Oswald for display, Archivo for UI,
 * JetBrains Mono for numbers. Each is one variable font in res/font, set to
 * the weights the design uses. Licences: /licenses (SIL Open Font License 1.1).
 */
@OptIn(ExperimentalTextApi::class)
object Fonts {
    private fun weights(res: Int, vararg values: Int) = FontFamily(
        values.map { w ->
            Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
        },
    )

    val Display = weights(R.font.oswald, 500, 600, 700)
    val Sans = weights(R.font.archivo, 400, 500, 600, 700)
    val Mono = weights(R.font.jetbrains_mono, 400, 500, 700)
}
