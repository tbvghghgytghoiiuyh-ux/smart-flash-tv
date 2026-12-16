package tv.smartflash.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Neon {
    val Bg = Color(0xFF05060F)
    val Navy = Color(0xFF0B1030)
    val NavyLight = Color(0xFF151C4A)
    val Blue = Color(0xFF2F7BFF)
    val Purple = Color(0xFF9B4DFF)
    val Cyan = Color(0xFF3FE0FF)
    val Yellow = Color(0xFFFFD43B)
    val Green = Color(0xFF2EE59D)
    val Red = Color(0xFFFF5470)
    val Orange = Color(0xFFFFA23B)
    val Text = Color(0xFFF3F5FF)
    val Muted = Color(0xFF9AA3C7)
    val Glass = Color(0x1FFFFFFF)
    val GlassBorder = Color(0x33FFFFFF)
}

@Composable
fun SmartFlashTheme(largeText: Boolean, content: @Composable () -> Unit) {
    val scale = if (largeText) 1.2f else 1f
    val t = Typography()
    fun TextStyle.s() = copy(fontSize = fontSize * scale)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon.Blue, secondary = Neon.Purple, background = Neon.Bg, surface = Neon.Navy,
            onPrimary = Color.White, onSecondary = Color.White, onBackground = Neon.Text, onSurface = Neon.Text,
            error = Neon.Red,
        ),
        typography = Typography(
            displayLarge = t.displayLarge.copy(fontWeight = FontWeight.Black).s(),
            displayMedium = t.displayMedium.copy(fontWeight = FontWeight.Black).s(),
            headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.Bold).s(),
            headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold).s(),
            headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold).s(),
            titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold).s(),
            titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold).s(),
            titleSmall = t.titleSmall.s(),
            bodyLarge = t.bodyLarge.s(),
            bodyMedium = t.bodyMedium.s(),
            bodySmall = t.bodySmall.s(),
            labelLarge = t.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp * scale),
            labelMedium = t.labelMedium.s(),
            labelSmall = t.labelSmall.s(),
        ),
        content = content,
    )
}
