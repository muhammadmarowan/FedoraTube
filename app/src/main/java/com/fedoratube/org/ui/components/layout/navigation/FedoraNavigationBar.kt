package com.fedoratube.org.ui.components.layout.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.fedoratube.org.ui.components.icons.IosIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import kotlin.math.roundToInt

private const val MAX_BAR_TABS = 5

/** Crisp iOS SF-Symbol navigation bar icon size and pill slot width. */
private val NavIconSize = 23.dp
private val TabWidth = 74.dp

/**
 * Modern floating liquid glass bottom navigation bar matching the YouTube iOS design.
 * Features a concentric frosted capsule indicator that fits the outer border perfectly,
 * smooth sliding animations, and responsive gesture-based scrubbing/sliding across tabs.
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
    val totalTabsCount = barTabs.size + (if (overflowTabs.isNotEmpty()) 1 else 0)

    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentBarTabs by rememberUpdatedState(barTabs)
    val currentOverflowTabs by rememberUpdatedState(overflowTabs)

    val selectedIndex = remember(barTabs, overflowTabs, selectedTab) {
        val idx = barTabs.indexOf(selectedTab)
        if (idx >= 0) idx
        else if (overflowTabs.contains(selectedTab)) barTabs.size
        else 0
    }

    var isDragging by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val indicatorOffset = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            indicatorOffset.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val capsuleScale by animateFloatAsState(
        targetValue = if (isDragging) 1.035f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "navCapsuleScale",
    )
    val pillScaleX by animateFloatAsState(
        targetValue = if (isDragging) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
        label = "navPillScaleX",
    )
    val pillScaleY by animateFloatAsState(
        targetValue = if (isDragging) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
        label = "navPillScaleY",
    )

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tabWidthPx = with(density) { TabWidth.toPx() }
    var overflowExpanded by remember { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = 14.dp),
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
            color = Color(0xE6141418),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
            ),
            shadowElevation = 18.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.09f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.18f),
                            ),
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

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (hasDragged) {
                                            val finalSlot = ((currentX - tabWidthPx / 2f) / tabWidthPx).roundToInt().coerceIn(0, totalTabsCount - 1)
                                            coroutineScope.launch {
                                                indicatorOffset.animateTo(
                                                    targetValue = finalSlot.toFloat(),
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMedium,
                                                    ),
                                                )
                                            }
                                            if (finalSlot < currentBarTabs.size) {
                                                currentOnTabSelected(currentBarTabs[finalSlot])
                                            } else if (currentOverflowTabs.isNotEmpty()) {
                                                overflowExpanded = true
                                            }
                                        } else {
                                            val tapSlot = (startX / tabWidthPx).toInt().coerceIn(0, totalTabsCount - 1)
                                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            coroutineScope.launch {
                                                indicatorOffset.animateTo(
                                                    targetValue = tapSlot.toFloat(),
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMedium,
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
                                    val diff = kotlin.math.abs(currentX - startX)
                                    if (!hasDragged && diff > touchSlop / 2) {
                                        hasDragged = true
                                        isDragging = true
                                    }

                                    if (hasDragged) {
                                        change.consume()
                                        val newPillLeftPx = currentX - tabWidthPx / 2f
                                        val newIndex = (newPillLeftPx / tabWidthPx).coerceIn(0f, (totalTabsCount - 1).toFloat())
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
                                isDragging = false
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                // Concentric liquid glass indicator pill with specular rim & drag magnification
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = (indicatorOffset.value * tabWidthPx).roundToInt(), y = 0) }
                        .graphicsLayer {
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                        .width(TabWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDragging) 0.30f else 0.24f),
                                    Color.White.copy(alpha = if (isDragging) 0.20f else 0.15f),
                                ),
                            ),
                        )
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.10f),
                                ),
                            ),
                            shape = CircleShape,
                        ),
                )

                Row(
                    modifier = Modifier.wrapContentWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    barTabs.forEach { tab ->
                        val selected = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .width(TabWidth)
                                .fillMaxHeight()
                                .semantics {
                                    this.selected = selected
                                    this.role = Role.Tab
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedNavIcon(tab = tab, selected = selected)
                        }
                    }

                    if (overflowTabs.isNotEmpty()) {
                        val isOverflowSelected = overflowTabs.contains(selectedTab)
                        Box(
                            modifier = Modifier
                                .width(TabWidth)
                                .fillMaxHeight()
                                .semantics {
                                    this.selected = isOverflowSelected
                                    this.role = Role.Tab
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IosIcons.Ellipsis,
                                contentDescription = stringResource(R.string.nav_more),
                                tint = if (isOverflowSelected) Color.White else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(NavIconSize),
                            )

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
private fun AnimatedNavIcon(
    tab: FlowTab,
    selected: Boolean,
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.96f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "iosNavIconScale",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
        animationSpec = tween(durationMillis = 160),
        label = "iosNavIconTint",
    )
    Icon(
        imageVector = tab.icon(selected = selected),
        contentDescription = stringResource(tab.labelRes),
        tint = iconTint,
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
                .semantics { this.selected = selected }
                .size(NavIconSize),
    )
}
