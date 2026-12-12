package com.fedoratube.org.ui.screens.settings.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.ui.graphics.vector.ImageVector
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.settings.SettingsDestination

/** One distinct iOS-style SF Symbol icon per settings page, used on its row in the settings list. */
internal fun destinationIcon(destination: SettingsDestination): ImageVector =
    if (destination == SettingsDestination.HIDDEN_CONTENT) {
        IosIcons.NoSign
    } else {
        when (destination.root) {
            SettingsDestination.HOME -> IosIcons.Gearshape
            SettingsDestination.TASTE -> IosIcons.Sparkles
            SettingsDestination.APPEARANCE -> Icons.Outlined.Palette
            SettingsDestination.LANGUAGE_REGION -> IosIcons.Globe
            SettingsDestination.PLAYBACK -> IosIcons.PlayCircle
            SettingsDestination.QUALITY -> IosIcons.HighQuality
            SettingsDestination.CONTENT -> IosIcons.ListBullet
            SettingsDestination.TOPICS -> IosIcons.Sparkles
            SettingsDestination.INTEGRATIONS -> Icons.Outlined.Extension
            SettingsDestination.BACKUP -> Icons.Outlined.CloudSync
            SettingsDestination.SYNC -> Icons.Outlined.Devices
            SettingsDestination.HISTORY -> IosIcons.Clock
            SettingsDestination.DOWNLOADS -> IosIcons.ArrowDownCircle
            SettingsDestination.NOTIFICATIONS -> IosIcons.Bell
            SettingsDestination.NETWORK -> IosIcons.Globe
            SettingsDestination.WELLBEING -> IosIcons.Hourglass
            SettingsDestination.WIDGETS -> Icons.Outlined.Widgets
            SettingsDestination.ABOUT -> IosIcons.InfoCircle
            SettingsDestination.DIAGNOSTICS -> Icons.Outlined.BugReport
            else -> IosIcons.Gearshape
        }
    }

internal object HomeRowIcons {
    val DeepFlow: ImageVector = Icons.Outlined.VisibilityOff
    val DeepFlowDuration: ImageVector = IosIcons.Clock
    val DeepFlowHistory: ImageVector = IosIcons.Clock
    val DeepFlowScrobble: ImageVector = Icons.Outlined.CloudUpload
    val DeepFlowOnSearch: ImageVector = IosIcons.MagnifyingGlass
    val Updates: ImageVector = IosIcons.ArrowClockwise
}
