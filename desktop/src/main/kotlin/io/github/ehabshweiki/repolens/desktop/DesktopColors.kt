package io.github.ehabshweiki.repolens.desktop

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import io.github.ehabshweiki.repolens.core.DesignTokens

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
 * كما في أندرويد: اتجاه كل نص من أول حرف قوي فيه لا من اتجاه الواجهة، فيظهر «README.md» صحيحاً في الواجهة
 * العربية، واسم ملف عربي صحيحاً في الإنجليزية (P4.57).
 */
val ContentDirectionTypography: Typography = Typography().run {
    fun TextStyle.c() = copy(textDirection = TextDirection.Content)
    Typography(
        displayLarge = displayLarge.c(), displayMedium = displayMedium.c(), displaySmall = displaySmall.c(),
        headlineLarge = headlineLarge.c(), headlineMedium = headlineMedium.c(), headlineSmall = headlineSmall.c(),
        titleLarge = titleLarge.c(), titleMedium = titleMedium.c(), titleSmall = titleSmall.c(),
        bodyLarge = bodyLarge.c(), bodyMedium = bodyMedium.c(), bodySmall = bodySmall.c(),
        labelLarge = labelLarge.c(), labelMedium = labelMedium.c(), labelSmall = labelSmall.c(),
    )
}
