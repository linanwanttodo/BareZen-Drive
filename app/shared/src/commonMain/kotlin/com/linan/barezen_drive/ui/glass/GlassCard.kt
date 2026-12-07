package com.linan.barezen_drive.ui.glass

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.ui.theme.LocalCardAlpha
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha
import com.linan.barezen_drive.ui.theme.hairlineStroke
import androidx.compose.material3.Text

/**
 * NPatch-style frosted card: a rounded translucent panel that content groups
 * sit on, floating over the wallpaper. Cards keep a readability floor higher
 * than the page panel so text is always legible over a busy background.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val panelAlpha = LocalCardAlpha.current
    // Readability floor: cards carry text, so they stay more opaque than the
    // page-level panel regardless of where the user drags the slider.
    val alpha = (panelAlpha * 1.4f).coerceIn(0.55f, 0.97f)
    // Flat mode relies on the surface tone against the page (the two are
    // deliberately two lightness steps apart); only a translucent card over a
    // wallpaper needs an edge to say where it stops.
    val border = if (LocalPanelAlpha.current < 0.99f) hairlineStroke() else null
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        tonalElevation = 0.dp,
    ) {
        Column(content = content)
    }
}

/** Section header shown above a card group, NPatch-style. */
@Composable
fun GlassSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    /** True when the header sits INSIDE a card whose content already has 16dp
     *  padding; the card-edge indent would otherwise double to 44dp. */
    inCard: Boolean = false,
) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        // 12dp card margin + 16dp card content = the row text's left edge.
        modifier = modifier.padding(
            start = if (inCard) 0.dp else 28.dp,
            end = if (inCard) 0.dp else 24.dp,
            top = if (inCard) 0.dp else 12.dp,
            bottom = if (inCard) 8.dp else 4.dp,
        ),
    )
}
