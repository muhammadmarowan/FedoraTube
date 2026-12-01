package com.fedoratube.org.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.fedoratube.org.R
import com.fedoratube.org.notification.BackgroundWorkPolicy
import com.fedoratube.org.ui.components.shared.FlowChoice
import com.fedoratube.org.ui.components.shared.FlowChoiceDialog
import com.fedoratube.org.utils.RegionCatalog
import java.util.Locale

private val CardBorderDefault = Color.White.copy(alpha = 0.08f)
private val QuickRegionCodes = listOf("BD", "US", "GB", "IN", "CA")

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
            (listOfNotNull(deviceCountry) + QuickRegionCodes).distinct().take(4)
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
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        header()

        item(key = "region_required_card") {
            RegionSelectionCard(
                trendingRegion = trendingRegion,
                regionSelected = regionSelected,
                quickCodes = quickCodes,
                onPickRegion = { code ->
                    haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    onTrendingRegionChange(code)
                },
                onOpenAllRegions = { showRegionDialog = true },
            )
        }

        item(key = "notifications_card") {
            NotificationsSettingsCard(
                asksPermission = asksPermission,
                notificationsAllowed = notificationsAllowed,
                newVideoAlerts = newVideoAlerts,
                backgroundAllowed = backgroundAllowed,
                onAllowNotificationsClick = {
                    when {
                        notificationsAllowed -> Unit
                        askedOnce -> openNotificationSettings(context)
                        else -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onNewVideoAlertsChange = onNewVideoAlertsChange,
                onAllowBackgroundClick = {
                    if (!backgroundAllowed) BackgroundWorkPolicy.requestUnrestrictedBackgroundWork(context)
                },
            )
        }

        item(key = "footnote") {
            Text(
                text = stringResource(R.string.onboarding_alerts_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun RegionSelectionCard(
    trendingRegion: String,
    regionSelected: Boolean,
    quickCodes: List<String>,
    onPickRegion: (String) -> Unit,
    onOpenAllRegions: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (!regionSelected) Color(0xFFFFB74D).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(durationMillis = 200),
        label = "regionCardBorder",
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.onboarding_region_section).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = CircleShape,
                color = if (regionSelected) Color(0xFF132D1F) else Color(0xFF2B2010),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (regionSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text =
                            stringResource(
                                if (regionSelected) {
                                    R.string.onboarding_region_selected_badge
                                } else {
                                    R.string.onboarding_region_required_badge
                                },
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (regionSelected) Color(0xFF4ADE80) else Color(0xFFFFB74D),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF141418),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAllRegions)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF212127)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.settings_item_region),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                if (regionSelected) {
                                    "${RegionCatalog.displayName(trendingRegion)} ($trendingRegion)"
                                } else {
                                    stringResource(R.string.onboarding_region_prompt)
                                },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Balanced 2x2 quick-pick grid so country buttons align symmetrically
                val rows = quickCodes.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowCodes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowCodes.forEach { code ->
                                val isPicked = regionSelected && trendingRegion == code
                                QuickRegionTile(
                                    code = code,
                                    name = RegionCatalog.displayName(code),
                                    selected = isPicked,
                                    onClick = { onPickRegion(code) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowCodes.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    onClick = onOpenAllRegions,
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1D1D22),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.onboarding_region_browse_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickRegionTile(
    code: String,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color.White else Color(0xFF1C1C21),
        border = BorderStroke(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.08f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) Color(0xFF0A0A0D).copy(alpha = 0.12f) else Color(0xFF282830))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color(0xFF0A0A0D) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF0A0A0D) else Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF0A0A0D),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun NotificationsSettingsCard(
    asksPermission: Boolean,
    notificationsAllowed: Boolean,
    newVideoAlerts: Boolean,
    backgroundAllowed: Boolean,
    onAllowNotificationsClick: () -> Unit,
    onNewVideoAlertsChange: (Boolean) -> Unit,
    onAllowBackgroundClick: () -> Unit,
) {
    val allowedText = stringResource(R.string.onboarding_alerts_allowed)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.onboarding_notifications_section).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF141418),
            border = BorderStroke(1.dp, CardBorderDefault),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                if (asksPermission) {
                    AlertsActionRow(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.onboarding_alerts_allow),
                        subtitle =
                            if (notificationsAllowed) {
                                allowedText
                            } else {
                                stringResource(R.string.onboarding_alerts_allow_summary)
                            },
                        isAllowed = notificationsAllowed,
                        onClick = onAllowNotificationsClick,
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onNewVideoAlertsChange(!newVideoAlerts) }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF212127)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NewReleases,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.onboarding_alerts_new_videos),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(R.string.onboarding_alerts_new_videos_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(checked = newVideoAlerts, onCheckedChange = onNewVideoAlertsChange)
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))

                AlertsActionRow(
                    icon = Icons.Outlined.BatterySaver,
                    title = stringResource(R.string.onboarding_alerts_background),
                    subtitle =
                        if (backgroundAllowed) {
                            allowedText
                        } else {
                            stringResource(R.string.onboarding_alerts_background_summary)
                        },
                    isAllowed = backgroundAllowed,
                    onClick = onAllowBackgroundClick,
                )
            }
        }
    }
}

@Composable
private fun AlertsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isAllowed: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !isAllowed, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF212127)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isAllowed) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF132D1F),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.onboarding_alerts_allowed),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF4ADE80),
                    )
                }
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
