package com.example.amlichwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvPreviewSolar = findViewById<TextView>(R.id.tv_preview_solar)
        val tvPreviewLunar = findViewById<TextView>(R.id.tv_preview_lunar)
        val tvPreviewSub = findViewById<TextView>(R.id.tv_preview_sub)
        val rgOpacity = findViewById<RadioGroup>(R.id.rg_opacity)
        val btnPinWidget = findViewById<Button>(R.id.btn_pin_widget)

        val (solar, lunarMain, lunarSub) = LunarCalendar.getTodayInfo()
        tvPreviewSolar.text = solar
        tvPreviewLunar.text = lunarMain
        tvPreviewSub.text = lunarSub

        val prefs = getSharedPreferences("lunar_prefs", Context.MODE_PRIVATE)
        val currentMode = prefs.getInt("bg_mode", 0)
        rgOpacity.check(
            when (currentMode) {
                1 -> R.id.rb_frosted
                2 -> R.id.rb_frosted_dark
                else -> R.id.rb_transparent
            }
        )

        rgOpacity.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.rb_frosted -> 1
                R.id.rb_frosted_dark -> 2
                else -> 0
            }
            prefs.edit().putInt("bg_mode", mode).apply()
            refreshAllWidgets()
            Toast.makeText(this, "Đã cập nhật giao diện Widget", Toast.LENGTH_SHORT).show()
        }

        btnPinWidget.setOnClickListener {
            val appWidgetManager = AppWidgetManager.getInstance(this)
            val myProvider = ComponentName(this, LunarWidgetProvider::class.java)
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                appWidgetManager.requestPinAppWidget(myProvider, null, null)
            } else {
                Toast.makeText(
                    this,
                    "Hãy nhấn giữ màn hình chính > Tiện ích (Widgets) > Lịch Âm Trong Suốt",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        refreshAllWidgets()
    }

    private fun refreshAllWidgets() {
        val intent = Intent(this, LunarWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        sendBroadcast(intent)
    }
}
