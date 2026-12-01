package com.fedoratube.org.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.utils.RegionCatalog

/**
 * Clean native summary step before entering the feed: plain typography + a single borderless
 * settings-style summary group, without giant checkmarks or decorative SaaS badges.
 */
@Composable
internal fun ReadyStep(
    state: OnboardingUiState,
    artistCount: Int,
    trendingRegion: String,
    newVideoAlerts: Boolean,
    hero: HeroSlot,
    onEdit: (OnboardingStep) -> Unit,
    contentPadding: PaddingValues,
) {
    val topicSummary =
        if (state.topics.isEmpty()) {
            stringResource(R.string.onboarding_ready_skipped)
        } else {
            val preview = state.topics.take(3).joinToString(", ")
            if (state.topics.size > 3) {
                "$preview +${state.topics.size - 3}"
            } else {
                preview
            }
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .statusBarsPadding()
                    .padding(contentPadding)
                    .padding(top = 28.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_ready_title),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_ready_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFAAAAAA),
                    )
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF161616)),
                ) {
                    ReadySummaryRow(
                        icon = Icons.Outlined.Interests,
                        title = stringResource(R.string.onboarding_ready_summary_topics),
                        value = topicSummary,
                        trailingMeta =
                            if (state.topics.isNotEmpty()) {
                                pluralStringResource(R.plurals.onboarding_ready_interests, state.topics.size, state.topics.size)
                            } else {
                                null
                            },
                        onClick = { onEdit(OnboardingStep.INTERESTS) },
                    )

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = Color(0xFF262626),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    ReadySummaryRow(
                        icon = Icons.Outlined.Public,
                        title = stringResource(R.string.onboarding_ready_summary_region),
                        value = RegionCatalog.displayName(trendingRegion),
                        onClick = { onEdit(OnboardingStep.ALERTS) },
                    )

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = Color(0xFF262626),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    ReadySummaryRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = stringResource(R.string.onboarding_ready_summary_alerts),
                        value =
                            stringResource(
                                if (newVideoAlerts) {
                                    R.string.onboarding_ready_enabled
                                } else {
                                    R.string.onboarding_ready_disabled
                                },
                            ),
                        onClick = { onEdit(OnboardingStep.ALERTS) },
                    )
                }
            }

            Text(
                text = stringResource(R.string.onboarding_alerts_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF717171),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun ReadySummaryRow(
    icon: ImageVector,
    title: String,
    value: String,
    trailingMeta: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8E8E93),
                )
                if (trailingMeta != null) {
                    Text(
                        text = "• $trailingMeta",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF3EA6FF),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF717171),
        )
    }
}

@Composable
internal fun BookendLayout(
    contentPadding: PaddingValues,
    stage: @Composable () -> Unit,
    text: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(contentPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                stage()
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                text()
            }
        }
    }
}
