package com.fedoratube.org.data.local

import com.fedoratube.org.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide mirror of the persisted Beta Program switch.
 *
 * The UI observes its own state through `LocalBetaProgramEnabled`, provided from DataStore at the
 * root of the app, while non-Compose code (the updater, background checks) reads [isEnabled].
 * Both flip as soon as the Settings toggle changes, so turning the program off reverts every beta
 * feature — and switches the updater back to the stable channel — immediately, with no restart.
 */
object BetaProgram {
    private val _enabled = MutableStateFlow(BuildConfig.IS_PRE_RELEASE)

    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    val isEnabled: Boolean
        get() = _enabled.value

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
    }
}
