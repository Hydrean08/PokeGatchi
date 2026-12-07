package com.tamapoke.mobile.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.tamapoke.mobile.MainActivity
import com.tamapoke.mobile.R

class TamaPokeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = WidgetStateStore.loadProjected(context)
        val icon = WidgetStateStore.loadIcon(context)
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, 4001, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (id in appWidgetIds) {
            val rv = RemoteViews(context.packageName, R.layout.widget_tamapoke)
            rv.setOnClickPendingIntent(R.id.widget_root, pi)
            if (icon != null) rv.setImageViewBitmap(R.id.widget_sprite, icon)
            else rv.setImageViewResource(R.id.widget_sprite, R.drawable.ic_launcher_foreground)

            val title = if (state.valid) "${state.name} Lv.${state.level}" else "PokeGatchi"
            rv.setTextViewText(R.id.widget_title, title)
            rv.setTextViewText(R.id.widget_status, state.statusText)
            rv.setProgressBar(R.id.widget_bar, 100, state.progress, false)
            if (state.stepsEnabled && state.stepsToday > 0) {
                rv.setViewVisibility(R.id.widget_steps, View.VISIBLE)
                rv.setTextViewText(R.id.widget_steps, "Steps today: ${state.stepsToday}")
            } else {
                rv.setViewVisibility(R.id.widget_steps, View.GONE)
            }
            manager.updateAppWidget(id, rv)
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val app = context.applicationContext
            val mgr = AppWidgetManager.getInstance(app) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(app, TamaPokeWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(app, TamaPokeWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            app.sendBroadcast(intent)
        }
    }
}
