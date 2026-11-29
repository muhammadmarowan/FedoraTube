package com.fedoratube.org.ui.components.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

internal const val MIN_PLAYBACK_SPEED = 0.25f
internal const val NORMAL_PLAYBACK_SPEED = 1.0f
internal const val MAX_SLIDER_PLAYBACK_SPEED = 3.0f
private const val PLAYBACK_SPEED_STEP = 0.05f

private val defaultPlaybackSpeeds =
    listOf(
        0.25f,
        0.5f,
        0.75f,
        1.0f,
        1.25f,
        1.5f,
        1.75f,
        2.0f,
        2.5f,
        3.0f,
    )

private val defaultSliderPresets = listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f)

internal fun playbackSpeedOptions(
    customSpeedsEnabled: Boolean,
    customSpeedPresetsRaw: String,
): List<Float> {
    if (!customSpeedsEnabled || customSpeedPresetsRaw.isBlank()) return defaultPlaybackSpeeds

    return customSpeedPresetsRaw
        .split(",")
        .mapNotNull { it.trim().toFloatOrNull() }
        .filter { it in MIN_PLAYBACK_SPEED..10.0f }
        .distinct()
        .sorted()
        .ifEmpty { defaultPlaybackSpeeds }
}

internal fun playbackSpeedSliderPresets(
    customSpeedsEnabled: Boolean,
    customSpeedPresetsRaw: String,
): List<Float> =
    if (customSpeedsEnabled) {
        playbackSpeedOptions(customSpeedsEnabled = true, customSpeedPresetsRaw)
            .filter { it <= MAX_SLIDER_PLAYBACK_SPEED }
    } else {
        defaultSliderPresets
    }

private fun sliderToSpeed(progress: Float): Float {
    val center = 0.5f
    return if (progress <= center) {
        val t = progress / center
        MIN_PLAYBACK_SPEED + t * t * (NORMAL_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED)
    } else {
        val t = (progress - center) / center
        NORMAL_PLAYBACK_SPEED + t * t * (MAX_SLIDER_PLAYBACK_SPEED - NORMAL_PLAYBACK_SPEED)
    }
}

private fun speedToSlider(speed: Float): Float {
    val clamped = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_SLIDER_PLAYBACK_SPEED)
    return if (clamped <= NORMAL_PLAYBACK_SPEED) {
        val t =
            sqrt(
                (clamped - MIN_PLAYBACK_SPEED) /
                    (NORMAL_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED),
            )
        t * 0.5f
    } else {
        val t =
            sqrt(
                (clamped - NORMAL_PLAYBACK_SPEED) /
                    (MAX_SLIDER_PLAYBACK_SPEED - NORMAL_PLAYBACK_SPEED),
            )
        0.5f + t * 0.5f
    }
}

private fun roundedPlaybackSpeed(progress: Float): Float =
    (round(sliderToSpeed(progress).toDouble() / PLAYBACK_SPEED_STEP) * PLAYBACK_SPEED_STEP)
        .toFloat()
        .coerceIn(MIN_PLAYBACK_SPEED, MAX_SLIDER_PLAYBACK_SPEED)

@Composable
internal fun MediaPlaybackSpeedSlider(
    currentSpeed: Float,
    quickPresets: List<Float>,
    onSpeedSelected: (Float) -> Unit,
    onSpeedSelectionFinished: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var sliderProgress by remember { mutableStateOf(speedToSlider(currentSpeed)) }
    var lastAppliedSpeed by remember { mutableFloatStateOf(currentSpeed) }
    val roundedSpeed = roundedPlaybackSpeed(sliderProgress)

    LaunchedEffect(currentSpeed) {
        if (abs(lastAppliedSpeed - currentSpeed) >= 0.001f) {
            lastAppliedSpeed = currentSpeed
            sliderProgress = speedToSlider(currentSpeed)
        }
    }

    fun selectSpeed(speed: Float) {
        val selectedSpeed = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_SLIDER_PLAYBACK_SPEED)
        sliderProgress = speedToSlider(selectedSpeed)
        if (abs(lastAppliedSpeed - selectedSpeed) >= 0.001f) {
            lastAppliedSpeed = selectedSpeed
            onSpeedSelected(selectedSpeed)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Modern YouTube-style centered speed readout
        Text(
            text = String.format(Locale.US, "%.2fx", roundedSpeed),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )

        Spacer(Modifier.height(18.dp))

        // Minus button, custom slider, and Plus button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2C))
                    .clickable {
                        val speed =
                            (roundedSpeed - PLAYBACK_SPEED_STEP)
                                .coerceAtLeast(MIN_PLAYBACK_SPEED)
                        selectSpeed(speed)
                        onSpeedSelectionFinished(speed)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.speed_slider_decrease),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }

            Slider(
                value = sliderProgress,
                onValueChange = { progress ->
                    sliderProgress = progress
                    val speed = roundedPlaybackSpeed(progress)
                    if (abs(lastAppliedSpeed - speed) >= 0.001f) {
                        lastAppliedSpeed = speed
                        onSpeedSelected(speed)
                    }
                },
                onValueChangeFinished = {
                    onSpeedSelectionFinished(lastAppliedSpeed)
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color(0xFF424242),
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            )

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2C))
                    .clickable {
                        val speed =
                            (roundedSpeed + PLAYBACK_SPEED_STEP)
                                .coerceAtMost(MAX_SLIDER_PLAYBACK_SPEED)
                        selectSpeed(speed)
                        onSpeedSelectionFinished(speed)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.speed_slider_increase),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Preset speed pills matching YouTube speed dialog exactly
        val presetsToDisplay = if (quickPresets.contains(1.0f)) quickPresets else listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            presetsToDisplay.forEach { preset ->
                val isSelected = abs(roundedSpeed - preset) < 0.01f
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (isSelected) Color(0xFF383838) else Color(0xFF242424))
                            .clickable {
                                selectSpeed(preset)
                                onSpeedSelectionFinished(preset)
                            }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (preset == 1.0f) "1.0" else if (preset % 1.0f == 0f) "${preset.toInt()}.0" else "$preset",
                            color = Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 15.sp,
                        )
                    }
                    if (preset == 1.0f) {
                        Text(
                            text = stringResource(R.string.normal),
                            color = Color.Gray,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
