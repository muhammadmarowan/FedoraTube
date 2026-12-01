package com.fedoratube.org.ui.screens.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.utils.RegionCatalog

@OptIn(ExperimentalLayoutApi::class)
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
    val accent = MaterialTheme.colorScheme.primary

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(contentPadding)
                    .padding(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                hero(HeroReady)

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.onboarding_ready_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.onboarding_ready_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF141416),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            ) {
                Column {
                    // Row 1: Topics / Interests
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(OnboardingStep.INTERESTS) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        SummaryCardRowHeader(
                            icon = Icons.Outlined.Interests,
                            title = stringResource(R.string.onboarding_ready_summary_topics),
                            value =
                                if (state.topics.isEmpty()) {
                                    stringResource(R.string.onboarding_ready_skipped)
                                } else {
                                    pluralStringResource(R.plurals.onboarding_ready_interests, state.topics.size, state.topics.size)
                                },
                            accentColor = accent,
                        )
                        if (state.topics.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                state.topics.take(6).forEach { topic ->
                                    Box(
                                        modifier =
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF202025))
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = topic,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                        )
                                    }
                                }
                                if (state.topics.size > 6) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(accent.copy(alpha = 0.16f))
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "+${state.topics.size - 6}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accent,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))

                    // Row 2: Selected Content Region
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(OnboardingStep.ALERTS) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        SummaryCardRowHeader(
                            icon = Icons.Outlined.Public,
                            title = stringResource(R.string.onboarding_ready_summary_region),
                            value = "${RegionCatalog.displayName(trendingRegion)} ($trendingRegion)",
                            accentColor = accent,
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))

                    // Row 3: Video Alerts Status
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(OnboardingStep.ALERTS) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        SummaryCardRowHeader(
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
                            accentColor = if (newVideoAlerts) Color(0xFF5CE08B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.onboarding_alerts_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SummaryCardRowHeader(
    icon: ImageVector,
    title: String,
    value: String,
    accentColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF212126)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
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
