package com.example.amlichwidget

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    private var isSyncingSwitches = false
    private var isPinDialogOpen = false

    private lateinit var tvStatusBadge: TextView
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

    private lateinit var swOnlyLunar: Switch
    private lateinit var swSolarDate: Switch
    private lateinit var swCanChi: Switch
    private lateinit var swHoliday: Switch
    private lateinit var swShadow: Switch

    private lateinit var btnPrimaryAction: Button

    private val pinReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            isPinDialogOpen = false
            updateActionButtonState()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        currentStyle = WidgetPrefs.load(this)

        // Header status & Preview views
        tvStatusBadge = findViewById(R.id.tv_status_badge)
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
        swOnlyLunar = findViewById(R.id.sw_only_lunar)
        swSolarDate = findViewById(R.id.sw_solar_date)
        swCanChi = findViewById(R.id.sw_canchi)
        swHoliday = findViewById(R.id.sw_holiday)
        swShadow = findViewById(R.id.sw_shadow)

        swOnlyLunar.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingSwitches) return@setOnCheckedChangeListener
            if (isChecked) {
                updateStyle(currentStyle.copy(showSolarDate = false, showCanChi = false))
            } else {
                updateStyle(currentStyle.copy(showSolarDate = true, showCanChi = true))
            }
        }

        swSolarDate.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingSwitches) return@setOnCheckedChangeListener
            updateStyle(currentStyle.copy(showSolarDate = isChecked))
        }

        swCanChi.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingSwitches) return@setOnCheckedChangeListener
            updateStyle(currentStyle.copy(showCanChi = isChecked))
        }

        swHoliday.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingSwitches) return@setOnCheckedChangeListener
            updateStyle(currentStyle.copy(showHoliday = isChecked))
        }

        swShadow.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingSwitches) return@setOnCheckedChangeListener
            updateStyle(currentStyle.copy(showShadow = isChecked))
        }

        // Primary Action Button: Add Widget (only once) OR Update Widget (if already active)
        btnPrimaryAction = findViewById(R.id.btn_pin_widget)
        btnPrimaryAction.setOnClickListener {
            if (hasActiveWidget()) {
                WidgetPrefs.save(this, currentStyle)
                refreshAllWidgets()
                LunarWidgetProvider.scheduleMidnightUpdate(this)
                updateActionButtonState()
                Toast.makeText(this, "Đã cập nhật Widget trên màn hình chính!", Toast.LENGTH_SHORT).show()
            } else {
                requestSingleWidgetPin()
            }
        }

        // Reset Button
        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            updateStyle(WidgetStyle())
            Toast.makeText(this, "Đã khôi phục giao diện mặc định", Toast.LENGTH_SHORT).show()
        }

        val filter = IntentFilter(LunarWidgetProvider.ACTION_UI_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(pinReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(pinReceiver, filter)
        }

        renderUI()
        updateActionButtonState()
        refreshAllWidgets()
        LunarWidgetProvider.scheduleMidnightUpdate(this)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(pinReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        isPinDialogOpen = false
        updateActionButtonState()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            isPinDialogOpen = false
            updateActionButtonState()
        }
    }

    private fun hasActiveWidget(): Boolean {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, LunarWidgetProvider::class.java))
        return ids.isNotEmpty()
    }

    private fun requestSingleWidgetPin() {
        if (hasActiveWidget()) {
            updateActionButtonState()
            refreshAllWidgets()
            return
        }
        if (isPinDialogOpen) return

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val myProvider = ComponentName(this, LunarWidgetProvider::class.java)

        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            isPinDialogOpen = true
            btnPrimaryAction.isEnabled = false
            btnPrimaryAction.text = "Đang thêm Widget..."

            val callbackIntent = Intent(this, LunarWidgetProvider::class.java).apply {
                action = LunarWidgetProvider.ACTION_WIDGET_PINNED
            }
            val successCallback = PendingIntent.getBroadcast(
                this,
                2001,
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)

            // Tự mở khóa lại nút sau 2 giây nếu người dùng bấm Hủy trên hộp thoại hệ thống
            Handler(Looper.getMainLooper()).postDelayed({
                isPinDialogOpen = false
                updateActionButtonState()
            }, 2000)
        } else {
            Toast.makeText(
                this,
                "Nhấn giữ màn hình chính > Tiện ích (Widgets) > Lịch Âm Trong Suốt",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun updateActionButtonState() {
        if (isPinDialogOpen) return
        btnPrimaryAction.isEnabled = true
        if (hasActiveWidget()) {
            btnPrimaryAction.text = "Cập nhật Widget"
            btnPrimaryAction.setBackgroundResource(R.drawable.bg_btn_update)
            tvStatusBadge.text = "● Đang bật trên màn hình"
            tvStatusBadge.setTextColor(Color.parseColor("#4ADE80"))
        } else {
            btnPrimaryAction.text = "Thêm Widget ra Màn hình chính"
            btnPrimaryAction.setBackgroundResource(R.drawable.bg_btn_primary)
            tvStatusBadge.text = "○ Chưa thêm ra màn hình"
            tvStatusBadge.setTextColor(Color.parseColor("#8E95A5"))
        }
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
        bgPills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.bgMode) }
        colorPills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.colorTheme) }
        alignPills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.alignment) }
        sizePills.forEachIndexed { i, tv -> stylePill(tv, i == currentStyle.textSize) }

        isSyncingSwitches = true
        swOnlyLunar.isChecked = currentStyle.isOnlyLunarDate
        swSolarDate.isChecked = currentStyle.showSolarDate
        swCanChi.isChecked = currentStyle.showCanChi
        swHoliday.isChecked = currentStyle.showHoliday
        swShadow.isChecked = currentStyle.showShadow
        isSyncingSwitches = false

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

        tvPreviewSolar.visibility = if (currentStyle.showSolarDate) View.VISIBLE else View.GONE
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
