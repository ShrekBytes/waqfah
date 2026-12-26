package dev.shrekbytes.waqfah

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.shrekbytes.waqfah.data.repository.SettingsRepository
import dev.shrekbytes.waqfah.detection.InterstitialSession
import dev.shrekbytes.waqfah.detection.ResumedActivityReader
import dev.shrekbytes.waqfah.ui.reading.ReadingScreen
import dev.shrekbytes.waqfah.ui.theme.AccentColor
import dev.shrekbytes.waqfah.ui.theme.AppTheme
import dev.shrekbytes.waqfah.ui.theme.WaqfahTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

// Launched by AppMonitorService as a brief interstitial before a monitored app
// opens. Background activity starts are normally blocked on Android 10+ but are
// exempted for apps holding SYSTEM_ALERT_WINDOW. excludeFromRecents + empty
// taskAffinity + noHistory (all manifest; the launch flags repeat only the
// recents exclusion) keep each trigger a fresh, short-lived instance that never clutters the system
// app-switcher.
//
// The window is translucent (see Theme.Waqfah.Trigger) with every window-level
// transition zeroed out — the interstitial fades itself in and out in Compose,
// crossfading over the monitored app beneath. Doing it in Compose keeps the
// effect identical on every OEM and immune to predictive-back/system
// animations. Dismissing it — via back or the open-app button — fades out,
// then finishes, revealing whatever screen of the monitored app is really
// paused directly beneath (main UI, share sheet, file viewer), like a normal
// back press. See ReadingScreen.
// AppCompatActivity so AppCompatDelegate's per-app locales apply here.
@AndroidEntryPoint
class TriggerActivity : AppCompatActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var resumedActivityReader: ResumedActivityReader

    // Set once dismissal starts, so repeated dismiss requests can't restart the
    // exit fade or schedule multiple finishes.
    private var closing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Zero every window-level transition on all supported APIs: the visual
        // entrance/exit lives entirely in Compose below.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }

        val triggeredPackage = intent?.getStringExtra(EXTRA_TRIGGERED_PACKAGE)
        if (triggeredPackage == null) {
            finish()
            return
        }

        setContent {
            var shown by remember { mutableStateOf(false) }
            var closingState by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            // Entrance: crossfade over the app while settling down from a slight
            // overscale — a calm "lands on the screen" feel instead of a pop.
            // Exit: quicker fade that lifts away again (the same scale term
            // reverses, so the card visibly recedes as it dissolves).
            val fade = animateFloatAsState(
                targetValue = if (closingState) 0f else if (shown) 1f else 0f,
                animationSpec = tween(
                    durationMillis = if (closingState) EXIT_FADE_MS else ENTER_FADE_MS,
                    easing = if (closingState) FastOutLinearInEasing else LinearOutSlowInEasing,
                ),
                label = "trigger_fade",
                finishedListener = { if (closingState && it == 0f) finish() },
            )
            LaunchedEffect(Unit) { shown = true }

            fun beginClose() {
                if (!closing) {
                    closing = true
                    closingState = true
                    // Safety net: the finishedListener above drives the real
                    // finish; this guarantees it even if animation is disabled
                    // (accessibility "remove animations", animator scale 0).
                    scope.launch {
                        delay(EXIT_FADE_MS + 100L)
                        finish()
                    }
                }
            }

            val prefs by settingsRepository.loadedPreferences.collectAsStateWithLifecycle()
            WaqfahTheme(
                theme = prefs?.theme ?: AppTheme.SYSTEM,
                accentColor = prefs?.accentColor ?: AccentColor.SAGE,
            ) {
                // Reading fade/scale inside the graphicsLayer lambda keeps every
                // frame a pure redraw+re-layer — no recomposition per frame.
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val progress = fade.value
                            alpha = progress
                            val scale = 1f + SETTLE_OVERSCALE * (1f - progress)
                            scaleX = scale
                            scaleY = scale
                        },
                ) {
                    ReadingScreen(
                        triggeredPackage = triggeredPackage,
                        onDismissRequest = ::beginClose,
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val triggeredPackage = intent?.getStringExtra(EXTRA_TRIGGERED_PACKAGE) ?: return

        // Screen-off also stops us without changing the foreground.
        val screenOn = (getSystemService(POWER_SERVICE) as PowerManager).isInteractive

        // If we lost visibility but the triggered app is still what's in the
        // foreground, it covered this interstitial mid-launch — the machine
        // decides whether the once-only re-assert may fire. The budget lives
        // in InterstitialSession, per trigger: this re-assert's own CLEAR_TOP
        // launch creates a fresh instance of THIS activity with no saved
        // state, so an instance-owned flag would be re-armed by the re-assert
        // itself.
        if (!InterstitialSession.shouldReassert(
                reassertUsed = InterstitialSession.reassertUsed,
                finishing = isFinishing,
                screenOn = screenOn,
                triggeredAppIsLatestForeground = { resumedActivityReader.isLatestForeground(triggeredPackage) },
            )
        ) {
            return
        }

        InterstitialSession.markReassertUsed()
        Log.d(TAG, "Monitored app covered the interstitial; re-asserting")
        startActivity(
            Intent(this, TriggerActivity::class.java).apply {
                putExtra(EXTRA_TRIGGERED_PACKAGE, triggeredPackage)
                addFlags(InterstitialSession.launchFlags(reassert = true))
            },
        )
    }

    // Fade-out is drawn by Compose; strip any residual window transition here
    // so nothing else animates on top of it (pre-34 path; 34+ was zeroed in
    // onCreate via the CLOSE override).
    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        private const val TAG = "TriggerActivity"
        const val EXTRA_TRIGGERED_PACKAGE = "dev.shrekbytes.waqfah.EXTRA_TRIGGERED_PACKAGE"
        private const val ENTER_FADE_MS = 360
        private const val EXIT_FADE_MS = 140

        // Entrance settles from this much larger down to rest (4% ≈ subtle
        // "lands on the screen"; anything past ~6% starts reading as a zoom).
        private const val SETTLE_OVERSCALE = 0.04f
    }
}
