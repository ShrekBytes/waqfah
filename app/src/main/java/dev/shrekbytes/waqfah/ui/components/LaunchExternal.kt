package dev.shrekbytes.waqfah.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import dev.shrekbytes.waqfah.R

// GitHub/email/credit links all assume some app is registered to handle the
// intent (a browser, a mail client). That's not guaranteed on every device
// (no email app configured is common) — this is the one guarded path instead
// of repeating the same try/catch at every call site.
fun Context.launchExternal(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show()
    }
}

// The rate rows (Settings and About) hand the user to the app's Play listing:
// market:// opens the store app directly when one is installed and reads as
// the natural deep link; the web listing is the fallback when it isn't. The
// row that calls this is shown in the play flavour only — the F-Droid catalog
// has no ratings to give, and that build installs under a different package
// ID than the one Play rates, so showing it there would be nonsense.
fun Context.launchRateListing() {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri()))
    } catch (e: ActivityNotFoundException) {
        launchExternal(Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$packageName".toUri()))
    }
}
