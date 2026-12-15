package com.fedoratube.org.ui.components.shared

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fedoratube.org.ui.isBetaProgramEnabled

private val IosSwitchWidth = 51.dp
private val IosSwitchHeight = 31.dp
private val IosThumbSize = 27.dp
private val IosThumbPadding = 2.dp
private val IosGreen = Color(0xFF34C759)

/**
 * iOS-style pill toggle switch with a smooth spring-animated white thumb.
 */
@Composable
fun FlowSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val checkedTrackColor =
        if (isBetaProgramEnabled()) MaterialTheme.colorScheme.primary else IosGreen
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            checkedTrackColor
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosSwitchTrackColor",
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) {
            IosSwitchWidth - IosThumbSize - IosThumbPadding * 2
        } else {
            0.dp
        },
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 500f,
        ),
        label = "iosSwitchThumbOffset",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val toggleModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = null,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(width = IosSwitchWidth, height = IosSwitchHeight)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(CircleShape)
            .background(trackColor)
            .then(toggleModifier)
            .padding(IosThumbPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(IosThumbSize)
                .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
