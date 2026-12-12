package com.fedoratube.org.ui.components.videoplayer.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fedoratube.org.ui.components.shared.LiquidGlassDefaults
import com.fedoratube.org.ui.theme.PlayerScrimAffordance
import com.fedoratube.org.ui.theme.PlayerScrimContent

/**
 * A crisp circular Liquid Glass icon button resting on video (zero 48dp IconButton halo).
 */
@Composable
internal fun PlayerPillIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    buttonSize: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = PlayerScrimAffordance,
    contentColor: Color = PlayerScrimContent,
    haptic: HapticFeedbackType? = HapticFeedbackType.ContextClick,
) {
    val haptics = LocalHapticFeedback.current
    val hasGlass = containerColor != Color.Transparent
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .size(buttonSize)
                .clip(CircleShape)
                .then(
                    if (hasGlass) {
                        Modifier
                            .background(LiquidGlassDefaults.mediaOverlayColor(alpha = 0.56f))
                            .background(
                                Brush.verticalGradient(
                                    colors =
                                        listOf(
                                            Color.White.copy(alpha = 0.14f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.14f),
                                        ),
                                ),
                            )
                            .border(LiquidGlassDefaults.mediaOverlayBorder(width = 0.75.dp), CircleShape)
                    } else {
                        Modifier
                    },
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    role = Role.Button,
                    onClick = {
                        haptic?.let(haptics::performHapticFeedback)
                        onClick()
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}
