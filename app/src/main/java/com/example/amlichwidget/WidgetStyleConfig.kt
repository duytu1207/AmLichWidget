package com.example.amlichwidget

import android.content.Context
import android.graphics.Color
import android.view.Gravity

data class WidgetStyle(
    val bgMode: Int = 0,          // 0: Trong suốt 100%, 1: Mờ tối 25%, 2: Mờ tối 55%, 3: Kính sáng 25%, 4: Kính sáng 60%
    val colorTheme: Int = 0,      // 0: Trắng & Vàng, 1: Trắng tối giản, 2: Đen & Đỏ son, 3: Xanh ngọc & Trắng
    val alignment: Int = 0,       // 0: Căn trái, 1: Căn giữa, 2: Căn phải
    val textSize: Int = 1,        // 0: Nhỏ gọn, 1: Tiêu chuẩn, 2: Lớn rõ nét
    val showShadow: Boolean = true,
    val showSolarDate: Boolean = true,
    val showCanChi: Boolean = true,
    val showHoliday: Boolean = true
) {
    val isOnlyLunarDate: Boolean
        get() = !showSolarDate && !showCanChi

    fun getBackgroundRes(): Int = when (bgMode) {
        1 -> R.drawable.bg_widget_frosted
        2 -> R.drawable.bg_widget_frosted_dark
        3 -> R.drawable.bg_widget_frosted_light
        4 -> R.drawable.bg_widget_frosted_light_strong
        else -> R.drawable.bg_widget_transparent
    }

    fun getColors(): Triple<Int, Int, Int> = when (colorTheme) {
        1 -> Triple(
            Color.parseColor("#D9FFFFFF"),
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#E0E0E0")
        )
        2 -> Triple(
            Color.parseColor("#CC1F1F1F"),
            Color.parseColor("#111111"),
            Color.parseColor("#B71C1C")
        )
        3 -> Triple(
            Color.parseColor("#E0F2F1"),
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#80CBC4")
        )
        else -> Triple(
            Color.parseColor("#E6FFFFFF"),
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#FFD54F")
        )
    }

    fun getHorizontalGravity(): Int = when (alignment) {
        1 -> Gravity.CENTER_HORIZONTAL
        2 -> Gravity.END
        else -> Gravity.START
    }

    fun getContainerGravity(): Int = when (alignment) {
        1 -> Gravity.CENTER
        2 -> Gravity.CENTER_VERTICAL or Gravity.END
        else -> Gravity.CENTER_VERTICAL or Gravity.START
    }

    fun getTextSizesSp(): Triple<Float, Float, Float> = when (textSize) {
        0 -> Triple(11f, 18f, 11f)
        2 -> Triple(15f, 26f, 15f)
        else -> Triple(13f, 22f, 13f)
    }
}

object WidgetPrefs {
    private const val PREFS_NAME = "lunar_prefs"

    fun load(context: Context): WidgetStyle {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetStyle(
            bgMode = p.getInt("bg_mode", 0),
            colorTheme = p.getInt("color_theme", 0),
            alignment = p.getInt("alignment", 0),
            textSize = p.getInt("text_size", 1),
            showShadow = p.getBoolean("show_shadow", true),
            showSolarDate = p.getBoolean("show_solar_date", true),
            showCanChi = p.getBoolean("show_canchi", true),
            showHoliday = p.getBoolean("show_holiday", true)
        )
    }

    fun save(context: Context, style: WidgetStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt("bg_mode", style.bgMode)
            .putInt("color_theme", style.colorTheme)
            .putInt("alignment", style.alignment)
            .putInt("text_size", style.textSize)
            .putBoolean("show_shadow", style.showShadow)
            .putBoolean("show_solar_date", style.showSolarDate)
            .putBoolean("show_canchi", style.showCanChi)
            .putBoolean("show_holiday", style.showHoliday)
            .apply()
    }
}
