package pl.coddev.applu.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import pl.coddev.applu.R
import pl.coddev.applu.enums.WidgetActions
import pl.coddev.applu.utils.Log
import pl.coddev.applu.utils.Prefs

/**
 * Invisible activity that widget "run" buttons open directly.
 *
 * Since Android 14/15 a widget may no longer start an activity from its broadcast receiver
 * (background activity launch restrictions), so the click must open an activity. This one
 * starts the chosen app from the foreground, records it in the widget's "last apps" list
 * and finishes at once.
 */
class LaunchAppActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handle(intent)
        finish()
    }

    private fun handle(intent: Intent) {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val lastAppSlot = intent.getIntExtra(EXTRA_LAST_APP_SLOT, -1)
        val packageName = if (lastAppSlot > 0) {
            // resolve at click time from the list the widget currently displays
            Prefs.getLastApps(widgetId)?.split("|")?.getOrNull(lastAppSlot - 1)
        } else {
            intent.getStringExtra(EXTRA_PACKAGE)
        }
        if (packageName.isNullOrBlank()) return

        try {
            val launch = packageManager.getLaunchIntentForPackage(packageName) ?: run {
                Toast.makeText(this, R.string.cannot_run_app, Toast.LENGTH_LONG).show()
                return
            }
            launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(launch)
            Prefs.addToLastAppsSync(packageName, widgetId)
        } catch (e: Exception) {
            Log.d(TAG, e.message ?: e.toString())
            Toast.makeText(this, R.string.cannot_run_app, Toast.LENGTH_LONG).show()
            return
        }

        // last-app clicks refreshed the widget before; keep that behaviour
        if (lastAppSlot > 0) {
            intent.getStringExtra(EXTRA_PROVIDER)?.let { provider ->
                val refresh = Intent(WidgetActions.ADDED_OR_REMOVED_APP.name)
                    .setComponent(ComponentName(this, provider))
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                sendBroadcast(refresh)
            }
        }
    }

    companion object {
        private const val TAG = "LaunchAppActivity"
        private const val EXTRA_PACKAGE = "pl.coddev.applu.extra.PACKAGE"
        private const val EXTRA_LAST_APP_SLOT = "pl.coddev.applu.extra.LAST_APP_SLOT"
        private const val EXTRA_PROVIDER = "pl.coddev.applu.extra.PROVIDER"

        /** Intent that launches [packageName]. */
        fun forPackage(context: Context, widgetId: Int, packageName: String): Intent =
            base(context, widgetId).putExtra(EXTRA_PACKAGE, packageName)

        /** Intent that launches whatever app is in last-apps [slot] (1-based) when clicked. */
        fun forLastAppSlot(context: Context, widgetId: Int, slot: Int, provider: Class<*>): Intent =
            base(context, widgetId)
                .putExtra(EXTRA_LAST_APP_SLOT, slot)
                .putExtra(EXTRA_PROVIDER, provider.name)

        private fun base(context: Context, widgetId: Int): Intent =
            Intent(context, LaunchAppActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    }
}
