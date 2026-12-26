package com.tournaments.velorix.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.ui.theme.InterFont

/**
 * Shared editorial layout, spacing, and hairline rhythm tokens for Parts 1–4
 * of the Tournament Detail refactor.
 *
 * NOTE: Strictly controls visual hierarchy and spacing. Colors always come from
 * the screen's dynamic thumbnail-extracted `TournamentPaletteEngine` tokens
 * and active light/dark theme — never hardcoded overrides.
 */
object EditorialTokens {
    val HorizontalGutter: Dp = 20.dp
    val SectionDividerVertical: Dp = 20.dp
    val HeadlineBottomGap: Dp = 14.dp
    val RowHeight: Dp = 44.dp
    val HairlineThickness: Dp = 0.5.dp

    // Neutral translucent surface/hairline alphas (applied over theme/palette ink)
    const val TonalChipAlpha = 0.055f
    const val CredentialStripFillAlpha = 0.045f
    const val CredentialStripBorderAlpha = 0.12f
    const val HairlineSectionAlpha = 0.10f
    const val HairlineRowAlpha = 0.06f
    const val HairlineVerticalAlpha = 0.12f
    const val StickyBarSurfaceAlpha = 0.94f

    // Text hierarchy alphas (applied over theme/palette primary ink)
    const val TextBodyAlpha = 0.80f
    const val TextSecondaryAlpha = 0.62f
    const val TextMutedAlpha = 0.48f
}

/** Open-canvas 0.5.dp editorial section divider spanning the horizontal gutter. */
@Composable
fun EditorialSectionDivider(
    color: Color,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = EditorialTokens.SectionDividerVertical
) {
    HorizontalDivider(
        color = color,
        thickness = EditorialTokens.HairlineThickness,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = EditorialTokens.HorizontalGutter, vertical = verticalPadding)
    )
}

/** Apple Sports / BitChord-style editorial headline thread sitting directly on the canvas. */
@Composable
fun EditorialSectionHeader(
    title: String,
    titleColor: Color,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = InterFont,
            color = titleColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.25).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (trailing != null) {
            trailing()
        }
    }
}

/** Box-free 44.dp editorial key/value row separated by a 0.5.dp hairline. */
@Composable
fun EditorialKeyValueRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    dividerColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = EditorialTokens.RowHeight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = InterFont,
                color = labelColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = 16.dp)
            )
            Text(
                text = value,
                fontFamily = InterFont,
                color = valueColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (dividerColor != null) {
            HorizontalDivider(
                color = dividerColor,
                thickness = EditorialTokens.HairlineThickness
            )
        }
    }
}
