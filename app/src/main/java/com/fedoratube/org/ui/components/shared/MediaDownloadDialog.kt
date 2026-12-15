package com.fedoratube.org.ui.components.shared

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import coil3.compose.AsyncImage
import com.fedoratube.org.R
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.video.DownloadStreamPolicy
import com.fedoratube.org.player.state.SubtitleOption
import com.fedoratube.org.player.stream.VideoCodecUtils
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.isBetaProgramEnabled

/**
 * Clean, professional dark-surface video download quality selector sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDownloadDialog(
    streamSizes: Map<String, Long>,
    innerTubeVideoFormats: List<com.fedoratube.org.innertube.models.response.PlayerResponse.StreamingData.Format> = emptyList(),
    innerTubeAudioFormats: List<com.fedoratube.org.innertube.models.response.PlayerResponse.StreamingData.Format> = emptyList(),
    video: Video,
    subtitles: List<SubtitleOption> = emptyList(),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val audioLangPref =
        remember(context) {
            com.fedoratube.org.data.local
                .PlayerPreferences(context)
        }
    val preferredLang by audioLangPref.preferredAudioLanguage.collectAsState(initial = "")
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val cardBorder = BorderStroke(0.8.dp, onSurface.copy(alpha = 0.08f))

    val effectiveAudioForDownload =
        remember(innerTubeAudioFormats) { DownloadStreamPolicy.buildDownloadAudioFormats(innerTubeAudioFormats) }
    val distinctFormats =
        remember(innerTubeVideoFormats) { DownloadStreamPolicy.buildDownloadVideoFormats(innerTubeVideoFormats) }
    val hdrLabel = stringResource(R.string.download_quality_hdr)
    val betaEnabled = isBetaProgramEnabled()
    val startDownload: (com.fedoratube.org.innertube.models.response.PlayerResponse.StreamingData.Format) -> Unit = { format ->
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        onDismiss()
        val compatibleAudio =
            DownloadStreamPolicy.pickAacAudio(
                allAudio = effectiveAudioForDownload,
                preferredLang = preferredLang,
            )
        if (compatibleAudio == null) {
            Toast
                .makeText(
                    context,
                    context.getString(R.string.download_no_compatible_audio),
                    Toast.LENGTH_LONG,
                ).show()
        } else {
            DownloadLauncher.startVideoDownload(
                context,
                video,
                format,
                compatibleAudio,
            )
        }
    }

    FlowCenteredPopupDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.Black,
        useLiquidGlass = false,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (betaEnabled) 0.dp else 16.dp, vertical = 4.dp),
        ) {
            // Header Card with Video Thumbnail + Title + Close button
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardColor,
                border = cardBorder,
                tonalElevation = 0.dp,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(if (betaEnabled) Modifier.padding(horizontal = 16.dp) else Modifier),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = thumbnailUrlOrNull(video.thumbnailUrl),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .width(72.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.75.dp, onSurface.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.download_video),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                            color = onSurface,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier =
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IosIcons.Xmark,
                            contentDescription = stringResource(R.string.close),
                            tint = onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.select_quality).uppercase(),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = onSurfaceVariant,
                    ),
                modifier =
                    Modifier.padding(
                        start = if (betaEnabled) 20.dp else 6.dp,
                        end = if (betaEnabled) 20.dp else 6.dp,
                        top = 4.dp,
                        bottom = 4.dp,
                    ),
            )

            Spacer(Modifier.height(4.dp))

            if (distinctFormats.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardColor,
                    border = cardBorder,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(if (betaEnabled) Modifier.padding(horizontal = 16.dp) else Modifier),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.no_download_streams),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                onDismiss()
                                DownloadLauncher.startDefaultDownload(context, video)
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(IosIcons.ArrowDownCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ui_try_sabr_download), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (betaEnabled) {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(FlowSegmentedGap),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    itemsIndexed(distinctFormats) { streamIndex, format ->
                        val codecKey = DownloadStreamPolicy.videoCodecKey(format)
                        val qualityHeight = DownloadStreamPolicy.videoHeight(format)
                        val qualityLabel = DownloadStreamPolicy.videoQualityLabel(format, hdrLabel)
                        val sizeText =
                            approxDownloadSizeLabel(streamSizes[VideoCodecUtils.streamSizeKey(qualityHeight, codecKey)])
                        val resBadge =
                            when {
                                qualityHeight >= 2160 -> R.string.filter_4k
                                qualityHeight >= 1440 -> R.string.quality_badge_2k
                                qualityHeight >= 1080 -> R.string.filter_hd
                                else -> null
                            }

                        FlowNavRow(
                            title = qualityLabel,
                            supportingText = sizeText,
                            showChevron = false,
                            shape = flowRowGroupShape(streamIndex, distinctFormats.size),
                            onClick = { startDownload(format) },
                            trailingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (resBadge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accent.copy(alpha = 0.16f),
                                            contentColor = accent,
                                        ) {
                                            Text(
                                                text = stringResource(resBadge),
                                                style =
                                                    MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.ArrowDownCircle,
                                            contentDescription = stringResource(R.string.download),
                                            tint = accent,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardColor,
                    border = cardBorder,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                    ) {
                        itemsIndexed(distinctFormats) { streamIndex, format ->
                            val codecKey = DownloadStreamPolicy.videoCodecKey(format)
                            val qualityHeight = DownloadStreamPolicy.videoHeight(format)
                            val qualityLabel = DownloadStreamPolicy.videoQualityLabel(format, hdrLabel)
                            val sizeText =
                                approxDownloadSizeLabel(streamSizes[VideoCodecUtils.streamSizeKey(qualityHeight, codecKey)])

                            val resBadge =
                                when {
                                    qualityHeight >= 2160 -> R.string.filter_4k
                                    qualityHeight >= 1440 -> R.string.quality_badge_2k
                                    qualityHeight >= 1080 -> R.string.filter_hd
                                    else -> null
                                }

                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { startDownload(format) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = qualityLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp),
                                        color = onSurface,
                                    )
                                    if (sizeText != null) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = sizeText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant,
                                        )
                                    }
                                }

                                if (resBadge != null) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(accent.copy(alpha = 0.16f))
                                                .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = stringResource(resBadge),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                }

                                Box(
                                    modifier =
                                        Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = IosIcons.ArrowDownCircle,
                                        contentDescription = stringResource(R.string.download),
                                        tint = accent,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }

                            if (streamIndex < distinctFormats.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.6.dp,
                                    color = onSurface.copy(alpha = 0.08f),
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
