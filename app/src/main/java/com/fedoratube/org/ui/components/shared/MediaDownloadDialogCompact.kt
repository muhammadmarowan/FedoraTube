package com.fedoratube.org.ui.components.shared

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import coil3.compose.AsyncImage
import com.fedoratube.org.R
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.local.VideoCodec
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.video.DownloadStreamPolicy
import com.fedoratube.org.innertube.models.response.PlayerResponse
import com.fedoratube.org.player.EnhancedPlayerManager
import com.fedoratube.org.player.state.SubtitleOption
import com.fedoratube.org.player.stream.VideoCodecUtils
import com.fedoratube.org.ui.components.icons.IosIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val MIN_THREADS = 1
private const val MAX_THREADS = 8
private val downloadPrefsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private const val UNRANKED_CODEC = 99

/**
 * Professional iOS-style Liquid Glass compact download quality sheet with visual quality pills,
 * codec selector chips, sleek thread stepper, and glossy capsule Download CTA.
 */
@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MediaDownloadDialogCompact(
    streamSizes: Map<String, Long>,
    innerTubeVideoFormats: List<PlayerResponse.StreamingData.Format> = emptyList(),
    innerTubeAudioFormats: List<PlayerResponse.StreamingData.Format> = emptyList(),
    video: Video,
    currentPlayingHeight: Int = 0,
    subtitles: List<SubtitleOption> = emptyList(),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val separatorDot = stringResource(R.string.list_separator_dot)
    val prefs = remember(context) { PlayerPreferences(context) }
    val preferredLang by prefs.preferredAudioLanguage.collectAsState(initial = "")
    val defaultThreads by prefs.downloadThreads.collectAsState(initial = 3)
    val lastHeight by prefs.lastDownloadHeight.collectAsState(initial = null)
    val lastCodec by prefs.lastDownloadCodec.collectAsState(initial = null)
    val defaultDownloadCodec by prefs.defaultDownloadCodec.collectAsState(initial = VideoCodec.AUTO)
    val preferredDownloadCodecKey = defaultDownloadCodec.takeIf { it != VideoCodec.AUTO }?.codecKey

    val currentPlayingCodec =
        remember {
            EnhancedPlayerManager
                .getInstance()
                .getPlayer()
                ?.videoFormat
                ?.sampleMimeType
                ?.let { VideoCodecUtils.codecKeyFromMimeType(it) }
        }

    val videoStreams =
        remember(innerTubeVideoFormats) { DownloadStreamPolicy.buildDownloadVideoFormats(innerTubeVideoFormats) }
    val audioStreams =
        remember(innerTubeAudioFormats) { DownloadStreamPolicy.buildDownloadAudioFormats(innerTubeAudioFormats) }
    val heights =
        remember(videoStreams) {
            videoStreams.map(DownloadStreamPolicy::videoHeight).distinct().sortedDescending()
        }

    val hasVideo = videoStreams.isNotEmpty()

    var title by remember(video.id) { mutableStateOf(video.title) }
    var threads by remember(defaultThreads) { mutableStateOf(defaultThreads.coerceIn(MIN_THREADS, MAX_THREADS)) }

    var selectedHeight by remember(heights, lastHeight) {
        mutableStateOf(
            heights.firstOrNull { it == lastHeight }
                ?: heights.firstOrNull { it == currentPlayingHeight }
                ?: heights.firstOrNull() ?: 0,
        )
    }
    val codecsForHeight =
        videoStreams
            .filter { DownloadStreamPolicy.videoHeight(it) == selectedHeight }
            .map(DownloadStreamPolicy::videoCodecKey)
            .distinct()
            .sortedBy { DownloadStreamPolicy.DOWNLOAD_CODEC_PRIORITY[it] ?: UNRANKED_CODEC }
    var selectedCodec by remember(selectedHeight, lastCodec, preferredDownloadCodecKey) {
        mutableStateOf(
            codecsForHeight.firstOrNull { it == preferredDownloadCodecKey }
                ?: codecsForHeight.firstOrNull { it == lastCodec }
                ?: codecsForHeight.firstOrNull { it == currentPlayingCodec }
                ?: codecsForHeight.firstOrNull() ?: "",
        )
    }

    val selectedSizeText = approxDownloadSizeLabel(streamSizes[VideoCodecUtils.streamSizeKey(selectedHeight, selectedCodec)])

    fun confirmDownload() {
        val finalTitle = title.trim().ifBlank { video.title }
        val taggedVideo = video.copy(title = finalTitle)

        val stream =
            videoStreams.firstOrNull {
                DownloadStreamPolicy.videoHeight(it) == selectedHeight &&
                    DownloadStreamPolicy.videoCodecKey(it) == selectedCodec
            } ?: return
        val audio = DownloadStreamPolicy.pickAacAudio(audioStreams, preferredLang)
        if (audio == null) {
            Toast.makeText(context, context.getString(R.string.download_no_compatible_audio), Toast.LENGTH_LONG).show()
            return
        }
        DownloadLauncher.startVideoDownload(context, taggedVideo, stream, audio, threads)
        downloadPrefsScope.launch {
            prefs.setLastDownloadVideoChoice(selectedHeight, selectedCodec)
            prefs.setDownloadThreads(threads)
        }
        onDismiss()
    }

    val isDark = LiquidGlassDefaults.isDarkSurface()
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    FlowCenteredPopupDialog(
        onDismissRequest = onDismiss,
        useLiquidGlass = true,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            // Header with thumbnail preview + close glass circle
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = thumbnailUrlOrNull(video.thumbnailUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .width(64.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.75.dp, onSurface.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.download_video),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                        color = onSurface,
                    )
                    Text(
                        text = listOfNotNull(if (hasVideo) "${selectedHeight}p" else null, selectedSizeText).joinToString(separatorDot)
                            .ifBlank { video.channelName },
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                LiquidGlassCircleButton(
                    onClick = onDismiss,
                    size = 32.dp,
                    containerColor = LiquidGlassDefaults.cardColor(isDark),
                    border = LiquidGlassDefaults.borderStroke(isDark, width = 0.75.dp),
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

            Spacer(Modifier.height(12.dp))

            // iOS Rounded Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.download_title_label)) },
                leadingIcon = { Icon(IosIcons.Pencil, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = onSurface.copy(alpha = 0.16f),
                        focusedContainerColor = LiquidGlassDefaults.cardColor(isDark),
                        unfocusedContainerColor = LiquidGlassDefaults.cardColor(isDark),
                    ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(14.dp))

            if (hasVideo) {
                // Grouped iOS Glass Card for Quality, Format, and Threads
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = LiquidGlassDefaults.cardColor(isDark),
                    border = LiquidGlassDefaults.borderStroke(isDark, width = 0.8.dp),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Quality Pill Selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.quality),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selectedSizeText != null) {
                                    Text(
                                        text = selectedSizeText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                heights.forEach { h ->
                                    val selected = h == selectedHeight
                                    val badge =
                                        when {
                                            h >= 2160 -> "4K"
                                            h >= 1440 -> "2K"
                                            h >= 1080 -> "HD"
                                            else -> null
                                        }
                                    Box(
                                        modifier =
                                            Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) accent else onSurface.copy(alpha = 0.08f))
                                                .border(
                                                    width = 0.8.dp,
                                                    color = if (selected) accent else onSurface.copy(alpha = 0.14f),
                                                    shape = CircleShape,
                                                )
                                                .clickable {
                                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                    selectedHeight = h
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = "${h}p",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else onSurface,
                                            )
                                            if (badge != null) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f) else accent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (codecsForHeight.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.55.dp,
                                color = onSurface.copy(alpha = 0.10f),
                            )

                            // Format / Codec Pill Selector
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.download_format_label),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    codecsForHeight.forEach { codec ->
                                        val selected = codec == selectedCodec
                                        Box(
                                            modifier =
                                                Modifier
                                                    .clip(CircleShape)
                                                    .background(if (selected) accent.copy(alpha = 0.20f) else onSurface.copy(alpha = 0.06f))
                                                    .border(
                                                        width = 0.8.dp,
                                                        color = if (selected) accent.copy(alpha = 0.55f) else onSurface.copy(alpha = 0.12f),
                                                        shape = CircleShape,
                                                    )
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                        selectedCodec = codec
                                                    }
                                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                                        ) {
                                            Text(
                                                text = codecOptionLabel(codec, separatorDot),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) accent else onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.55.dp,
                            color = onSurface.copy(alpha = 0.10f),
                        )

                        // Sleek iOS Thread Stepper Row
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.download_threads_label),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            val currentThreads = threads.coerceIn(MIN_THREADS, MAX_THREADS)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LiquidGlassCircleButton(
                                    onClick = {
                                        haptics.performHapticFeedback(
                                            if (currentThreads > MIN_THREADS) HapticFeedbackType.SegmentTick else HapticFeedbackType.Reject,
                                        )
                                        threads = (currentThreads - 1).coerceAtLeast(MIN_THREADS)
                                    },
                                    enabled = currentThreads > MIN_THREADS,
                                    size = 32.dp,
                                    containerColor = onSurface.copy(alpha = 0.09f),
                                    border = LiquidGlassDefaults.borderStroke(isDark, width = 0.75.dp),
                                    rippleColor = onSurface,
                                ) {
                                    Text(
                                        text = "−",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (currentThreads > MIN_THREADS) onSurface else onSurfaceVariant.copy(alpha = 0.4f),
                                    )
                                }
                                Text(
                                    text = currentThreads.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = onSurface,
                                )
                                LiquidGlassCircleButton(
                                    onClick = {
                                        haptics.performHapticFeedback(
                                            if (currentThreads < MAX_THREADS) HapticFeedbackType.SegmentTick else HapticFeedbackType.Reject,
                                        )
                                        threads = (currentThreads + 1).coerceAtMost(MAX_THREADS)
                                    },
                                    enabled = currentThreads < MAX_THREADS,
                                    size = 32.dp,
                                    containerColor = onSurface.copy(alpha = 0.09f),
                                    border = LiquidGlassDefaults.borderStroke(isDark, width = 0.75.dp),
                                    rippleColor = onSurface,
                                ) {
                                    Icon(
                                        imageVector = IosIcons.Plus,
                                        contentDescription = stringResource(R.string.download_threads_increase),
                                        tint = if (currentThreads < MAX_THREADS) onSurface else onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.no_download_streams),
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Primary Glossy iOS Download CTA
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    confirmDownload()
                },
                enabled = hasVideo && selectedCodec.isNotEmpty(),
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(
                    imageVector = IosIcons.ArrowDownCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text =
                        if (selectedSizeText != null) {
                            "${stringResource(R.string.download)} • $selectedSizeText"
                        } else {
                            stringResource(R.string.download)
                        },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
