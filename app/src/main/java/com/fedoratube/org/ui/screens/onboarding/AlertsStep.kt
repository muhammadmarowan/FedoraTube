package com.fedoratube.org.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.fedoratube.org.R
import com.fedoratube.org.notification.BackgroundWorkPolicy
import com.fedoratube.org.ui.components.shared.FlowChoice
import com.fedoratube.org.ui.components.shared.FlowChoiceDialog
import com.fedoratube.org.ui.components.shared.FlowSwitch
import com.fedoratube.org.utils.RegionCatalog
import java.util.Locale

private val QuickRegionCodes = listOf("BD", "US", "GB", "IN", "CA")

/**
 * Native Android settings-style Region & Alerts screen: borderless grouped surfaces over pure
 * dark background, with a YouTube quick-pick strip for mandatory country selection.
 */
@Composable
internal fun AlertsStep(
    header: LazyListScope.() -> Unit,
    newVideoAlerts: Boolean,
    onNewVideoAlertsChange: (Boolean) -> Unit,
    contentPadding: PaddingValues,
    promptBackgroundOnEntry: Boolean,
    onBackgroundPromptShown: () -> Unit,
    trendingRegion: String,
    regionSelected: Boolean,
    onTrendingRegionChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val asksPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    var notificationsAllowed by remember { mutableStateOf(notificationsAllowed(context)) }
    var backgroundAllowed by remember { mutableStateOf(BackgroundWorkPolicy.isBackgroundWorkUnrestricted(context)) }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    var showRegionDialog by rememberSaveable { mutableStateOf(false) }

    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationsAllowed = granted
            askedOnce = true
        }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsAllowed = notificationsAllowed(context)
        backgroundAllowed = BackgroundWorkPolicy.isBackgroundWorkUnrestricted(context)
    }
    LaunchedEffect(Unit) {
        if (promptBackgroundOnEntry && !BackgroundWorkPolicy.isBackgroundWorkUnrestricted(context)) {
            onBackgroundPromptShown()
            BackgroundWorkPolicy.requestUnrestrictedBackgroundWork(context)
        }
    }

    val quickCodes =
        remember {
            val deviceCountry = Locale.getDefault().country.takeIf { it in RegionCatalog.codes }
            (listOfNotNull(deviceCountry) + QuickRegionCodes).distinct().take(5)
        }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                bottom = 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        header()

        item(key = "region_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_region_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFAAAAAA),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF161616))
                            .clickable { showRegionDialog = true }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.settings_item_region),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                        Text(
                            text =
                                if (regionSelected) {
                                    RegionCatalog.displayName(trendingRegion)
                                } else {
                                    stringResource(R.string.onboarding_region_prompt)
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (regionSelected) Color(0xFFAAAAAA) else Color(0xFF3EA6FF),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF717171),
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(quickCodes, key = { it }) { code ->
                        val picked = regionSelected && trendingRegion == code
                        Row(
                            modifier =
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (picked) Color.White else Color(0xFF212121))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                                        onTrendingRegionChange(code)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (picked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF0F0F0F),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = RegionCatalog.displayName(code),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (picked) Color(0xFF0F0F0F) else Color(0xFFF1F1F1),
                            )
                        }
                    }

                    item(key = "all_regions") {
                        Text(
                            text = stringResource(R.string.onboarding_region_more),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF3EA6FF),
                            modifier =
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF212121))
                                    .clickable { showRegionDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        item(key = "notifications_section") {
            val allowedText = stringResource(R.string.onboarding_alerts_allowed)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_notifications_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFAAAAAA),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF161616)),
                ) {
                    if (asksPermission) {
                        NativeSettingNavRow(
                            icon = Icons.Outlined.Notifications,
                            title = stringResource(R.string.onboarding_alerts_allow),
                            subtitle =
                                if (notificationsAllowed) {
                                    allowedText
                                } else {
                                    stringResource(R.string.onboarding_alerts_allow_summary)
                                },
                            completed = notificationsAllowed,
                            onClick = {
                                when {
                                    notificationsAllowed -> Unit
                                    askedOnce -> openNotificationSettings(context)
                                    else -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF262626), modifier = Modifier.padding(horizontal = 16.dp))
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onNewVideoAlertsChange(!newVideoAlerts) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NewReleases,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.onboarding_alerts_new_videos),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_alerts_new_videos_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8E8E93),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        FlowSwitch(checked = newVideoAlerts, onCheckedChange = onNewVideoAlertsChange)
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF262626), modifier = Modifier.padding(horizontal = 16.dp))

                    NativeSettingNavRow(
                        icon = Icons.Outlined.BatterySaver,
                        title = stringResource(R.string.onboarding_alerts_background),
                        subtitle =
                            if (backgroundAllowed) {
                                allowedText
                            } else {
                                stringResource(R.string.onboarding_alerts_background_summary)
                            },
                        completed = backgroundAllowed,
                        onClick = {
                            if (!backgroundAllowed) BackgroundWorkPolicy.requestUnrestrictedBackgroundWork(context)
                        },
                    )
                }
            }
        }

        item(key = "footnote") {
            Text(
                text = stringResource(R.string.onboarding_alerts_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF717171),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showRegionDialog) {
        val regionOptions = remember { RegionCatalog.sorted().map { (code, name) -> FlowChoice(code, name) } }
        FlowChoiceDialog(
            title = stringResource(R.string.settings_region_dialog_title),
            options = regionOptions,
            selected = if (regionSelected) trendingRegion else "",
            onSelect = { code ->
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onTrendingRegionChange(code)
                showRegionDialog = false
            },
            onDismiss = { showRegionDialog = false },
        )
    }
}

@Composable
private fun NativeSettingNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    completed: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !completed, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF8E8E93),
            )
        }
        Icon(
            imageVector = if (completed) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (completed) Color(0xFF3EA6FF) else Color(0xFF717171),
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun notificationsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun openNotificationSettings(context: Context) {
    val intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
