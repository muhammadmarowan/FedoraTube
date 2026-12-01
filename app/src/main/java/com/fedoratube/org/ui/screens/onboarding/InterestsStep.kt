package com.fedoratube.org.ui.screens.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.data.recommendation.NeuroTopicCatalog
import com.fedoratube.org.data.recommendation.TopicCategory
import com.fedoratube.org.ui.components.topicCategoryNameRes
import kotlinx.coroutines.delay

private val SectionSpacing = 24.dp

/**
 * Clean YouTube-style topic picker: borderless tonal pills over pure dark background, plus an
 * understated (+) custom interest trigger right below the progress indicator.
 */
@Composable
internal fun InterestsStep(
    selectedTopics: Set<String>,
    customTopics: List<String>,
    onTopicToggle: (String) -> Unit,
    onAddCustomTopic: (String) -> Unit,
    header: LazyListScope.() -> Unit,
    revealed: Boolean,
    onRevealed: () -> Unit,
    contentPadding: PaddingValues,
) {
    val categories = NeuroTopicCatalog.TOPIC_CATEGORIES
    var visibleSections by remember { mutableIntStateOf(if (revealed) categories.size else 0) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        if (revealed) return@LaunchedEffect
        for (i in 1..categories.size) {
            delay(STAGGER_DELAY_MS)
            visibleSections = i
        }
        onRevealed()
    }

    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                bottom = 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        header()

        item(key = "add_custom_interest") {
            AddCustomInterestBar(
                customTopics = customTopics,
                selectedTopics = selectedTopics,
                onTopicToggle = onTopicToggle,
                onAddClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showAddDialog = true
                },
            )
        }

        itemsIndexed(categories, key = { _, category -> category.name }) { index, category ->
            AnimatedVisibility(
                visible = index < visibleSections,
                enter = fadeIn(effects) + slideInVertically(spatial) { it / 8 },
                modifier = Modifier.animateItem(),
            ) {
                NativeTopicCategorySection(
                    category = category,
                    selectedTopics = selectedTopics,
                    onTopicToggle = onTopicToggle,
                )
            }
        }
    }

    if (showAddDialog) {
        AddCustomInterestDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { topic ->
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onAddCustomTopic(topic)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomInterestBar(
    customTopics: List<String>,
    selectedTopics: Set<String>,
    onTopicToggle: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF161616))
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF282828)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.onboarding_add_interest_title),
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_add_interest_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.onboarding_add_interest_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8E8E93),
                )
            }
        }

        if (customTopics.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                customTopics.forEach { topic ->
                    NativeTopicPill(
                        label = topic,
                        selected = selectedTopics.contains(topic),
                        onClick = { onTopicToggle(topic) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomInterestDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val canSubmit = input.trim().isNotEmpty()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1F1F1F),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_add_interest_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )

                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 40) input = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.onboarding_add_interest_hint),
                            color = Color(0xFF8E8E93),
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color(0xFF3A3A3C),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White,
                            focusedContainerColor = Color(0xFF121212),
                            unfocusedContainerColor = Color(0xFF121212),
                        ),
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions =
                        KeyboardActions(
                            onDone = { if (canSubmit) onAdd(input) },
                        ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.cancel),
                            color = Color(0xFFAAAAAA),
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(if (canSubmit) Color.White else Color(0xFF2C2C2E))
                                .clickable(enabled = canSubmit) { onAdd(input) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_add_interest_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canSubmit) Color(0xFF0F0F0F) else Color(0xFF717171),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NativeTopicCategorySection(
    category: TopicCategory,
    selectedTopics: Set<String>,
    onTopicToggle: (String) -> Unit,
) {
    val selectedCount = category.topics.count(selectedTopics::contains)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(topicCategoryNameRes(category.name)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            if (selectedCount > 0) {
                Text(
                    text = "· $selectedCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF3EA6FF),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            category.topics.forEach { topic ->
                NativeTopicPill(
                    label = topic,
                    selected = selectedTopics.contains(topic),
                    onClick = { onTopicToggle(topic) },
                )
            }
        }
    }
}

@Composable
private fun NativeTopicPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "topicScale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFF212121),
        animationSpec = tween(durationMillis = 140),
        label = "topicBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF0F0F0F) else Color(0xFFF1F1F1),
        animationSpec = tween(durationMillis = 140),
        label = "topicText",
    )

    Row(
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(bgColor)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                )
                .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
        )
    }
}
