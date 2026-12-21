package com.fedoratube.org.ui.components.shared.quickactions

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.R
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.shared.LiquidGlassDefaults
import com.fedoratube.org.ui.components.shared.SaveVideoSheet
import com.fedoratube.org.ui.components.shared.rememberVideoShareAction

private val MenuIconSize = 20.dp

/**
 * iOS 26 Liquid Glass context menu opened from a video card's 3-dot button.
 * Uses translucent smoked/frosted glass, Fresnel specular rim, crisp SF-Symbol icons,
 * and subtle section separation for feed feedback & destructive channel blocking.
 */
@Composable
fun VideoQuickActionsMenu(
    video: Video,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    title: String = video.title,
    viewModel: QuickActionsViewModel = sharedQuickActionsViewModel(),
) {
    var showSave by remember { mutableStateOf(false) }
    if (!expanded && !showSave) return

    val watchLaterIds by viewModel.watchLaterIds.collectAsStateWithLifecycle()
    val share = rememberVideoShareAction()
    val haptics = LocalHapticFeedback.current
    val isWatchLater = video.id in watchLaterIds
    val isDark = LiquidGlassDefaults.isDarkSurface()
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val errorColor = MaterialTheme.colorScheme.error

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(22.dp),
        containerColor = if (isDark) Color(0xFF0F0F0F) else Color(0xFFFFFFFF),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = LiquidGlassDefaults.borderStroke(isDark = isDark, width = 0.85.dp),
        modifier = Modifier.widthIn(min = 242.dp),
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.watch_later),
                    fontWeight = if (isWatchLater) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isWatchLater) primaryColor else onSurface,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isWatchLater) IosIcons.ClockFill else IosIcons.Clock,
                    contentDescription = null,
                    tint = if (isWatchLater) primaryColor else onSurface,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                viewModel.toggleWatchLater(video)
                onDismissRequest()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.save_to_playlist),
                    fontWeight = FontWeight.Medium,
                    color = onSurface,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = IosIcons.Bookmark,
                    contentDescription = null,
                    tint = onSurface,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            onClick = {
                showSave = true
                onDismissRequest()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.download),
                    fontWeight = FontWeight.Medium,
                    color = onSurface,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = IosIcons.ArrowDownCircle,
                    contentDescription = null,
                    tint = onSurface,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                viewModel.requestDownload(video)
                onDismissRequest()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.share),
                    fontWeight = FontWeight.Medium,
                    color = onSurface,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = IosIcons.ShareIos,
                    contentDescription = null,
                    tint = onSurface,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            onClick = {
                share(video.id, title, video.isShort)
                onDismissRequest()
            },
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            thickness = 0.6.dp,
            color = onSurface.copy(alpha = 0.10f),
        )

        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.interested),
                    fontWeight = FontWeight.Medium,
                    color = onSurface,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = IosIcons.HandThumbsUp,
                    contentDescription = null,
                    tint = onSurface,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                viewModel.markAsInteresting(video)
                onDismissRequest()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.not_interested),
                    fontWeight = FontWeight.Medium,
                    color = onSurface,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = IosIcons.HandThumbsDown,
                    contentDescription = null,
                    tint = onSurface,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                viewModel.markNotInterested(video)
                onDismissRequest()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.dont_show_channel),
                    fontWeight = FontWeight.Medium,
                    color = errorColor,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = IosIcons.NoSign,
                    contentDescription = null,
                    tint = errorColor,
                    modifier = Modifier.size(MenuIconSize),
                )
            },
            colors =
                MenuDefaults.itemColors(
                    textColor = errorColor,
                    leadingIconColor = errorColor,
                ),
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                viewModel.blockChannel(video)
                onDismissRequest()
            },
        )
    }

    if (showSave) {
        SaveVideoSheet(
            video = video,
            onDismiss = { showSave = false },
        )
    }
}
