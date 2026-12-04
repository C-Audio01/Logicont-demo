package app.mydsp.ui

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import app.mydsp.R

/** The two bases: a white base and a true-black base. */
enum class Base { LIGHT, DARK }

/** Lets any composable know which base is active. */
val LocalBase = staticCompositionLocalOf { Base.DARK }

/** One accent color, with a tone tuned for each base so text stays readable. */
data class Accent(
    val id: String,
    @StringRes val nameRes: Int,
    val light: Color,
    val dark: Color,
)

val ACCENTS = listOf(
    Accent("blue", R.string.color_blue, Color(0xFF1558D6), Color(0xFF7AB0FF)),
    Accent("teal", R.string.color_teal, Color(0xFF00796B), Color(0xFF4DD0C0)),
    Accent("green", R.string.color_green, Color(0xFF2E7D32), Color(0xFF6FD67A)),
    Accent("orange", R.string.color_orange, Color(0xFFC24E00), Color(0xFFFFA05A)),
    Accent("red", R.string.color_red, Color(0xFFC62828), Color(0xFFFF7B72)),
    Accent("pink", R.string.color_pink, Color(0xFFC2185B), Color(0xFFFF7EB3)),
    Accent("purple", R.string.color_purple, Color(0xFF6A3FD0), Color(0xFFB69CFF)),
    Accent("graphite", R.string.color_graphite, Color(0xFF3C4048), Color(0xFFC9CDD6)),
)

private val InkDark = Color(0xFF101114)

@Composable
fun AppTheme(base: Base, accent: Accent, content: @Composable () -> Unit) {
    val a = if (base == Base.LIGHT) accent.light else accent.dark
    val onA = if (a.luminance() > 0.45f) InkDark else Color.White

    val scheme = if (base == Base.LIGHT) {
        lightColorScheme(
            primary = a,
            onPrimary = onA,
            primaryContainer = lerp(Color.White, a, 0.16f),
            onPrimaryContainer = InkDark,
            secondary = a,
            onSecondary = onA,
            secondaryContainer = lerp(Color.White, a, 0.16f),
            onSecondaryContainer = InkDark,
            tertiary = a,
            onTertiary = onA,
            background = Color.White,
            onBackground = Color(0xFF111114),
            surface = Color.White,
            onSurface = Color(0xFF111114),
            surfaceVariant = Color(0xFFF0F1F4),
            onSurfaceVariant = Color(0xFF4A4D55),
            outline = Color(0xFF8A8D96),
            outlineVariant = Color(0xFFD6D8DE),
            error = Color(0xFFB3261E),
            onError = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF7F8FA),
            surfaceContainer = Color(0xFFF0F1F4),
            surfaceContainerHigh = Color(0xFFE9EAEE),
            surfaceContainerHighest = Color(0xFFE2E4E9),
            inverseSurface = Color(0xFF2E3036),
            inverseOnSurface = Color(0xFFF1F1F4),
            inversePrimary = a,
        )
    } else {
        darkColorScheme(
            primary = a,
            onPrimary = onA,
            primaryContainer = lerp(Color.Black, a, 0.28f),
            onPrimaryContainer = Color.White,
            secondary = a,
            onSecondary = onA,
            secondaryContainer = lerp(Color.Black, a, 0.28f),
            onSecondaryContainer = Color.White,
            tertiary = a,
            onTertiary = onA,
            background = Color.Black,
            onBackground = Color(0xFFF2F2F5),
            surface = Color.Black,
            onSurface = Color(0xFFF2F2F5),
            surfaceVariant = Color(0xFF1A1A1E),
            onSurfaceVariant = Color(0xFFC3C5CC),
            outline = Color(0xFF6B6E78),
            outlineVariant = Color(0xFF34363C),
            error = Color(0xFFFF8A80),
            onError = Color(0xFF3A0905),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0C0C0E),
            surfaceContainer = Color(0xFF141417),
            surfaceContainerHigh = Color(0xFF1A1A1E),
            surfaceContainerHighest = Color(0xFF222227),
            inverseSurface = Color(0xFFE6E6EA),
            inverseOnSurface = Color(0xFF1A1A1E),
            inversePrimary = a,
        )
    }

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalBase provides base, content = content)
    }
}
