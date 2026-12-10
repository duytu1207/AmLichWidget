package com.example.amlichwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var currentStyle: WidgetStyle

    private lateinit var previewStage: FrameLayout
    private lateinit var previewWidgetBox: LinearLayout
    private lateinit var tvPreviewSolar: TextView
    private lateinit var tvPreviewLunar: TextView
    private lateinit var tvPreviewSub: TextView

    private lateinit var wallPills: List<TextView>
    private lateinit var bgPills: List<TextView>
    private lateinit var colorPills: List<TextView>
    private lateinit var alignPills: List<TextView>
    private lateinit var sizePills: List<TextView>

    private lateinit var swShadow: Switch
    private lateinit var swCanChi: Switch
    private lateinit var swHoliday: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        currentStyle = WidgetPrefs.load(this)

        // Bind Preview views
        previewStage = findViewById(R.id.preview_stage)
        previewWidgetBox = findViewById(R.id.preview_widget_box)
        tvPreviewSolar = findViewById(R.id.tv_preview_solar)
        tvPreviewLunar = findViewById(R.id.tv_preview_lunar)
        tvPreviewSub = findViewById(R.id.tv_preview_sub)

        // Wallpaper test pills
        wallPills = listOf(
            findViewById(R.id.wall_dark),
            findViewById(R.id.wall_gradient),
            findViewById(R.id.wall_light)
        )
        wallPills.forEachIndexed { index, pill ->
            pill.setOnClickListener { applyPreviewWallpaper(index) }
        }
        applyPreviewWallpaper(0)

        // Background mode pills
        bgPills = listOf(
            findViewById(R.id.bg_0),
            findViewById(R.id.bg_1),
            findViewById(R.id.bg_2),
            findViewById(R.id.bg_3),
            findViewById(R.id.bg_4)
        )
        bgPills.forEachIndexed { index, pill ->
            pill.setOnClickListener {
                updateStyle(currentStyle.copy(bgMode = index))
            }
        }

        // Color theme pills
        colorPills = listOf(
            findViewById(R.id.color_0),
            findViewById(R.id.color_1),
            findViewById(R.id.color_2),
            findViewById(R.id.color_3)
        )
        colorPills.forEachIndexed { index, pill ->
            pill.setOnClickListener {
                updateStyle(currentStyle.copy(colorTheme = index))
            }
        }

        // Alignment pills
        alignPills = listOf(
            findViewById(R.id.align_0),
            findViewById(R.id.align_1),
            findViewById(R.id.align_2)
        )
        alignPills.forEachIndexed { index, pill ->
            pill.setOnClickListener {
                updateStyle(currentStyle.copy(alignment = index))
            }
        }

        // Font size pills
        sizePills = listOf(
            findViewById(R.id.size_0),
            findViewById(R.id.size_1),
            findViewById(R.id.size_2)
        )
        sizePills.forEachIndexed { index, pill ->
            pill.setOnClickListener {
                updateStyle(currentStyle.copy(textSize = index))
            }
        }

        // Switches
        swShadow = findViewById(R.id.sw_shadow)
        swCanChi = findViewById(R.id.sw_canchi)
        swHoliday = findViewById(R.id.sw_holiday)

        swShadow.setOnCheckedChangeListener { _, isChecked ->
            if (currentStyle.showShadow != isChecked) {
                updateStyle(currentStyle.copy(showShadow = isChecked))
            }
        }
        swCanChi.setOnCheckedChangeListener { _, isChecked ->
            if (currentStyle.showCanChi != isChecked) {
                updateStyle(currentStyle.copy(showCanChi = isChecked))
            }
        }
        swHoliday.setOnCheckedChangeListener { _, isChecked ->
            if (currentStyle.showHoliday != isChecked) {
                updateStyle(currentStyle.copy(showHoliday = isChecked))
            }
        }

        // Pin Widget Button
        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            val appWidgetManager = AppWidgetManager.getInstance(this)
            val myProvider = ComponentName(this, LunarWidgetProvider::class.java)
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                appWidgetManager.requestPinAppWidget(myProvider, null, null)
            } else {
                Toast.makeText(
                    this,
                    "Nhấn giữ màn hình chính > Tiện ích (Widgets) > Lịch Âm Trong Suốt",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        // Reset Button
        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            updateStyle(WidgetStyle())
            Toast.makeText(this, "Đã khôi phục giao diện mặc định", Toast.LENGTH_SHORT).show()
        }

        renderUI()
        refreshAllWidgets()
        LunarWidgetProvider.scheduleMidnightUpdate(this)
    }

    private fun updateStyle(newStyle: WidgetStyle) {
        currentStyle = newStyle
        WidgetPrefs.save(this, newStyle)
        renderUI()
        refreshAllWidgets()
    }

    private fun applyPreviewWallpaper(mode: Int) {
        wallPills.forEachIndexed { i, tv -> stylePill(tv, i == mode) }
        when (mode) {
            1 -> previewStage.setBackgroundResource(R.drawable.bg_preview_gradient)
            2 -> previewStage.setBackgroundResource(R.drawable.bg_preview_light)
            else -> previewStage.setBackgroundResource(R.drawable.bg_preview_dark)
        }
    }

    private fun renderUI() {
        // Highlight active pills
        bgPills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.bgMode) }
        colorPills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.colorTheme) }
        alignPills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.alignment) }
        sizePills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.textSize) }

        swShadow.isChecked = currentStyle.showShadow
        swCanChi.isChecked = currentStyle.showCanChi
        swHoliday.isChecked = currentStyle.showHoliday

        // Render live preview widget
        val (solarText, lunarMain, lunarSub) = LunarCalendar.getTodayInfo(currentStyle.showHoliday)
        tvPreviewSolar.text = solarText
        tvPreviewLunar.text = lunarMain
        tvPreviewSub.text = lunarSub

        previewWidgetBox.setBackgroundResource(currentStyle.getBackgroundRes())

        val (solarColor, lunarColor, subColor) = currentStyle.getColors()
        tvPreviewSolar.setTextColor(solarColor)
        tvPreviewLunar.setTextColor(lunarColor)
        tvPreviewSub.setTextColor(subColor)

        val (solarSize, lunarSize, subSize) = currentStyle.getTextSizesSp()
        tvPreviewSolar.setTextSize(TypedValue.COMPLEX_UNIT_SP, solarSize)
        tvPreviewLunar.setTextSize(TypedValue.COMPLEX_UNIT_SP, lunarSize)
        tvPreviewSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, subSize)

        val containerGravity = currentStyle.getContainerGravity()
        val textGravity = currentStyle.getHorizontalGravity()
        previewWidgetBox.gravity = containerGravity
        tvPreviewSolar.gravity = textGravity
        tvPreviewLunar.gravity = textGravity
        tvPreviewSub.gravity = textGravity

        if (currentStyle.showShadow) {
            tvPreviewSolar.setShadowLayer(4f, 1f, 1f, Color.parseColor("#CC000000"))
            tvPreviewLunar.setShadowLayer(5f, 1f, 2f, Color.parseColor("#CC000000"))
            tvPreviewSub.setShadowLayer(4f, 1f, 1f, Color.parseColor("#CC000000"))
        } else {
            tvPreviewSolar.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            tvPreviewLunar.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            tvPreviewSub.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        }

        tvPreviewSub.visibility = if (currentStyle.showCanChi) View.VISIBLE else View.GONE
    }

    private fun stylePill(tv: TextView, selected: Boolean) {
        if (selected) {
            tv.setBackgroundResource(R.drawable.bg_pill_selected)
            tv.setTextColor(Color.parseColor("#FFFFFF"))
        } else {
            tv.setBackgroundResource(R.drawable.bg_pill_normal)
            tv.setTextColor(Color.parseColor("#B0B0B0"))
        }
    }

    private fun refreshAllWidgets() {
        val intent = Intent(this, LunarWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        sendBroadcast(intent)
    }
}
