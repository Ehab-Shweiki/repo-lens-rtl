package io.github.ehabshweiki.repolens.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.ehabshweiki.repolens.core.ThemeMode
import io.github.ehabshweiki.repolens.core.ColorTheme
import io.github.ehabshweiki.repolens.core.DesignTokens
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext


val AddedColor = Color(0xFF2EA043)
val RemovedColor = Color(0xFFF85149)
val ModifiedColor = Color(0xFF1B81A8)

/** هل السمة المعمول بها داكنة (بعد حسم اختيار المستخدم أو سمة النظام)؟ يحتاجها العارض لأنه صفحة ويب. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** لون روابط العارض حين تكون الألوان ألوان الجهاز (P4.57)؛ null: لون اللوحة المختارة، يعرفه العارض من النواة. */
val LocalViewerAccent = staticCompositionLocalOf<String?> { null }

/** هل تُتاح ألوان الجهاز (أندرويد 12 وما بعده)؟ */
val deviceColorsAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun RepoLensTheme(mode: ThemeMode, colors: ColorTheme = ColorTheme.DEVICE, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val device = colors == ColorTheme.DEVICE && deviceColorsAvailable
    // ألوان الجهاز، أو إحدى لوحات design/palettes.json كما في سطح المكتب (P4.57)
    val scheme = when {
        device && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> DesignTokens.palette(colors).roles(dark).colorScheme(dark)
    }
    val accent = if (device) DesignTokens.hex(scheme.primary.toArgb().toLong()) else null
    CompositionLocalProvider(LocalDarkTheme provides dark, LocalViewerAccent provides accent) {
        MaterialTheme(colorScheme = scheme, typography = ContentDirectionTypography, content = content)
    }
}

/**
 * أدوار لوحة من [DesignTokens] (P4.57) لوحةَ ألوان Material 3، فاتحة أو داكنة. هي نفسها في أندرويد وسطح المكتب:
 * القيم من design/palettes.json.
 */
fun DesignTokens.Roles.colorScheme(dark: Boolean): ColorScheme {
    val r = this
    return if (dark) darkColorScheme(
        primary = Color(r.primary),
        onPrimary = Color(r.onPrimary),
        primaryContainer = Color(r.primaryContainer),
        onPrimaryContainer = Color(r.onPrimaryContainer),
        inversePrimary = Color(r.inversePrimary),
        secondary = Color(r.secondary),
        onSecondary = Color(r.onSecondary),
        secondaryContainer = Color(r.secondaryContainer),
        onSecondaryContainer = Color(r.onSecondaryContainer),
        tertiary = Color(r.tertiary),
        onTertiary = Color(r.onTertiary),
        tertiaryContainer = Color(r.tertiaryContainer),
        onTertiaryContainer = Color(r.onTertiaryContainer),
        background = Color(r.background),
        onBackground = Color(r.onBackground),
        surface = Color(r.surface),
        onSurface = Color(r.onSurface),
        surfaceVariant = Color(r.surfaceVariant),
        onSurfaceVariant = Color(r.onSurfaceVariant),
        surfaceTint = Color(r.surfaceTint),
        inverseSurface = Color(r.inverseSurface),
        inverseOnSurface = Color(r.inverseOnSurface),
        error = Color(r.error),
        onError = Color(r.onError),
        errorContainer = Color(r.errorContainer),
        onErrorContainer = Color(r.onErrorContainer),
        outline = Color(r.outline),
        outlineVariant = Color(r.outlineVariant),
        scrim = Color(r.scrim),
        surfaceBright = Color(r.surfaceBright),
        surfaceDim = Color(r.surfaceDim),
        surfaceContainer = Color(r.surfaceContainer),
        surfaceContainerHigh = Color(r.surfaceContainerHigh),
        surfaceContainerHighest = Color(r.surfaceContainerHighest),
        surfaceContainerLow = Color(r.surfaceContainerLow),
        surfaceContainerLowest = Color(r.surfaceContainerLowest),
    ) else lightColorScheme(
        primary = Color(r.primary),
        onPrimary = Color(r.onPrimary),
        primaryContainer = Color(r.primaryContainer),
        onPrimaryContainer = Color(r.onPrimaryContainer),
        inversePrimary = Color(r.inversePrimary),
        secondary = Color(r.secondary),
        onSecondary = Color(r.onSecondary),
        secondaryContainer = Color(r.secondaryContainer),
        onSecondaryContainer = Color(r.onSecondaryContainer),
        tertiary = Color(r.tertiary),
        onTertiary = Color(r.onTertiary),
        tertiaryContainer = Color(r.tertiaryContainer),
        onTertiaryContainer = Color(r.onTertiaryContainer),
        background = Color(r.background),
        onBackground = Color(r.onBackground),
        surface = Color(r.surface),
        onSurface = Color(r.onSurface),
        surfaceVariant = Color(r.surfaceVariant),
        onSurfaceVariant = Color(r.onSurfaceVariant),
        surfaceTint = Color(r.surfaceTint),
        inverseSurface = Color(r.inverseSurface),
        inverseOnSurface = Color(r.inverseOnSurface),
        error = Color(r.error),
        onError = Color(r.onError),
        errorContainer = Color(r.errorContainer),
        onErrorContainer = Color(r.onErrorContainer),
        outline = Color(r.outline),
        outlineVariant = Color(r.outlineVariant),
        scrim = Color(r.scrim),
        surfaceBright = Color(r.surfaceBright),
        surfaceDim = Color(r.surfaceDim),
        surfaceContainer = Color(r.surfaceContainer),
        surfaceContainerHigh = Color(r.surfaceContainerHigh),
        surfaceContainerHighest = Color(r.surfaceContainerHighest),
        surfaceContainerLow = Color(r.surfaceContainerLow),
        surfaceContainerLowest = Color(r.surfaceContainerLowest),
    )
}

/**
 * اتجاه كل نص يُحدَّد من أول حرف قوي فيه لا من اتجاه الواجهة، فيظهر «.vscode» أو «README.md»
 * صحيحاً في الواجهة العربية، ويظهر اسم ملف عربي صحيحاً في الواجهة الإنجليزية.
 */
private val ContentDirectionTypography: Typography = Typography().run {
    fun TextStyle.c() = copy(textDirection = TextDirection.Content)
    Typography(
        displayLarge = displayLarge.c(), displayMedium = displayMedium.c(), displaySmall = displaySmall.c(),
        headlineLarge = headlineLarge.c(), headlineMedium = headlineMedium.c(), headlineSmall = headlineSmall.c(),
        titleLarge = titleLarge.c(), titleMedium = titleMedium.c(), titleSmall = titleSmall.c(),
        bodyLarge = bodyLarge.c(), bodyMedium = bodyMedium.c(), bodySmall = bodySmall.c(),
        labelLarge = labelLarge.c(), labelMedium = labelMedium.c(), labelSmall = labelSmall.c(),
    )
}
