package com.fedoratube.org.ui.components.layout.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.ui.components.icons.IosIcons
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MAX_BAR_TABS = 5

/** Compact iOS 26 SF-Symbol icon size inside the floating liquid glass pill. */
private val NavIconSize = 22.dp

/**
 * Floating iOS 26 Liquid Glass bottom navigation pill.
 *
 * Features:
 * - Translucent frosted glass capsule with subtle specular rim.
 * - Solid SF-Symbol icons with crisp labels underneath; active tab tinted in the app accent color.
 * - Interactive Liquid Glass sliding lens indicator that sits calmly at rest and expands into a
 *   refractive specular glass bubble during taps, glides, and continuous horizontal finger scrubbing.
 * - Zero per-frame Compose recomposition during sliding (driven via `graphicsLayer` + `drawWithCache`)
 *   for effortless 60Hz–120Hz fluidity.
 */
@Composable
internal fun FedoraNavigationBar(
    tabs: List<FlowTab>,
    selectedTab: FlowTab?,
    onTabSelected: (FlowTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barTabs = if (tabs.size <= MAX_BAR_TABS) tabs else tabs.take(MAX_BAR_TABS - 1)
    val overflowTabs = tabs.drop(barTabs.size)
    val totalTabsCount = (barTabs.size + (if (overflowTabs.isNotEmpty()) 1 else 0)).coerceAtLeast(1)

    val tabWidth =
        remember(totalTabsCount) {
            when {
                totalTabsCount <= 3 -> 88.dp
                totalTabsCount == 4 -> 78.dp
                else -> 68.dp
            }
        }

    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentBarTabs by rememberUpdatedState(barTabs)
    val currentOverflowTabs by rememberUpdatedState(overflowTabs)

    val selectedIndex =
        remember(barTabs, overflowTabs, selectedTab) {
            val idx = barTabs.indexOf(selectedTab)
            when {
                idx >= 0 -> idx
                overflowTabs.contains(selectedTab) -> barTabs.size
                else -> 0
            }
        }

    var isPressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val indicatorOffset = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            indicatorOffset.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec =
                    spring(
                        dampingRatio = 0.80f,
                        stiffness = 380f,
                    ),
            )
        }
    }

    // Tracks whether the liquid glass lens is actively morphing (pressed, dragging, or mid-glide)
    val isLensActive by remember(selectedIndex) {
        derivedStateOf {
            isPressed || isDragging || abs(indicatorOffset.value - selectedIndex.toFloat()) > 0.045f
        }
    }

    // Highlight the tab under the sliding glass droplet in real time during drag
    val activeVisualIndex by remember(selectedIndex, totalTabsCount) {
        derivedStateOf {
            if (isDragging) {
                indicatorOffset.value.roundToInt().coerceIn(0, totalTabsCount - 1)
            } else {
                selectedIndex
            }
        }
    }

    val lensMorph by animateFloatAsState(
        targetValue = if (isLensActive) 1f else 0f,
        animationSpec =
            spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "liquidGlassLensMorph",
    )

    val capsuleScale by animateFloatAsState(
        targetValue = if (isDragging) 1.022f else 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
        label = "navCapsuleScale",
    )

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tabWidthPx = with(density) { tabWidth.toPx() }
    var overflowExpanded by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.surface.luminance() < 0.5f
    val accentColor = colorScheme.primary
    val inactiveColor =
        if (isDarkTheme) {
            Color.White.copy(alpha = 0.90f)
        } else {
            Color(0xFF1C1C1E).copy(alpha = 0.80f)
        }
    val capsuleColor = if (isDarkTheme) Color(0xDB15151B) else Color(0xE8F6F7FA)
    val outerBorderTop = if (isDarkTheme) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.85f)
    val outerBorderMid = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val outerBorderBottom = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier
                    .graphicsLayer {
                        scaleX = capsuleScale
                        scaleY = capsuleScale
                    }
                    .wrapContentWidth()
                    .height(FlowNavigationDefaults.BarHeight),
            shape = CircleShape,
            color = capsuleColor,
            border =
                BorderStroke(
                    width = 0.85.dp,
                    brush =
                        Brush.verticalGradient(
                            colors = listOf(outerBorderTop, outerBorderMid, outerBorderBottom),
                        ),
                ),
            shadowElevation = if (isDarkTheme) 16.dp else 12.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier =
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                colors =
                                    if (isDarkTheme) {
                                        listOf(
                                            Color.White.copy(alpha = 0.07f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.16f),
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.55f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.04f),
                                        )
                                    },
                            ),
                        )
                        .padding(4.dp)
                        .pointerInput(tabWidthPx, totalTabsCount) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startX = down.position.x
                                var currentX = startX
                                var hasDragged = false
                                val touchSlop = viewConfiguration.touchSlop
                                var currentSlot = (startX / tabWidthPx).toInt().coerceIn(0, totalTabsCount - 1)
                                isPressed = true

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            if (hasDragged) {
                                                val finalSlot =
                                                    ((currentX - tabWidthPx / 2f) / tabWidthPx)
                                                        .roundToInt()
                                                        .coerceIn(0, totalTabsCount - 1)
                                                coroutineScope.launch {
                                                    indicatorOffset.animateTo(
                                                        targetValue = finalSlot.toFloat(),
                                                        animationSpec =
                                                            spring(
                                                                dampingRatio = 0.80f,
                                                                stiffness = 380f,
                                                            ),
                                                    )
                                                }
                                                if (finalSlot < currentBarTabs.size) {
                                                    currentOnTabSelected(currentBarTabs[finalSlot])
                                                } else if (currentOverflowTabs.isNotEmpty()) {
                                                    overflowExpanded = true
                                                }
                                            } else {
                                                val tapSlot =
                                                    (startX / tabWidthPx)
                                                        .toInt()
                                                        .coerceIn(0, totalTabsCount - 1)
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                coroutineScope.launch {
                                                    indicatorOffset.animateTo(
                                                        targetValue = tapSlot.toFloat(),
                                                        animationSpec =
                                                            spring(
                                                                dampingRatio = 0.80f,
                                                                stiffness = 380f,
                                                            ),
                                                    )
                                                }
                                                if (tapSlot < currentBarTabs.size) {
                                                    currentOnTabSelected(currentBarTabs[tapSlot])
                                                } else if (currentOverflowTabs.isNotEmpty()) {
                                                    overflowExpanded = true
                                                }
                                            }
                                            break
                                        }

                                        currentX = change.position.x
                                        val diff = abs(currentX - startX)
                                        if (!hasDragged && diff > touchSlop * 0.45f) {
                                            hasDragged = true
                                            isDragging = true
                                        }

                                        if (hasDragged) {
                                            change.consume()
                                            val newPillLeftPx = currentX - tabWidthPx / 2f
                                            val newIndex =
                                                (newPillLeftPx / tabWidthPx)
                                                    .coerceIn(0f, (totalTabsCount - 1).toFloat())
                                            coroutineScope.launch {
                                                indicatorOffset.snapTo(newIndex)
                                            }

                                            val newSlot = newIndex.roundToInt().coerceIn(0, totalTabsCount - 1)
                                            if (newSlot != currentSlot) {
                                                currentSlot = newSlot
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            }
                                        }
                                    }
                                } finally {
                                    isPressed = false
                                    isDragging = false
                                }
                            }
                        },
                contentAlignment = Alignment.CenterStart,
            ) {
                // iOS 26 Liquid Glass sliding lens indicator (drawn in GPU/draw phase for 120Hz smoothness)
                Box(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                translationX = indicatorOffset.value * tabWidthPx
                                val velocityStretch = (abs(indicatorOffset.velocity) * 0.014f).coerceIn(0f, 0.08f)
                                scaleX = 1f + 0.09f * lensMorph + velocityStretch
                                scaleY = 1f + 0.11f * lensMorph
                            }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .drawWithCache {
                                val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                val strokeWidthPx = 1.dp.toPx()
                                onDrawBehind {
                                    val m = lensMorph.coerceIn(0f, 1f)
                                    val fillTopAlpha =
                                        if (isDarkTheme) 0.13f + 0.13f * m else 0.07f + 0.09f * m
                                    val fillBottomAlpha =
                                        if (isDarkTheme) 0.08f + 0.08f * m else 0.04f + 0.06f * m
                                    val baseTint = if (isDarkTheme) Color.White else Color.Black

                                    // 1. Soft frosted capsule fill (brightens smoothly during glass lens morph)
                                    drawRoundRect(
                                        brush =
                                            Brush.verticalGradient(
                                                colors =
                                                    listOf(
                                                        baseTint.copy(alpha = fillTopAlpha),
                                                        baseTint.copy(alpha = fillBottomAlpha),
                                                    ),
                                            ),
                                        cornerRadius = cornerRadius,
                                    )

                                    // 2. Subtle tinted refractive glow while gliding / scrubbing
                                    if (m > 0.02f) {
                                        drawRoundRect(
                                            brush =
                                                Brush.radialGradient(
                                                    colors =
                                                        listOf(
                                                            accentColor.copy(alpha = 0.14f * m),
                                                            Color.Transparent,
                                                        ),
                                                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                                                    radius = size.width * 0.72f,
                                                ),
                                            cornerRadius = cornerRadius,
                                        )
                                    }

                                    // 3. Top specular sheen + liquid glass rim (subtle at rest, radiant when active)
                                    val rimTopAlpha =
                                        if (isDarkTheme) 0.14f + 0.48f * m else 0.35f + 0.50f * m
                                    val rimMidAlpha =
                                        if (isDarkTheme) 0.04f + 0.16f * m else 0.08f + 0.18f * m
                                    val rimBottomAlpha =
                                        if (isDarkTheme) 0.07f + 0.28f * m else 0.12f + 0.26f * m

                                    drawRoundRect(
                                        brush =
                                            Brush.linearGradient(
                                                colors =
                                                    listOf(
                                                        Color.White.copy(alpha = rimTopAlpha),
                                                        Color.White.copy(alpha = rimMidAlpha),
                                                        Color.White.copy(alpha = rimBottomAlpha),
                                                    ),
                                                start = Offset(0f, 0f),
                                                end = Offset(size.width, size.height),
                                            ),
                                        topLeft = Offset(strokeWidthPx / 2f, strokeWidthPx / 2f),
                                        size = Size(size.width - strokeWidthPx, size.height - strokeWidthPx),
                                        cornerRadius = cornerRadius,
                                        style = Stroke(width = strokeWidthPx * (0.75f + 0.45f * m)),
                                    )
                                }
                            },
                )

                Row(
                    modifier = Modifier.wrapContentWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    barTabs.forEachIndexed { index, tab ->
                        val isSelected = tab == selectedTab
                        val isHighlighted = index == activeVisualIndex
                        Box(
                            modifier =
                                Modifier
                                    .width(tabWidth)
                                    .fillMaxHeight()
                                    .semantics {
                                        this.selected = isSelected
                                        this.role = Role.Tab
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedNavTabItem(
                                tab = tab,
                                highlighted = isHighlighted,
                                selected = isSelected,
                                accentColor = accentColor,
                                inactiveColor = inactiveColor,
                            )
                        }
                    }

                    if (overflowTabs.isNotEmpty()) {
                        val isOverflowSelected = overflowTabs.contains(selectedTab)
                        val isOverflowHighlighted = activeVisualIndex == barTabs.size
                        Box(
                            modifier =
                                Modifier
                                    .width(tabWidth)
                                    .fillMaxHeight()
                                    .semantics {
                                        this.selected = isOverflowSelected
                                        this.role = Role.Tab
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            val tint by animateColorAsState(
                                targetValue = if (isOverflowHighlighted) accentColor else inactiveColor,
                                animationSpec = tween(durationMillis = 150),
                                label = "overflowNavTint",
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = IosIcons.Ellipsis,
                                    contentDescription = stringResource(R.string.nav_more),
                                    tint = tint,
                                    modifier = Modifier.size(NavIconSize),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.nav_more),
                                    color = tint,
                                    fontSize = 10.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = if (isOverflowHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            DropdownMenuPopup(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false },
                            ) {
                                DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1)) {
                                    overflowTabs.forEachIndexed { index, tab ->
                                        DropdownMenuItem(
                                            selected = tab == selectedTab,
                                            onClick = {
                                                overflowExpanded = false
                                                onTabSelected(tab)
                                            },
                                            text = { Text(text = stringResource(tab.labelRes)) },
                                            shapes = MenuDefaults.itemShape(index = index, count = overflowTabs.size),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = tab.icon(selected = false),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                                )
                                            },
                                            selectedLeadingIcon = {
                                                Icon(
                                                    imageVector = tab.icon(selected = true),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FlowNavigationBar(
    tabs: List<FlowTab>,
    selectedTab: FlowTab?,
    onTabSelected: (FlowTab) -> Unit,
    modifier: Modifier = Modifier,
) = FedoraNavigationBar(tabs, selectedTab, onTabSelected, modifier)

@Composable
private fun AnimatedNavTabItem(
    tab: FlowTab,
    highlighted: Boolean,
    selected: Boolean,
    accentColor: Color,
    inactiveColor: Color,
) {
    val itemScale by animateFloatAsState(
        targetValue = if (highlighted) 1.05f else 0.98f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "iosNavItemScale",
    )
    val contentColor by animateColorAsState(
        targetValue = if (highlighted) accentColor else inactiveColor,
        animationSpec = tween(durationMillis = 150),
        label = "iosNavItemTint",
    )
    val label = stringResource(tab.labelRes)
    Column(
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = itemScale
                    scaleY = itemScale
                }
                .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon(selected = highlighted),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(NavIconSize),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.5.sp,
            lineHeight = 12.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
