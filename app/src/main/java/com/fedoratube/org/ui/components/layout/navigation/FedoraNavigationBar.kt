package com.fedoratube.org.ui.components.layout.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/** Modern YouTube icon size: 24 dp (icon-only bottom bar). */
private val NavIconSize = 24.dp
private val TabWidth = 66.dp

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

    val selectedIndex = remember(barTabs, overflowTabs, selectedTab) {
        val idx = barTabs.indexOf(selectedTab)
        if (idx >= 0) idx
        else if (overflowTabs.contains(selectedTab)) barTabs.size
        else 0
    }

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "nav_indicator_slide",
    )

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tabWidthPx = with(density) { TabWidth.toPx() }
    var overflowExpanded by remember { mutableStateOf(false) }

    fun selectTabFromOffset(x: Float) {
        val targetIndex = (x / tabWidthPx).toInt().coerceIn(0, totalTabsCount - 1)
        if (targetIndex < barTabs.size) {
            val targetTab = barTabs[targetIndex]
            if (targetTab != selectedTab) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onTabSelected(targetTab)
            }
        } else if (overflowTabs.isNotEmpty()) {
            overflowExpanded = true
        }
    }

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
                    .wrapContentWidth()
                    .height(FlowNavigationDefaults.BarHeight),
            shape = CircleShape,
            color = Color(0xD916161A),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.10f),
                    ),
                ),
            ),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier
                    .padding(3.dp)
                    .pointerInput(barTabs, totalTabsCount, tabWidthPx, selectedTab) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            selectTabFromOffset(down.position.x)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) break
                                selectTabFromOffset(change.position.x)
                                change.consume()
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                // Sliding indicator pill - concentric with outer capsule border (3dp padding all around)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = (animatedIndex * tabWidthPx).roundToInt(), y = 0) }
                        .width(TabWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(
                            width = 0.5.dp,
                            color = Color.White.copy(alpha = 0.18f),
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
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = stringResource(R.string.nav_more),
                                tint = if (isOverflowSelected) Color.White else Color.White.copy(alpha = 0.70f),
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
    val pop = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            pop.snapTo(0.88f)
            pop.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else {
            pop.snapTo(1f)
        }
    }
    Icon(
        imageVector = tab.icon(selected = selected),
        contentDescription = stringResource(tab.labelRes),
        tint =
            if (selected) {
                Color.White
            } else {
                Color.White.copy(alpha = 0.70f)
            },
        modifier =
            Modifier
                .semantics { this.selected = selected }
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .size(NavIconSize),
    )
}
