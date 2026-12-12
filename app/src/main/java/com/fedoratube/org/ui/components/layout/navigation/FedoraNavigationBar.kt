package com.fedoratube.org.ui.components.layout.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
private val NavIconSize = 19.5.dp
private val CapsuleInnerPadding = 3.5.dp

/**
 * Compact floating iOS 26 Liquid Glass bottom navigation pill.
 *
 * Features:
 * - Slimmer, refined floating capsule (`56.dp` height) with multi-layer Liquid Glass optics:
 *   translucent smoked/frosted body, curved top specular highlight, inner bevel depth, and
 *   dual-angle Fresnel glass rim.
 * - Solid SF-Symbol icons with crisp compact labels; active tab tinted in the app accent color.
 * - Interactive Liquid Glass sliding lens that rests as a pillowy frosted glass cushion and
 *   morphs into a crystalline refractive droplet on tap, glide, or continuous horizontal scrub.
 * - Zero per-frame Compose recomposition (`graphicsLayer` + `drawWithCache`) for 60Hz–120Hz fluidity.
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
                totalTabsCount <= 3 -> 76.dp
                totalTabsCount == 4 -> 68.dp
                else -> 60.dp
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
                        dampingRatio = 0.78f,
                        stiffness = 420f,
                    ),
            )
        }
    }

    val isLensActive by remember(selectedIndex) {
        derivedStateOf {
            isPressed || isDragging || abs(indicatorOffset.value - selectedIndex.toFloat()) > 0.04f
        }
    }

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
                dampingRatio = 0.70f,
                stiffness = 420f,
            ),
        label = "liquidGlassLensMorph",
    )

    val capsuleScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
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
            Color.White.copy(alpha = 0.88f)
        } else {
            Color(0xFF1C1C1E).copy(alpha = 0.78f)
        }
    val capsuleBaseColor = if (isDarkTheme) Color(0xCC111218) else Color(0xDCF6F8FC)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = 10.dp),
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
            color = capsuleBaseColor,
            shadowElevation = if (isDarkTheme) 18.dp else 12.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier =
                    Modifier
                        .drawWithCache {
                            val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            val outerStroke = 0.9.dp.toPx()
                            val innerStroke = 0.65.dp.toPx()
                            val specularInset = 1.25.dp.toPx()

                            val bodySheen =
                                Brush.verticalGradient(
                                    colors =
                                        if (isDarkTheme) {
                                            listOf(
                                                Color(0xFFEAF4FF).copy(alpha = 0.12f),
                                                Color.White.copy(alpha = 0.03f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.24f),
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.72f),
                                                Color.White.copy(alpha = 0.16f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.05f),
                                            )
                                        },
                                )

                            val topGlossBand =
                                Brush.verticalGradient(
                                    colors =
                                        if (isDarkTheme) {
                                            listOf(
                                                Color.White.copy(alpha = 0.16f),
                                                Color.Transparent,
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.85f),
                                                Color.Transparent,
                                            )
                                        },
                                    startY = 0f,
                                    endY = size.height * 0.42f,
                                )

                            val outerRim =
                                Brush.linearGradient(
                                    colors =
                                        if (isDarkTheme) {
                                            listOf(
                                                Color(0xFFF0F8FF).copy(alpha = 0.42f),
                                                Color.White.copy(alpha = 0.14f),
                                                Color.White.copy(alpha = 0.06f),
                                                Color(0xFFD6EAFF).copy(alpha = 0.24f),
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.95f),
                                                Color.Black.copy(alpha = 0.07f),
                                                Color.Black.copy(alpha = 0.05f),
                                                Color.Black.copy(alpha = 0.13f),
                                            )
                                        },
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height),
                                )

                            val innerDepthColor =
                                if (isDarkTheme) {
                                    Color.Black.copy(alpha = 0.38f)
                                } else {
                                    Color.White.copy(alpha = 0.65f)
                                }

                            onDrawBehind {
                                // 1. Multi-stop translucent liquid glass body sheen
                                drawRoundRect(brush = bodySheen, cornerRadius = cornerRadius)

                                // 2. Curved top glass specular reflection
                                drawRoundRect(
                                    brush = topGlossBand,
                                    topLeft = Offset(specularInset, specularInset),
                                    size = Size(size.width - specularInset * 2f, size.height * 0.46f),
                                    cornerRadius = CornerRadius(size.height * 0.45f, size.height * 0.45f),
                                )

                                // 3. Subtle inner bevel ring for physical glass thickness
                                val bevelOffset = outerStroke + innerStroke * 0.5f
                                drawRoundRect(
                                    color = innerDepthColor,
                                    topLeft = Offset(bevelOffset, bevelOffset),
                                    size = Size(size.width - bevelOffset * 2f, size.height - bevelOffset * 2f),
                                    cornerRadius = cornerRadius,
                                    style = Stroke(width = innerStroke),
                                )

                                // 4. Crisp Fresnel specular outer glass rim
                                drawRoundRect(
                                    brush = outerRim,
                                    topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
                                    size = Size(size.width - outerStroke, size.height - outerStroke),
                                    cornerRadius = cornerRadius,
                                    style = Stroke(width = outerStroke),
                                )
                            }
                        }
                        .padding(CapsuleInnerPadding)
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
                                                                dampingRatio = 0.78f,
                                                                stiffness = 420f,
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
                                                                dampingRatio = 0.78f,
                                                                stiffness = 420f,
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
                                        if (!hasDragged && diff > touchSlop * 0.42f) {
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
                // iOS 26 Liquid Glass refractive sliding lens (pure GPU/draw-phase animation)
                Box(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                translationX = indicatorOffset.value * tabWidthPx
                                val velocityStretch = (abs(indicatorOffset.velocity) * 0.015f).coerceIn(0f, 0.09f)
                                scaleX = 1f + 0.085f * lensMorph + velocityStretch
                                scaleY = 1f + 0.115f * lensMorph - velocityStretch * 0.25f
                            }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .drawWithCache {
                                val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                val baseStroke = 0.85.dp.toPx()
                                onDrawBehind {
                                    val m = lensMorph.coerceIn(0f, 1f)
                                    val baseTint = if (isDarkTheme) Color.White else Color.Black

                                    // 1. Pillowy glass cushion fill (becomes brighter & more translucent as lens lifts)
                                    val fillTop = if (isDarkTheme) 0.13f + 0.14f * m else 0.07f + 0.10f * m
                                    val fillMid = if (isDarkTheme) 0.07f + 0.08f * m else 0.04f + 0.05f * m
                                    val fillBottom = if (isDarkTheme) 0.10f + 0.10f * m else 0.05f + 0.07f * m
                                    drawRoundRect(
                                        brush =
                                            Brush.verticalGradient(
                                                colors =
                                                    listOf(
                                                        baseTint.copy(alpha = fillTop),
                                                        baseTint.copy(alpha = fillMid),
                                                        baseTint.copy(alpha = fillBottom),
                                                    ),
                                            ),
                                        cornerRadius = cornerRadius,
                                    )

                                    // 2. Soft refractive accent bloom inside the liquid glass lens
                                    drawRoundRect(
                                        brush =
                                            Brush.radialGradient(
                                                colors =
                                                    listOf(
                                                        accentColor.copy(alpha = 0.07f + 0.14f * m),
                                                        Color.Transparent,
                                                    ),
                                                center = Offset(size.width * 0.5f, size.height * 0.42f),
                                                radius = size.width * 0.68f,
                                            ),
                                        cornerRadius = cornerRadius,
                                    )

                                    // 3. Top liquid gloss crescent simulating curved glass lens refraction
                                    val glossAlpha = if (isDarkTheme) 0.12f + 0.26f * m else 0.45f + 0.35f * m
                                    drawRoundRect(
                                        brush =
                                            Brush.verticalGradient(
                                                colors =
                                                    listOf(
                                                        Color.White.copy(alpha = glossAlpha),
                                                        Color.Transparent,
                                                    ),
                                                startY = 0f,
                                                endY = size.height * 0.48f,
                                            ),
                                        topLeft = Offset(baseStroke * 2f, baseStroke),
                                        size = Size(size.width - baseStroke * 4f, size.height * 0.44f),
                                        cornerRadius = CornerRadius(size.height * 0.42f, size.height * 0.42f),
                                    )

                                    // 4. Crystalline Fresnel specular rim (subtle at rest, luminous when gliding)
                                    val rimTopLeft = if (isDarkTheme) 0.20f + 0.54f * m else 0.45f + 0.45f * m
                                    val rimMid = if (isDarkTheme) 0.04f + 0.18f * m else 0.08f + 0.20f * m
                                    val rimBottomRight = if (isDarkTheme) 0.10f + 0.34f * m else 0.14f + 0.28f * m
                                    val strokeWidth = baseStroke * (0.85f + 0.45f * m)

                                    drawRoundRect(
                                        brush =
                                            Brush.linearGradient(
                                                colors =
                                                    listOf(
                                                        Color(0xFFF2F9FF).copy(alpha = rimTopLeft),
                                                        Color.White.copy(alpha = rimMid),
                                                        Color(0xFFDCEEFF).copy(alpha = rimBottomRight),
                                                    ),
                                                start = Offset(0f, 0f),
                                                end = Offset(size.width, size.height),
                                            ),
                                        topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                        cornerRadius = cornerRadius,
                                        style = Stroke(width = strokeWidth),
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
                                animationSpec = tween(durationMillis = 140),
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
                                Spacer(modifier = Modifier.height(1.5.dp))
                                Text(
                                    text = stringResource(R.string.nav_more),
                                    color = tint,
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    letterSpacing = 0.15.sp,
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
        targetValue = if (highlighted) 1.05f else 0.97f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f),
        label = "iosNavItemScale",
    )
    val contentColor by animateColorAsState(
        targetValue = if (highlighted) accentColor else inactiveColor,
        animationSpec = tween(durationMillis = 140),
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
        Spacer(modifier = Modifier.height(1.5.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 9.5.sp,
            lineHeight = 11.sp,
            letterSpacing = 0.15.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
