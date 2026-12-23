package com.supercalc.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.supercalc.app.MainActivity
import com.supercalc.app.R

class QuickLaunchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_launch)
            val targets = listOf(
                R.id.widget_btn_calc to "calculator",
                R.id.widget_btn_sci to "scientific",
                R.id.widget_btn_graph to "graphing",
                R.id.widget_btn_convert to "converters",
            )
            targets.forEachIndexed { idx, (viewId, route) ->
                val intent = Intent(context, MainActivity::class.java).apply {
                    putExtra("launch_route", route)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pi = PendingIntent.getActivity(
                    context,
                    widgetId * 10 + idx,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(viewId, pi)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
