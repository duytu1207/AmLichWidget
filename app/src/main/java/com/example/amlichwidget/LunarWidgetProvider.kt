package com.example.amlichwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class LunarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LunarWidgetProvider::class.java))
            onUpdate(context, manager, ids)
        }
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val (solarText, lunarMain, lunarSub) = LunarCalendar.getTodayInfo()
            val prefs = context.getSharedPreferences("lunar_prefs", Context.MODE_PRIVATE)
            val bgMode = prefs.getInt("bg_mode", 0) // 0: Trong suốt 100%, 1: Kính mờ 25%, 2: Kính mờ 50%

            val views = RemoteViews(context.packageName, R.layout.widget_lunar)
            views.setTextViewText(R.id.tv_solar_date, solarText)
            views.setTextViewText(R.id.tv_lunar_main, lunarMain)
            views.setTextViewText(R.id.tv_lunar_sub, lunarSub)

            val bgRes = when (bgMode) {
                1 -> R.drawable.bg_widget_frosted
                2 -> R.drawable.bg_widget_frosted_dark
                else -> R.drawable.bg_widget_transparent
            }
            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
