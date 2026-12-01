@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.fedoratube.org.ui.screens.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.ui.components.layout.LocalFlowBottomInsets
import com.fedoratube.org.ui.components.shared.FlowActionButton
import com.fedoratube.org.ui.components.shared.drawSegmentedProgress

/** Draws the current step's hero at the given size; the screen builds it so it can be shared between steps. */
internal typealias HeroSlot = @Composable (size: Dp) -> Unit

internal val TopBarHeight = 56.dp
private val TopBarStartPadding = 20.dp
private val TopBarEndPadding = 12.dp
private val ProgressHeight = 4.dp
private val BarSpacing = 12.dp
private val BottomBarHorizontalPadding = 20.dp
private val HeaderBottomPadding = 8.dp
private val SidePanePadding = 40.dp
private val SidePaneSpacing = 18.dp
private const val CURRENT_SEGMENT_WEIGHT = 2.4f

@Composable
internal fun OnboardingTopBar(
    step: OnboardingStep,
    showSkip: Boolean,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .height(TopBarHeight)
                .padding(start = TopBarStartPadding, end = TopBarEndPadding),
        horizontalArrangement = Arrangement.spacedBy(BarSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!step.showsProgress) return@Row
        StepProgress(step, Modifier.weight(1f))
        if (showSkip) {
            TextButton(onClick = onSkip) {
                Text(
                    text = stringResource(R.string.onboarding_btn_skip),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StepProgress(
    step: OnboardingStep,
    modifier: Modifier,
) {
    val steps = OnboardingStep.progressSteps
    val current = steps.indexOf(step)
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val weights =
        steps.indices.map { index ->
            animateFloatAsState(
                if (index == current) CURRENT_SEGMENT_WEIGHT else 1f,
                spec,
                label = "segment",
            )
        }
    val label = stringResource(R.string.onboarding_progress, current + 1, steps.size)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(ProgressHeight)
                .semantics { contentDescription = label }
                .drawSegmentedProgress(
                    count = steps.size,
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    weight = { weights[it].value },
                ) { index -> if (index <= current) 1f else 0f },
        )
        Text(
            text = "${current + 1} / ${steps.size}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun OnboardingBottomBar(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.step == OnboardingStep.WELCOME) {
        Row(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(bottom = LocalFlowBottomInsets.current.contentBottom)
                    .padding(horizontal = BottomBarHorizontalPadding, vertical = 16.dp),
        ) {
            FlowActionButton(
                stringResource(R.string.onboarding_get_started),
                onNext,
                Modifier.fillMaxWidth(),
                trailing = Icons.AutoMirrored.Outlined.ArrowForward,
            )
        }
        return
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0D)),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = LocalFlowBottomInsets.current.contentBottom)
                    .padding(horizontal = BottomBarHorizontalPadding, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            val backPressed by backInteraction.collectIsPressedAsState()
            val backScale by animateFloatAsState(
                targetValue = if (backPressed) 0.93f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "backBtnScale",
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF17171B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier =
                    Modifier
                        .size(width = 52.dp, height = 48.dp)
                        .graphicsLayer {
                            scaleX = backScale
                            scaleY = backScale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = backInteraction,
                            indication = ripple(bounded = true, color = Color.White),
                            onClick = onBack,
                        ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.onboarding_btn_back),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            when {
                state.step == OnboardingStep.READY -> {
                    ModernCtaPillButton(
                        text = stringResource(R.string.onboarding_start_watching),
                        enabled = true,
                        leadingIcon = Icons.Rounded.PlayArrow,
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                    )
                }

                state.step == OnboardingStep.INTERESTS && !state.canAdvance -> {
                    ModernCtaPillButton(
                        text = pluralStringResource(R.plurals.onboarding_pick_more, state.topicsLeft, state.topicsLeft),
                        enabled = false,
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                    )
                }

                state.step == OnboardingStep.ALERTS && !state.canAdvance -> {
                    ModernCtaPillButton(
                        text = stringResource(R.string.onboarding_select_region_continue),
                        enabled = false,
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                    )
                }

                else -> {
                    ModernCtaPillButton(
                        text = stringResource(R.string.onboarding_btn_continue),
                        enabled = true,
                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernCtaPillButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "ctaScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (enabled) Color.White else Color(0xFF151519),
        animationSpec = tween(durationMillis = 180),
        label = "ctaContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) Color(0xFF0A0A0D) else Color(0xFF7D7D87),
        animationSpec = tween(durationMillis = 180),
        label = "ctaContentColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (enabled) Color.White else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(durationMillis = 180),
        label = "ctaBorderColor",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier =
            modifier
                .height(48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = ripple(bounded = true, color = Color.Black),
                    onClick = onClick,
                ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Clean typography header block with NO left-side icon box. */
internal fun LazyListScope.stepHeader(
    hero: HeroSlot,
    title: String,
    subtitle: String,
    topicsCount: Int? = null,
) {
    item(key = "header") {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = HeaderBottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 27.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (topicsCount != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TopicsProgressBar(count = topicsCount)
            }
        }
    }
}

@Composable
private fun TopicsProgressBar(count: Int) {
    val isReady = count >= MIN_TOPICS
    val progress by animateFloatAsState(
        targetValue = (count.toFloat() / MIN_TOPICS).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 240),
        label = "topicsProgress",
    )
    val accent = MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        targetValue = if (isReady) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(durationMillis = 200),
        label = "topicsBorder",
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141418),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.onboarding_topics_progress_template, count, MIN_TOPICS),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isReady) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isReady) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.onboarding_topics_ready_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = if (isReady) accent else Color.White,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
        }
    }
}

internal data class StepCopy(
    val title: String,
    val subtitle: String,
)

@Composable
internal fun stepCopy(
    state: OnboardingUiState,
    step: OnboardingStep,
): StepCopy =
    when (step) {
        OnboardingStep.INTERESTS -> {
            StepCopy(
                stringResource(R.string.onboarding_interests_title),
                if (state.topicsLeft > 0) {
                    stringResource(R.string.onboarding_interests_hint, MIN_TOPICS, state.topicsLeft)
                } else {
                    stringResource(R.string.onboarding_interests_ready)
                },
            )
        }

        OnboardingStep.ALERTS -> {
            StepCopy(stringResource(R.string.onboarding_alerts_title), stringResource(R.string.onboarding_alerts_subtitle))
        }

        OnboardingStep.WELCOME, OnboardingStep.READY -> {
            StepCopy("", "")
        }
    }

/** The start pane of the two-pane layout: clean title and subtitle. */
@Composable
internal fun StepSidePane(
    hero: HeroSlot,
    copy: StepCopy,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(SidePanePadding),
        verticalArrangement = Arrangement.spacedBy(SidePaneSpacing),
    ) {
        Text(
            text = copy.title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = copy.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
