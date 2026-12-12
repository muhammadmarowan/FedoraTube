package com.fedoratube.org.ui.components.channel

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fedoratube.org.ui.components.shared.LiquidGlassDefaults
import com.fedoratube.org.ui.theme.extendedColors

/**
 * Sleek iOS 26 Liquid Glass pill tab bar for Channel sections (Videos, Playlists, About, etc.).
 */
@Composable
internal fun ChannelTabRow(
    selectedIndex: Int,
    tabs: List<String>,
    onTabSelected: (Int) -> Unit,
) {
    val isDark = LiquidGlassDefaults.isDarkSurface()
    val accent = MaterialTheme.colorScheme.primary
    val scrollState = rememberScrollState()

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val bgColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            if (isDark) accent.copy(alpha = 0.20f) else accent.copy(alpha = 0.14f)
                        } else {
                            if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                        },
                    animationSpec = tween(durationMillis = 160),
                    label = "channelTabBg",
                )
                val borderColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            accent.copy(alpha = 0.45f)
                        } else {
                            if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                        },
                    animationSpec = tween(durationMillis = 160),
                    label = "channelTabBorder",
                )
                val textColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            accent
                        } else {
                            MaterialTheme.extendedColors.textSecondary
                        },
                    animationSpec = tween(durationMillis = 160),
                    label = "channelTabText",
                )

                Box(
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(0.8.dp, borderColor, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = { onTabSelected(index) },
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                    )
                }
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            thickness = 0.5.dp,
        )
    }
}
