package com.fedoratube.org.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.preferredFrameRate

/**
 * Requests the display's native peak refresh rate (60Hz / 90Hz / 120Hz+) while a list or pager is
 * actively scrolling or animating, then yields back to the OS (`0f`) at rest so LTPO/VRR panels
 * stay silky smooth during motion without wasting battery when idle.
 */
@Composable
fun Modifier.smoothScrollFrameRate(isMoving: Boolean): Modifier {
    val view = LocalView.current
    val peakRefreshRate =
        remember(view) {
            runCatching {
                val display = view.display ?: return@runCatching 0f
                val current = display.mode
                display.supportedModes
                    .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                    .maxOfOrNull { it.refreshRate }
                    ?: display.refreshRate
            }.getOrDefault(0f)
        }
    return if (peakRefreshRate > 0f) {
        this.preferredFrameRate(if (isMoving) peakRefreshRate else 0f)
    } else {
        this
    }
}
