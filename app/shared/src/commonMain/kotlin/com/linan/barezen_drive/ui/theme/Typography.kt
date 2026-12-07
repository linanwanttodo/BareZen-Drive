package com.linan.barezen_drive.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import barezen_drive.app.shared.generated.resources.Res
import barezen_drive.app.shared.generated.resources.inter_medium
import barezen_drive.app.shared.generated.resources.inter_regular
import barezen_drive.app.shared.generated.resources.inter_semibold
import barezen_drive.app.shared.generated.resources.jetbrains_mono_regular
import org.jetbrains.compose.resources.Font

/**
 * The app's type scale, on top of the Material 3 defaults, set in Inter.
 *
 * Inter ships for Latin, digits and punctuation; CJK glyphs fall back to the
 * platform font, so Chinese copy keeps the system's own CJK shapes. The family
 * is built at composition time because font resources are loaded there; the
 * wasm build preloads nothing, so the first frame may paint system glyphs for a
 * moment before the family lands.
 *
 * Only the roles this UI actually uses are overridden; the display roles and the
 * remaining headline slots keep Material's values. The stock scale is built for
 * Latin text at a desktop reading distance: the metadata line (file size and
 * date, 56 call sites) landed on 12sp, which is the smallest thing on a phone
 * screen that is still meant to be read, and the weights never separated a
 * section header from the text under it.
 *
 * Three tiers carry the hierarchy, matching the weights the interface is specced
 * at: headers 600, body 400, labels 500.
 *
 * - 20sp page title / 18sp dialog title
 * - 16sp section header and list title
 * - 14sp body - the default `Text` style (MaterialTheme provides bodyLarge)
 * - 13sp metadata, the second line of a row
 * - 12sp and 11sp labels
 *
 * `letterSpacing` is zeroed on every role here. Material's positive tracking
 * (0.25-0.5sp) exists to keep lowercase Latin from crowding; on the Chinese
 * strings this app is mostly made of it pushes each glyph apart and the line
 * reads as a row of dots instead of a word.
 *
 * `fontFeatureSettings = "tnum"` asks the font for tabular figures so digits in
 * a column (sizes, dates, latencies, percentages) align instead of jittering.
 */
private val Base = Typography()

/**
 * Code and identifier ink: paths, sizes in a monospaced block, the recording
 * timer. Provided from the theme so the family follows the bundled font.
 */
val LocalCodeFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

@Composable
fun rememberAppUiFontFamily(): FontFamily {
    val regular = Font(Res.font.inter_regular, FontWeight.Normal)
    val medium = Font(Res.font.inter_medium, FontWeight.Medium)
    val semibold = Font(Res.font.inter_semibold, FontWeight.SemiBold)
    return remember(regular, medium, semibold) { FontFamily(regular, medium, semibold) }
}

@Composable
fun rememberAppCodeFontFamily(): FontFamily {
    val regular = Font(Res.font.jetbrains_mono_regular, FontWeight.Normal)
    return remember(regular) { FontFamily(regular) }
}

fun appTypography(ui: FontFamily): Typography = Typography(
    // AlertDialog titles resolve through this slot, which is why the dialog tier
    // lives here and not in a dialog-specific style.
    headlineSmall = Base.headlineSmall.copy(
        fontFamily = ui,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineMedium = Base.headlineMedium.copy(
        fontFamily = ui,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = Base.titleLarge.copy(
        fontFamily = ui,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = Base.titleMedium.copy(
        fontFamily = ui,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = Base.titleSmall.copy(
        fontFamily = ui,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = Base.bodyLarge.copy(
        fontFamily = ui,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyMedium = Base.bodyMedium.copy(
        fontFamily = ui,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    bodySmall = Base.bodySmall.copy(
        fontFamily = ui,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    labelLarge = Base.labelLarge.copy(
        fontFamily = ui,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    ),
    labelMedium = Base.labelMedium.copy(
        fontFamily = ui,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = Base.labelSmall.copy(
        fontFamily = ui,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    ),
)