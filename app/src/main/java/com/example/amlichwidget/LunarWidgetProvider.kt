package com.example.amlichwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

class LunarWidgetProvider : AppWidgetProvider() {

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

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMidnightUpdate(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMidnightUpdate(context)
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LunarWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences("lunar_prefs", Context.MODE_PRIVATE)
            val bgMode = prefs.getString("bg_mode", "transparent") ?: "transparent"
            val colorMode = prefs.getString("color_mode", "white_gold") ?: "white_gold"
            val alignMode = prefs.getString("align_mode", "left") ?: "left"
            val sizeMode = prefs.getString("size_mode", "medium") ?: "medium"
            val onlyLunar = prefs.getBoolean("only_lunar", false)

            val views = RemoteViews(context.packageName, R.layout.widget_lunar)

            // 1. Nền widget bo góc
            val bgBitmap = createRoundedBackgroundBitmap(bgMode)
            if (bgBitmap != null) {
                views.setImageViewBitmap(R.id.ivWidgetBg, bgBitmap)
                views.setViewVisibility(R.id.ivWidgetBg, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.ivWidgetBg, View.GONE)
            }

            // 2. Bảng màu chữ
            val (solarColorHex, lunarColorHex) = when (colorMode) {
                "white_minimal" -> Pair("#E2E8F0", "#FFFFFF")
                "black_red" -> Pair("#1E293B", "#B91C1C")
                "teal_white" -> Pair("#5EEAD4", "#FFFFFF")
                else -> Pair("#CBD5E1", "#FACC15")
            }
            views.setTextColor(R.id.tvWidgetSolar, Color.parseColor(solarColorHex))
            views.setTextColor(R.id.tvWidgetLunar, Color.parseColor(lunarColorHex))

            // 3. Căn lề
            val gravity = when (alignMode) {
                "center" -> Gravity.CENTER_HORIZONTAL
                "right" -> Gravity.END
                else -> Gravity.START
            }
            views.setInt(R.id.widgetContentContainer, "setGravity", Gravity.CENTER_VERTICAL or gravity)
            views.setInt(R.id.tvWidgetSolar, "setGravity", gravity)
            views.setInt(R.id.tvWidgetLunar, "setGravity", gravity)

            // 4. Kích thước chữ
            val (solarSp, lunarSp) = when (sizeMode) {
                "small" -> Pair(11f, 19f)
                "large" -> Pair(15f, 27f)
                else -> Pair(13f, 23f)
            }
            views.setTextViewTextSize(R.id.tvWidgetSolar, TypedValue.COMPLEX_UNIT_SP, solarSp)
            views.setTextViewTextSize(R.id.tvWidgetLunar, TypedValue.COMPLEX_UNIT_SP, lunarSp)

            // 5. Dữ liệu ngày Dương & Âm lịch
            val cal = Calendar.getInstance()
            val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "Chủ Nhật"
                Calendar.MONDAY -> "Thứ Hai"
                Calendar.TUESDAY -> "Thứ Ba"
                Calendar.WEDNESDAY -> "Thứ Tư"
                Calendar.THURSDAY -> "Thứ Năm"
                Calendar.FRIDAY -> "Thứ Sáu"
                else -> "Thứ Bảy"
            }
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val m = cal.get(Calendar.MONTH) + 1
            val y = cal.get(Calendar.YEAR)

            views.setViewVisibility(
                R.id.tvWidgetSolar,
                if (onlyLunar) View.GONE else View.VISIBLE
            )
            views.setTextViewText(
                R.id.tvWidgetSolar,
                String.format(Locale.getDefault(), "%s, %02d/%02d/%04d", dayOfWeek, d, m, y)
            )

            val lunar = LunarCalendar.solarToLunar(d, m, y)
            val leapSuffix = if (lunar[3] == 1) " (Nhuận)" else ""
            views.setTextViewText(
                R.id.tvWidgetLunar,
                String.format(Locale.getDefault(), "%02d/%02d Âm lịch%s", lunar[0], lunar[1], leapSuffix)
            )

            // 6. Chạm vào widget mở trang cấu hình
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun createRoundedBackgroundBitmap(bgMode: String): Bitmap? {
            val fillColor = when (bgMode) {
                "dark_25" -> Color.argb(64, 15, 23, 42)
                "dark_55" -> Color.argb(140, 15, 23, 42)
                "light_25" -> Color.argb(64, 255, 255, 255)
                "light_60" -> Color.argb(153, 255, 255, 255)
                else -> return null
            }

            val width = 400
            val height = 160
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 32f, 32f, paint)
            return bitmap
        }

        fun scheduleMidnightUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MidnightUpdateReceiver::class.java).apply {
                action = MidnightUpdateReceiver.ACTION_MIDNIGHT_UPDATE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val midnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        midnight.timeInMillis,
                        pendingIntent
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        midnight.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        midnight.timeInMillis,
                        pendingIntent
                    )
                }
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, midnight.timeInMillis, pendingIntent)
            }
        }

        private fun cancelMidnightUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MidnightUpdateReceiver::class.java).apply {
                action = MidnightUpdateReceiver.ACTION_MIDNIGHT_UPDATE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }
}
