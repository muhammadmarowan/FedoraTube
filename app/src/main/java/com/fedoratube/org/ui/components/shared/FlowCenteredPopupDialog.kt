package com.fedoratube.org.ui.components.shared

import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * YouTube-style bottom popup sheet docked smoothly at the bottom of the screen,
 * with rounded top corners, swipe-down-to-dismiss drag handle, transparent status bar,
 * and background extending behind the system navigation bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowCenteredPopupDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
    containerColor: Color = Color.Black,
    useLiquidGlass: Boolean = false,
    maxHeight: Dp? = null,
    maxWidth: Dp = 480.dp,
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val effectiveMaxHeight = maxHeight ?: (screenHeight * 0.70f).coerceAtLeast(200.dp)
    var isVisible by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    val density = LocalDensity.current
    var sheetHeightPx by remember { mutableFloatStateOf(1000f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val dismissAnimated: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                dragOffsetY.animateTo(
                    targetValue = sheetHeightPx + with(density) { 60.dp.toPx() },
                    animationSpec = tween(
                        durationMillis = 200,
                        easing = FastOutLinearInEasing,
                    ),
                )
                onDismissRequest()
            }
        }
    }

    BasicAlertDialog(
        onDismissRequest = dismissAnimated,
        modifier = modifier,
        properties = properties,
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            var parent: Any? = view.parent
            var dialogWindow: Window? = null
            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    dialogWindow = parent.window
                    break
                }
                parent = (parent as? View)?.parent
            }
            if (dialogWindow != null) {
                dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                val insetsController = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
                insetsController.isAppearanceLightStatusBars = false
                insetsController.isAppearanceLightNavigationBars = false
            }
            onDispose {}
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissAnimated,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(
                        durationMillis = 260,
                        easing = FastOutSlowInEasing,
                    ),
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(
                        durationMillis = 200,
                        easing = FastOutLinearInEasing,
                    ),
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
            ) {
                val isDarkGlass = LiquidGlassDefaults.isDarkSurface()
                val effectiveShape =
                    if (useLiquidGlass) {
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                    } else {
                        shape
                    }
                val effectiveColor =
                    if (useLiquidGlass) {
                        LiquidGlassDefaults.containerColor(isDark = isDarkGlass, darkAlpha = 0.90f, lightAlpha = 0.94f)
                    } else {
                        containerColor
                    }
                Surface(
                    modifier = Modifier
                        .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                sheetHeightPx = size.height.toFloat()
                            }
                        }
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .heightIn(max = effectiveMaxHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}, // Prevent dismiss when tapping inside sheet
                        ),
                    shape = effectiveShape,
                    color = effectiveColor,
                    border = if (useLiquidGlass) LiquidGlassDefaults.borderStroke(isDark = isDarkGlass, width = 0.85.dp) else null,
                    tonalElevation = 0.dp,
                    shadowElevation = if (useLiquidGlass) 22.dp else 16.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useLiquidGlass) {
                                    Modifier.background(LiquidGlassDefaults.sheenBrush(isDark = isDarkGlass))
                                } else {
                                    Modifier
                                },
                            )
                            .navigationBarsPadding()
                            .padding(bottom = 8.dp),
                    ) {
                        // Drag handle area with smooth interactive swipe-down-to-dismiss gesture
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(sheetHeightPx) {
                                    detectVerticalDragGestures(
                                        onDragStart = {},
                                        onDragEnd = {
                                            val currentOffset = dragOffsetY.value
                                            val threshold = (sheetHeightPx * 0.30f).coerceAtLeast(with(density) { 90.dp.toPx() })
                                            if (currentOffset > threshold) {
                                                dismissAnimated()
                                            } else {
                                                coroutineScope.launch {
                                                    dragOffsetY.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMedium,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            coroutineScope.launch {
                                                dragOffsetY.animateTo(0f)
                                            }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            if (dragAmount > 0 || dragOffsetY.value > 0) {
                                                change.consume()
                                                coroutineScope.launch {
                                                    dragOffsetY.snapTo((dragOffsetY.value + dragAmount).coerceAtLeast(0f))
                                                }
                                            }
                                        },
                                    )
                                }
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .background(Color.White.copy(alpha = 0.35f), CircleShape),
                            )
                        }
                        content()
                    }
                }
            }
        }
    }
}
