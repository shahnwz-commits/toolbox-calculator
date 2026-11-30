package com.toolbox.calculator

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolbox.calculator.ui.CalculatorScreen
import com.toolbox.calculator.ui.Fonts
import com.toolbox.calculator.ui.Toolbox

/** Every Material text style, set in [family]. */
private fun Typography.withFontFamily(family: FontFamily): Typography {
    fun TextStyle.f() = copy(fontFamily = family)
    return copy(
        displayLarge = displayLarge.f(), displayMedium = displayMedium.f(), displaySmall = displaySmall.f(),
        headlineLarge = headlineLarge.f(), headlineMedium = headlineMedium.f(), headlineSmall = headlineSmall.f(),
        titleLarge = titleLarge.f(), titleMedium = titleMedium.f(), titleSmall = titleSmall.f(),
        bodyLarge = bodyLarge.f(), bodyMedium = bodyMedium.f(), bodySmall = bodySmall.f(),
        labelLarge = labelLarge.f(), labelMedium = labelMedium.f(), labelSmall = labelSmall.f(),
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val vm: CalculatorViewModel = viewModel()
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Toolbox.Ink950,
                    onPrimary = Toolbox.White,
                    background = Toolbox.Ink50,
                    surface = Toolbox.White,
                    onSurface = Toolbox.Ink950,
                ),
                typography = Typography().withFontFamily(Fonts.Sans),
            ) {
                CalculatorScreen(
                    state = vm.state,
                    onKey = vm::press,
                    onRecall = vm::recall,
                    onClearHistory = vm::clearHistory,
                )
            }
        }
    }
}
