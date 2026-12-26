package dev.shrekbytes.waqfah.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

// The adapter for the two system events that leave the monitor dead — a reboot
// and an update of Waqfah itself: hands them to the MonitorSupervisor, which owns the may-the-monitor-run rule — the service
// comes back only when Waqfah is toggled on AND the required permissions are
// present; otherwise the receiver logs why it stayed down. Without this
// receiver, detection silently stays off until the user happens to open
// Waqfah again.
// RECEIVE_BOOT_COMPLETED is a normal permission: no runtime prompt, no special
// Play declaration.
//
// Starting a foreground service from a BOOT_COMPLETED or MY_PACKAGE_REPLACED
// receiver is exempt from Android 12+ background-fgs-start restrictions.
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var supervisor: MonitorSupervisor

    override fun onReceive(context: Context, intent: Intent) {
        // Both follow the supervisor's one start-only rule, hence Reason.BOOT.
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        // goAsync + a one-shot scope: reading DataStore needs a suspend context,
        // but blocking onReceive with runBlocking risks an ANR on a slow disk.
        // The handler keeps a failing DataStore read a logged no-op instead of
        // a crash; the finally below still finishes goAsync either way.
        val pendingResult = goAsync()
        CoroutineScope(
            Dispatchers.IO + CoroutineExceptionHandler { _, throwable ->
                Log.e(TAG, "Restart sync failed", throwable)
            },
        ).launch {
            try {
                when (val outcome = supervisor.sync(MonitorSupervisor.Reason.BOOT)) {
                    is MonitorSupervisor.Outcome.Started ->
                        Log.i(TAG, "Rebooted or updated — restarting app monitor")
                    is MonitorSupervisor.Outcome.Stopped ->
                        Unit // BOOT never stops the monitor
                    is MonitorSupervisor.Outcome.KeptDown -> when (outcome.because) {
                        MonitorSupervisor.Outcome.BlockReason.MISSING_PERMISSIONS ->
                            Log.i(TAG, "Usage access or overlay missing — monitoring stays off until Waqfah is opened")
                        MonitorSupervisor.Outcome.BlockReason.TOGGLED_OFF ->
                            Log.i(TAG, "Waqfah is toggled off — monitor not restarted")
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
