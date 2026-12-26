package dev.shrekbytes.waqfah.detection

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dev.shrekbytes.waqfah.BuildConfig
import dev.shrekbytes.waqfah.MainActivity
import dev.shrekbytes.waqfah.R
import dev.shrekbytes.waqfah.TriggerActivity
import dev.shrekbytes.waqfah.data.monitoredapp.MonitoredAppState
import dev.shrekbytes.waqfah.data.repository.PermissionsRepository
import dev.shrekbytes.waqfah.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Watches which app is in the foreground and launches TriggerActivity when a
// monitored app earns a reading pause. Runs as a specialUse foreground
// service. All the watching logic — the monitor gate, the poll windows, the
// permission heartbeat — lives in MonitorSession, which owns the rhythm of
// detection the same way TriggerDecision owns its rules. This service is the
// Android adapter for both: it wires the impure probes (resumed-activity
// queries, screen state, audio routing, PackageManager, preferences, the
// persisted trigger stamp), feeds the session, and acts on outcomes by
// launching the interstitial on a Trigger verdict and stopping itself when
// the session asks.
@AndroidEntryPoint
class AppMonitorService : Service() {

    @Inject lateinit var monitoredAppState: MonitoredAppState
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var permissionsRepository: PermissionsRepository
    @Inject lateinit var resumedActivityReader: ResumedActivityReader

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(
        serviceJob + Dispatchers.Default + CoroutineExceptionHandler { _, throwable ->
            Log.e(TAG, "Unhandled error in app monitor coroutine", throwable)
        },
    )

    // Latest monitored-apps snapshot, shared between the session's gate input
    // and TriggerDecision's isMonitored probe — one Room subscription for
    // both, so the trigger decision reads a warm snapshot instead of
    // re-querying Room once per foreground change.
    private val monitoredPackages by lazy {
        monitoredAppState.monitoredPackages
            .stateIn(serviceScope, SharingStarted.Eagerly, emptySet())
    }

    // Lazily-built cache of each package's alternate entry-point activities
    // (share sheets, file/link viewers). Queried once per package on first
    // encounter; the monitored set is small so no eviction is needed.
    private val indirectEntryClassCache = HashMap<String, Set<String>>()

    // No permission needed to read; MODE_IN_CALL/MODE_IN_COMMUNICATION/
    // MODE_RINGTONE is the general-purpose signal that catches calls from
    // apps the call-UI package/class heuristic doesn't know about.
    private val audioManager: AudioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }

    // The trigger decision and all of its rule state. The impure edges are
    // wired here: audio routing, the cached PackageManager probe, the
    // preference snapshot (read late, after the cheap rules have run), the
    // monitored-app membership snapshot and atomic trigger claim, the
    // interstitial's identity, and the two clocks.
    private val triggerDecision by lazy {
        TriggerDecision(
            isMonitored = { pkg -> pkg in monitoredPackages.value },
            callAudioActive = { audioManager.mode in CALL_AUDIO_MODES },
            indirectEntryClasses = { indirectEntryClasses(it) },
            prefs = {
                settingsRepository.preferences.first().let { TriggerPrefs(it.appActive, it.cooldownMinutes) }
            },
            monitoredMembership = { monitoredAppState.monitoredMembership(it) },
            claimTrigger = { membership, triggeredAt -> monitoredAppState.claimTrigger(membership, triggeredAt) },
            interstitialClassName = TriggerActivity::class.java.name,
            nowElapsed = SystemClock::elapsedRealtime,
            nowWall = System::currentTimeMillis,
        )
    }

    // The watching session. Its gate inputs come from the adapters below:
    // the appActive preference mapped to a plain boolean flow, the shared
    // monitored-package snapshot, and the screen-on state the receiver keeps
    // fresh. "Not yet loaded" maps to gate-closed — the same closed state the
    // cold flow's silent wait produced, and unreachable in practice since the
    // supervisor only starts this service after awaiting a loaded value.
    private val monitorSession by lazy {
        MonitorSession(
            appActive = settingsRepository.loadedPreferences
                .map { it?.appActive == true }
                .distinctUntilChanged(),
            monitoredApps = monitoredPackages,
            screenOn = screenOn,
            resumedActivities = resumedActivityReader::resumedActivities,
            hasPermissions = { permissionsRepository.hasRequiredPermissions() },
            decision = triggerDecision,
            onVerdict = ::handleVerdict,
            onStopRequested = {
                Log.d(TAG, "Usage access or overlay permission revoked — stopping")
                stopSelf()
            },
            nowElapsed = SystemClock::elapsedRealtime,
            nowWall = System::currentTimeMillis,
            scope = serviceScope,
        )
    }

    private val screenOn = MutableStateFlow(true)

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> screenOn.value = true
                Intent.ACTION_SCREEN_OFF -> screenOn.value = false
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // The receiver keeps this fresh from here on; read the real state once
        // so a service restart mid-screen-off doesn't poll for nothing.
        screenOn.value = (getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
        startInForeground()
        // The session loop's lifetime is owned by launchMonitorSession: its
        // death must never go unnoticed — an uncaught failure would leave
        // this a live foreground service with its "monitoring" notification
        // while detection is dead. A dead session stops the (honest) service
        // here; the supervisor's resume path may start it again.
        serviceScope.launchMonitorSession(
            session = monitorSession::run,
            onFailure = { t ->
                Log.e(TAG, "Monitor session died — stopping the service so the notification doesn't outlive detection", t)
                stopSelf()
            },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startInForeground() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.monitor_notification_channel), NotificationManager.IMPORTANCE_MIN),
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            // Flat white glyph — the adaptive mipmap renders as a grey blob in
            // the status bar.
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.monitor_notification_title))
            // Tapping the status-bar notification opens the app shell. The
            // intent is fully specified here, so the pending intent is
            // immutable (mandatory for targetSdk 31+); NEW_TASK is the flag
            // the service context needs, and it brings an existing app task
            // forward rather than stacking a second MainActivity. The reading
            // pause itself is never launched from here — TriggerActivity is
            // the service's own interstitial and stays reachable only through
            // a trigger. Opening the app has no effect on detection:
            // MainActivity's resume path may only start the monitor.
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Constant is compile-time inlined, so it's safe on API 28 despite
            // being added in Q; only the three-arg overload needs the guard.
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    // Adapter for the session's verdicts: launch the interstitial on a
    // Trigger, log the reasons that logged before the TriggerDecision
    // extraction — same-foreground, not-monitored, inactive, switch-back and
    // cooldown were always silent.
    private fun handleVerdict(verdict: Verdict, activity: ResumedActivity) {
        when (verdict) {
            is Verdict.Trigger -> {
                debugLog { "Triggering reading screen for ${verdict.packageName} (${activity.className})" }
                launchReadingScreen(verdict.packageName)
            }
            is Verdict.Ignore -> when (verdict.reason) {
                Reason.CALL -> debugLog { "Call detected (${activity.packageName}/${activity.className}) — suppressing detection" }
                Reason.INTERSTITIAL_RETURN -> debugLog { "Skipping ${activity.packageName} — resumed from Waqfah's interstitial" }
                Reason.CALL_GRACE -> debugLog { "Skipping ${activity.packageName} — within post-call grace window" }
                Reason.INDIRECT_ENTRY -> debugLog { "Skipping ${activity.className} for ${activity.packageName} — indirect entry" }
                Reason.TRIGGER_CLAIM_REJECTED -> debugLog { "Skipping ${activity.packageName} — monitored-app membership changed" }
                Reason.SAME_FOREGROUND, Reason.NOT_MONITORED, Reason.INACTIVE, Reason.SWITCH_BACK, Reason.COOLDOWN -> {}
            }
        }
    }

    // Verdict details name the user's apps, and logcat is adb-readable on any
    // device — the trail stays in debug builds only, matching the in-app
    // policy's "never records your app history" claim. Error-level logs stay
    // unguarded: they never carry package or class names. The lambda keeps
    // release builds from even building the strings.
    private fun debugLog(message: () -> String) {
        if (BuildConfig.DEBUG) Log.d(TAG, message())
    }

    private fun indirectEntryClasses(packageName: String): Set<String> =
        indirectEntryClassCache.getOrPut(packageName) {
            val packageManager = applicationContext.packageManager
            val probes = listOf(
                Intent(Intent.ACTION_SEND).setType("*/*"),
                Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*"),
                // File opens ("Open with …") resolve by MIME type.
                Intent(Intent.ACTION_VIEW).setTypeAndNormalize("*/*"),
                // Link grabs (1DM/ADM-style) resolve by scheme; content://
                // covers viewers registered for in-app file URIs.
                Intent(Intent.ACTION_VIEW, "https://probe.waqfah.local/link".toUri()),
                Intent(Intent.ACTION_VIEW, "content://probe.waqfah.local/file".toUri()),
            )
            val handlers = probes
                .flatMap { packageManager.queryIntentActivities(it, PackageManager.MATCH_DEFAULT_ONLY) }
                .filter { it.activityInfo.packageName == packageName }
                .map { it.activityInfo.declared() }
            // The launcher activity IS how a normal open happens — never
            // suppress it even if it also declares SEND/VIEW filters. INFO is
            // what getLaunchIntentForPackage (a store's "Open") tries first.
            val launchers = listOf(Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_INFO)
                .map { Intent(Intent.ACTION_MAIN).addCategory(it).setPackage(packageName) }
                .flatMap { packageManager.queryIntentActivities(it, 0) }
                .map { it.activityInfo.declared() }
            indirectEntryClassNames(handlers, launchers)
        }

    private fun ActivityInfo.declared() = DeclaredActivity(name, targetActivity)

    private fun launchReadingScreen(packageName: String) {
        // A new trigger gets a new once-only re-assert budget (InterstitialSession owns it).
        InterstitialSession.onTriggerLaunched()
        val intent = Intent(this, TriggerActivity::class.java).apply {
            putExtra(TriggerActivity.EXTRA_TRIGGERED_PACKAGE, packageName)
            // Background starts are allowed because Waqfah holds
            // SYSTEM_ALERT_WINDOW (see AndroidManifest); the flag set is
            // InterstitialSession's.
            addFlags(InterstitialSession.launchFlags(reassert = false))
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            // No package name here: release logcat must not name the user's
            // apps (see debugLog).
            Log.e(TAG, "Failed to launch TriggerActivity", e)
        }
    }

    companion object {
        private const val TAG = "AppMonitorService"
        private const val CHANNEL_ID = "app_monitor"
        private const val NOTIFICATION_ID = 1

        // Audio-routing modes that count as "a call owns the audio". Fed to
        // TriggerDecision through the callAudioActive probe.
        private val CALL_AUDIO_MODES = setOf(
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
            AudioManager.MODE_RINGTONE,
        )

        fun start(context: Context) {
            context.startForegroundService(Intent(context, AppMonitorService::class.java))
        }
    }
}
