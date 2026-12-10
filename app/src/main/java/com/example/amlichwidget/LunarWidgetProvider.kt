package com.example.amlichwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar
import java.util.TimeZone

class LunarWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMidnightUpdate(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMidnightUpdate(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        scheduleMidnightUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == ACTION_MIDNIGHT_UPDATE ||
            action == ACTION_WIDGET_PINNED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LunarWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            } else {
                scheduleMidnightUpdate(context)
            }
            if (action == ACTION_WIDGET_PINNED) {
                context.sendBroadcast(
                    Intent(ACTION_UI_STATE_CHANGED).setPackage(context.packageName)
                )
            }
        }
    }

    companion object {
        const val ACTION_MIDNIGHT_UPDATE = "com.example.amlichwidget.ACTION_MIDNIGHT_UPDATE"
        const val ACTION_WIDGET_PINNED = "com.example.amlichwidget.ACTION_WIDGET_PINNED"
        const val ACTION_UI_STATE_CHANGED = "com.example.amlichwidget.ACTION_UI_STATE_CHANGED"
        private const val ALARM_REQUEST_CODE = 1001

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val style = WidgetPrefs.load(context)
            val (solarText, lunarMain, lunarSub) = LunarCalendar.getTodayInfo(style.showHoliday)

            val layoutId = if (style.showShadow) {
                R.layout.widget_lunar
            } else {
                R.layout.widget_lunar_noshadow
            }

            val views = RemoteViews(context.packageName, layoutId)
            views.setTextViewText(R.id.tv_solar_date, solarText)
            views.setTextViewText(R.id.tv_lunar_main, lunarMain)
            views.setTextViewText(R.id.tv_lunar_sub, lunarSub)

            // Nền widget
            views.setInt(R.id.widget_root, "setBackgroundResource", style.getBackgroundRes())

            // Màu chữ
            val (solarColor, lunarColor, subColor) = style.getColors()
            views.setTextColor(R.id.tv_solar_date, solarColor)
            views.setTextColor(R.id.tv_lunar_main, lunarColor)
            views.setTextColor(R.id.tv_lunar_sub, subColor)

            // Cỡ chữ
            val (solarSize, lunarSize, subSize) = style.getTextSizesSp()
            views.setTextViewTextSize(R.id.tv_solar_date, TypedValue.COMPLEX_UNIT_SP, solarSize)
            views.setTextViewTextSize(R.id.tv_lunar_main, TypedValue.COMPLEX_UNIT_SP, lunarSize)
            views.setTextViewTextSize(R.id.tv_lunar_sub, TypedValue.COMPLEX_UNIT_SP, subSize)

            // Căn lề
            val containerGravity = style.getContainerGravity()
            val textGravity = style.getHorizontalGravity()
            views.setInt(R.id.widget_root, "setGravity", containerGravity)
            views.setInt(R.id.tv_solar_date, "setGravity", textGravity)
            views.setInt(R.id.tv_lunar_main, "setGravity", textGravity)
            views.setInt(R.id.tv_lunar_sub, "setGravity", textGravity)

            // Ẩn/hiện dòng Thứ, Ngày dương lịch và dòng Can Chi
            views.setViewVisibility(
                R.id.tv_solar_date,
                if (style.showSolarDate) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.tv_lunar_sub,
                if (style.showCanChi) View.VISIBLE else View.GONE
            )

            // Chạm vào widget để mở bảng tùy chỉnh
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

        fun scheduleMidnightUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = getMidnightPendingIntent(context)

            val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+7")).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 1)
                set(Calendar.MILLISECOND, 0)
            }
            val triggerAtMillis = cal.timeInMillis

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC,
                            triggerAtMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC,
                            triggerAtMillis,
                            pendingIntent
                        )
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }

        private fun cancelMidnightUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(getMidnightPendingIntent(context))
        }

        private fun getMidnightPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, LunarWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_UPDATE
            }
            return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
