package com.fedoratube.org.ui.components.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared iOS 26 Liquid Glass visual tokens & modifiers used across the navigation pill,
 * context menus, bottom sheets, channel controls, playlists, and video player chrome.
 */
object LiquidGlassDefaults {
    @Composable
    fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    /** Frosted smoked dark glass or milky light glass base fill. */
    fun containerColor(
        isDark: Boolean,
        darkAlpha: Float = 0.84f,
        lightAlpha: Float = 0.88f,
    ): Color =
        if (isDark) {
            Color(0xFF13151C).copy(alpha = darkAlpha)
        } else {
            Color(0xFFF6F8FC).copy(alpha = lightAlpha)
        }

    /** Subtle elevated frosted glass fill for grouped cards and chips on top of glass sheets. */
    fun cardColor(isDark: Boolean): Color =
        if (isDark) {
            Color(0xFF1B1E28).copy(alpha = 0.80f)
        } else {
            Color.White.copy(alpha = 0.78f)
        }

    /** Frosted dark glass suitable over bright video frames or channel banners. */
    fun mediaOverlayColor(alpha: Float = 0.62f): Color = Color(0xFF101218).copy(alpha = alpha)

    /** Angled Fresnel specular rim simulating overhead light refracting on curved glass. */
    fun borderStroke(
        isDark: Boolean,
        width: Dp = 0.85.dp,
        intensity: Float = 1f,
    ): BorderStroke =
        BorderStroke(
            width = width,
            brush =
                Brush.linearGradient(
                    colors =
                        if (isDark) {
                            listOf(
                                Color(0xFFF2F9FF).copy(alpha = (0.34f * intensity).coerceIn(0f, 1f)),
                                Color.White.copy(alpha = (0.11f * intensity).coerceIn(0f, 1f)),
                                Color.White.copy(alpha = (0.05f * intensity).coerceIn(0f, 1f)),
                                Color(0xFFD6EAFF).copy(alpha = (0.20f * intensity).coerceIn(0f, 1f)),
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = (0.92f * intensity).coerceIn(0f, 1f)),
                                Color.Black.copy(alpha = (0.07f * intensity).coerceIn(0f, 1f)),
                                Color.Black.copy(alpha = (0.04f * intensity).coerceIn(0f, 1f)),
                                Color.Black.copy(alpha = (0.12f * intensity).coerceIn(0f, 1f)),
                            )
                        },
                    start = Offset(0f, 0f),
                    end = Offset(600f, 600f),
                ),
        )

    /** Smooth top-to-bottom glass refraction sheen (clipped cleanly by the host shape). */
    fun sheenBrush(isDark: Boolean): Brush =
        Brush.verticalGradient(
            colors =
                if (isDark) {
                    listOf(
                        Color(0xFFEAF4FF).copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.18f),
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.04f),
                    )
                },
        )

    fun mediaOverlayBorder(width: Dp = 0.8.dp): BorderStroke =
        BorderStroke(
            width = width,
            brush =
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.18f),
                        ),
                ),
        )
}

/** Applies a smooth clipped Liquid Glass fill, sheen, and Fresnel rim to any container. */
fun Modifier.liquidGlass(
    shape: Shape,
    isDark: Boolean,
    darkAlpha: Float = 0.84f,
    lightAlpha: Float = 0.88f,
    borderWidth: Dp = 0.85.dp,
): Modifier =
    this
        .clip(shape)
        .background(LiquidGlassDefaults.containerColor(isDark, darkAlpha, lightAlpha))
        .background(LiquidGlassDefaults.sheenBrush(isDark))
        .border(LiquidGlassDefaults.borderStroke(isDark, borderWidth), shape)

/** Compact circular frosted Liquid Glass button (no 48dp Material IconButton halo). */
@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    containerColor: Color = LiquidGlassDefaults.mediaOverlayColor(),
    border: BorderStroke = LiquidGlassDefaults.mediaOverlayBorder(),
    rippleColor: Color = Color.White,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .size(size)
                .clip(CircleShape)
                .background(containerColor)
                .background(
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.14f),
                            ),
                    ),
                )
                .border(border, CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = rippleColor),
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
