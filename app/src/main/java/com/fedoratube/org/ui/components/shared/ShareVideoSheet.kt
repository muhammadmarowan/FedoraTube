package com.fedoratube.org.ui.components.shared

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.fedoratube.org.R
import com.fedoratube.org.player.EnhancedPlayerManager
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.isBetaProgramEnabled
import com.fedoratube.org.utils.shareVideo
import com.fedoratube.org.utils.shareVideoIntent
import com.fedoratube.org.utils.shareVideoToApp
import com.fedoratube.org.utils.youtubeWatchUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

private const val MaxShareTargets = 18

/** Popular share targets first, so the app row stays predictable across devices. */
private val PopularSharePackages =
    listOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.plus",
        "com.facebook.orca",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.instagram.android",
        "com.twitter.android",
        "com.x.android",
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "com.samsung.android.email.provider",
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.discord",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.linkedin.android",
        "com.google.android.apps.dynamite",
        "com.viber.voip",
        "org.thoughtcrime.securesms",
        "org.telegram.messenger.web",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
    )

data class VideoShareRequest(
    val videoId: String,
    val title: String,
    val isShort: Boolean,
)

/**
 * Holds the video waiting for the in-app share sheet. A root-level host draws the sheet, so every
 * share entry point (player row, quick actions sheet/menu) raises the same sheet without each one
 * having to own a dialog.
 */
object VideoShareController {
    private val _request = MutableStateFlow<VideoShareRequest?>(null)
    val request: StateFlow<VideoShareRequest?> = _request.asStateFlow()

    fun show(
        videoId: String,
        title: String,
        isShort: Boolean,
    ) {
        _request.value = VideoShareRequest(videoId, title, isShort)
    }

    fun dismiss() {
        _request.value = null
    }
}

/** Draws [VideoShareSheet] for the video [VideoShareController] was asked to share. */
@UnstableApi
@Composable
fun ShareVideoSheetHost() {
    val request by VideoShareController.request.collectAsStateWithLifecycle()
    val betaEnabled = isBetaProgramEnabled()
    val active = request
    if (active == null) return
    if (!betaEnabled) {
        LaunchedEffect(Unit) { VideoShareController.dismiss() }
        return
    }

    val context = LocalContext.current
    val linkOnly by rememberShareLinksWithoutText()
    val playerState by GlobalPlayerState.playerState.collectAsStateWithLifecycle()
    val timestampSeconds =
        remember(active, playerState.currentVideoId) {
            if (!active.isShort && playerState.currentVideoId == active.videoId) {
                (EnhancedPlayerManager.getInstance().getCurrentPosition() / 1000L).coerceAtLeast(0L)
            } else {
                null
            }
        }

    ShareVideoSheet(
        title = active.title,
        linkUrl = youtubeWatchUrl(active.videoId),
        timestampSeconds = timestampSeconds,
        onCopyLink = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("video_link", youtubeWatchUrl(active.videoId)))
            Toast.makeText(context, context.getString(R.string.link_copied), Toast.LENGTH_SHORT).show()
            VideoShareController.dismiss()
        },
        onShareWithTimestamp = { seconds ->
            VideoShareController.dismiss()
            shareVideo(context, active.videoId, active.title, linkOnly, active.isShort, seconds)
        },
        onShareViaApp = { packageName ->
            VideoShareController.dismiss()
            shareVideoToApp(context, packageName, active.videoId, active.title, linkOnly, active.isShort)
        },
        onMoreOptions = {
            VideoShareController.dismiss()
            context.startActivity(shareVideoIntent(context, active.videoId, active.title, linkOnly, active.isShort))
        },
        onDismiss = { VideoShareController.dismiss() },
    )
}

@Immutable
private data class ShareTarget(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

@Composable
private fun ShareVideoSheet(
    title: String,
    linkUrl: String,
    timestampSeconds: Long?,
    onCopyLink: () -> Unit,
    onShareWithTimestamp: (Long) -> Unit,
    onShareViaApp: (String) -> Unit,
    onMoreOptions: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var targets by remember { mutableStateOf<List<ShareTarget>>(emptyList()) }
    LaunchedEffect(Unit) {
        targets = withContext(Dispatchers.IO) { loadShareTargets(context) }
    }

    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceContainerHigh

    FlowCenteredPopupDialog(
        onDismissRequest = onDismiss,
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
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.share_sheet_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                        color = onSurface,
                    )
                    if (title.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                LiquidGlassCircleButton(
                    onClick = onDismiss,
                    size = 32.dp,
                    containerColor = cardColor,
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

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardColor,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ShareOptionRow(
                        icon = IosIcons.Link,
                        title = stringResource(R.string.share_copy_link),
                        supporting = linkUrl,
                        onClick = onCopyLink,
                    )
                    if (timestampSeconds != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                            thickness = 0.55.dp,
                            color = onSurface.copy(alpha = 0.10f),
                        )
                        ShareOptionRow(
                            icon = IosIcons.Clock,
                            title = stringResource(R.string.share_with_timestamp),
                            supporting = stringResource(R.string.share_with_timestamp_summary, formatTimestamp(timestampSeconds)),
                            onClick = { onShareWithTimestamp(timestampSeconds) },
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                        thickness = 0.55.dp,
                        color = onSurface.copy(alpha = 0.10f),
                    )
                    ShareOptionRow(
                        icon = IosIcons.Ellipsis,
                        title = stringResource(R.string.more_options),
                        onClick = onMoreOptions,
                    )
                }
            }

            if (targets.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.share_via_apps),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(targets, key = { it.packageName }) { target ->
                            ShareTargetItem(target = target, onClick = { onShareViaApp(target.packageName) })
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ShareOptionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    supporting: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.primaryContainer.copy(alpha = 0.55f),
            contentColor = colors.primary,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!supporting.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ShareTargetItem(
    target: ShareTarget,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .width(74.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = colors.surfaceContainerHighest,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val icon = target.icon
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = target.label,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape),
                    )
                } else {
                    Text(
                        text = target.label.take(1).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.primary,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = target.label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun loadShareTargets(context: Context): List<ShareTarget> {
    val pm = context.packageManager
    val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
        }
    val resolved =
        runCatching { pm.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY) }
            .getOrDefault(emptyList())
    val seen = mutableSetOf<String>()
    val targets = mutableListOf<ShareTarget>()
    for (info in resolved) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == context.packageName) continue
        if (!seen.add(pkg)) continue
        val label =
            runCatching { info.loadLabel(pm).toString() }
                .getOrDefault(pkg)
                .trim()
                .ifEmpty { pkg }
        val icon =
            runCatching {
                info.loadIcon(pm)
                    .toBitmap(96, 96, Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
            }.getOrNull()
        targets += ShareTarget(packageName = pkg, label = label, icon = icon)
    }
    return targets
        .sortedWith(
            compareBy<ShareTarget> { target ->
                val rank = PopularSharePackages.indexOf(target.packageName)
                if (rank >= 0) rank else PopularSharePackages.size
            }.thenBy { it.label.lowercase(Locale.getDefault()) },
        )
        .take(MaxShareTargets)
}

private fun formatTimestamp(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, secs)
    }
}
