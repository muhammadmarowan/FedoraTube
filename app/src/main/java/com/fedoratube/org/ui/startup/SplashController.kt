package com.fedoratube.org.ui.startup

import android.app.Activity
import android.os.Build
import android.os.SystemClock
import androidx.core.splashscreen.SplashScreen

private const val MAX_HOLD_MS = 2_500L

/**
 * The platform splash, held until the first frame of the Compose [SplashOverlay] is on screen, so
 * the system icon hands over to the identical overlay badge with no blank frame between them.
 * [MAX_HOLD_MS] caps the hold so a stalled start can never keep the app hidden.
 */
class SplashController(
    private val activity: Activity,
) {
    /** Set once the first real destination (or the crash screen) is ready, so the overlay may fade. */
    @Volatile
    var contentReady: Boolean = false

    @Volatile
    private var overlayDrawn: Boolean = false

    private val startedAt = SystemClock.uptimeMillis()

    fun install(splash: SplashScreen) {
        splash.setKeepOnScreenCondition {
            !overlayDrawn && SystemClock.uptimeMillis() - startedAt < MAX_HOLD_MS
        }
    }

    /** Releases the platform splash once the Compose splash overlay has committed a frame. */
    fun onOverlayDrawn() {
        overlayDrawn = true
    }

    /** Opens the next launch on [tone] with the art of [iconSuffix]; Android 13 and later only. */
    fun rememberTheme(
        tone: SplashTone,
        iconSuffix: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.splashScreen.setSplashScreenTheme(splashThemeFor(iconSuffix, tone))
        }
    }
}
