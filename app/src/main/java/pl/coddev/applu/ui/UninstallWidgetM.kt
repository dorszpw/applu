package pl.coddev.applu.ui

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import pl.coddev.applu.R
import pl.coddev.applu.enums.WidgetActions
import pl.coddev.applu.utils.Prefs

/**
 * Created by dorszpw on 23/07/15.
 */
abstract class UninstallWidgetM : UninstallWidget() {
    abstract override fun getRemoteViews(context: Context): RemoteViews
    override fun setupLastAppsButtons(widgetId: Int, views: RemoteViews, context: Context, ids: IntArray) {
        val lastAppsSyncString = Prefs.getLastAppsSync(widgetId)
        val lastAppsSync = lastAppsSyncString!!.split("\\|".toRegex())
        for (slot in 1..8) {
            val buttonId = context.resources.getIdentifier("lastApp$slot", "id", context.packageName)
            if (buttonId == 0) continue
            views.setOnClickPendingIntent(buttonId,
                    buildActivityPendingIntent(context, widgetId, REQUEST_LAST_APP_BASE + slot,
                            LaunchAppActivity.forLastAppSlot(context, widgetId, slot, this.javaClass)))
        }
        var hideLabel = false
        for (i in 0 until Prefs.LAST_APPS_MAX_SIZE) {
            val id = context.resources.getIdentifier("lastApp" + (i + 1), "id", context.packageName)
            if (i < lastAppsSync.size && lastAppsSync[i].isNotBlank()) {
                hideLabel = true
                val iconBitmap = Cache.instance?.getBitmapFromMemCache(lastAppsSync[i], pm)
                views.setImageViewBitmap(id, iconBitmap)
            } else {
                views.setImageViewBitmap(id, null)
            }
        }
        if (hideLabel) views.setViewVisibility(R.id.lastAppsLabel, View.GONE)
        Prefs.setLastApps(lastAppsSyncString, widgetId)
    }

    override fun setupRemoveAllButton(views: RemoteViews, context: Context, ids: IntArray) {
        views.setOnClickPendingIntent(R.id.clearAllButton, buildPendingIntent(context, WidgetActions.BUTTON_CLEAR_ALL.name, ids))
    }

    companion object {
        private const val TAG = "UninstallWidgetM"
    }
}