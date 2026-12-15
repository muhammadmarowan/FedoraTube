package com.fedoratube.org.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.fedoratube.org.BuildConfig

/**
 * Runtime Beta Program switch for feature gating. Provided once at the root of the app from the
 * persisted preference; reading it inside any composable makes that UI follow the toggle live, so
 * turning the program off drops every beta feature back to its stable behaviour on the spot.
 */
val LocalBetaProgramEnabled = compositionLocalOf { BuildConfig.IS_PRE_RELEASE }

@Composable
fun isBetaProgramEnabled(): Boolean = LocalBetaProgramEnabled.current
