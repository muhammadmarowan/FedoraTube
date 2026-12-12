/*
 * Copyright (C) 2026 FedoraTube Contributors
 *
 * This file is part of Fedora Tube (https://github.com/muhammadmarowan/FedoraTube).
 */

package com.fedoratube.org.ui.components.channel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.innertube.pages.channel.ChannelFilterGroup
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.shared.FlowCenteredPopupDialog
import com.fedoratube.org.ui.components.shared.LiquidGlassCircleButton
import com.fedoratube.org.ui.components.shared.LiquidGlassDefaults

/**
 * Professional iOS-style Liquid Glass sort/filter sheet for Channel pages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelSortBottomSheet(
    groups: List<ChannelFilterGroup>,
    selection: List<Int>,
    onFilterSelected: (groupIndex: Int, optionIndex: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val dropdowns = groups.withIndex().filter { it.value.isDropdown || it.value.options.isNotEmpty() }
    if (dropdowns.isEmpty()) return

    val isDark = LiquidGlassDefaults.isDarkSurface()
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    FlowCenteredPopupDialog(
        onDismissRequest = onDismissRequest,
        containerColor = Color.Black,
        useLiquidGlass = false,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            // iOS-style Header
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.filter_sort_by),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                    color = onSurface,
                    modifier = Modifier.weight(1f),
                )
                LiquidGlassCircleButton(
                    onClick = onDismissRequest,
                    size = 32.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, onSurface.copy(alpha = 0.12f)),
                    rippleColor = onSurface,
                ) {
                    Icon(
                        imageVector = IosIcons.Xmark,
                        contentDescription = stringResource(R.string.close),
                        tint = onSurface,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            dropdowns.forEachIndexed { position, (groupIndex, group) ->
                if (position > 0) {
                    Spacer(Modifier.height(14.dp))
                }
                val groupTitle = group.title
                if (dropdowns.size > 1 && groupTitle != null) {
                    Text(
                        text = groupTitle.uppercase(),
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                color = onSurfaceVariant,
                            ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }

                val selectedIndex = selection.getOrElse(groupIndex) { -1 }
                val activeIndex =
                    when {
                        selectedIndex >= 0 -> selectedIndex
                        group.marksFirstByDefault -> 0
                        else -> -1
                    }

                // Grouped Card on solid black sheet background
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        group.options.forEachIndexed { optIndex, option ->
                            val isActive = optIndex == activeIndex
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .background(if (isActive) accent.copy(alpha = 0.12f) else Color.Transparent)
                                        .clickable {
                                            onFilterSelected(groupIndex, optIndex)
                                            onDismissRequest()
                                        }
                                        .padding(horizontal = 18.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = option.label,
                                    style =
                                        MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isActive) accent else onSurface,
                                        ),
                                    modifier = Modifier.weight(1f),
                                )
                                if (isActive) {
                                    Icon(
                                        imageVector = IosIcons.CheckmarkCircleFill,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            if (optIndex < group.options.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    thickness = 0.55.dp,
                                    color = onSurface.copy(alpha = 0.10f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
