package com.example.amlichwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences("lunar_prefs", Context.MODE_PRIVATE) }

    private var wallpaperMode = "dark"       // dark | color | light
    private var bgMode = "transparent"       // transparent | dark_25 | dark_55 | light_25 | light_60
    private var colorMode = "white_gold"     // white_gold | white_minimal | black_red | teal_white
    private var alignMode = "left"           // left | center | right
    private var sizeMode = "medium"          // small | medium | large
    private var onlyLunar = false

    private lateinit var previewWallpaperContainer: FrameLayout
    private lateinit var previewWidgetCard: LinearLayout
    private lateinit var tvPreviewSolar: TextView
    private lateinit var tvPreviewLunar: TextView
    private lateinit var tvWidgetStatus: TextView
    private lateinit var btnCheckUpdate: Button
    private lateinit var switchOnlyLunar: Switch

    private lateinit var testButtons: Map<String, Button>
    private lateinit var bgButtons: Map<String, Button>
    private lateinit var colorButtons: Map<String, Button>
    private lateinit var alignButtons: Map<String, Button>
    private lateinit var sizeButtons: Map<String, Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Xử lý Edge-to-Edge an toàn, tránh tràn lên thanh trạng thái (Status Bar)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContentView(R.layout.activity_main)

        setupWindowInsets()
        bindViews()
        styleStaticContainers()
        loadSavedState()
        bindListeners()
        refreshAllUI()

        // Đảm bảo lịch cập nhật 00:00 luôn được kích hoạt
        LunarWidgetProvider.scheduleMidnightUpdate(this)

        // Tự động kiểm tra bản cập nhật mới từ GitHub Releases khi mở app
        AppUpdater.checkForUpdates(this, silent = true)
    }

    override fun onResume() {
        super.onResume()
        updateWidgetPinStatus()
    }

    private fun setupWindowInsets() {
        val headerContainer = findViewById<LinearLayout>(R.id.headerContainer)
        val bottomBar = findViewById<LinearLayout>(R.id.bottomBar)
        val rootLayout = findViewById<LinearLayout>(R.id.rootLayout)

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { _, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            headerContainer.setPadding(
                dp(16) + insets.left,
                dp(12) + insets.top,
                dp(16) + insets.right,
                dp(10)
            )
            bottomBar.setPadding(
                dp(16) + insets.left,
                dp(10),
                dp(16) + insets.right,
                dp(14) + insets.bottom
            )
            windowInsets
        }
    }

    private fun bindViews() {
        previewWallpaperContainer = findViewById(R.id.previewWallpaperContainer)
        previewWidgetCard = findViewById(R.id.previewWidgetCard)
        tvPreviewSolar = findViewById(R.id.tvPreviewSolar)
        tvPreviewLunar = findViewById(R.id.tvPreviewLunar)
        tvWidgetStatus = findViewById(R.id.tvWidgetStatus)
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate)
        switchOnlyLunar = findViewById(R.id.switchOnlyLunar)

        btnCheckUpdate.text = "Cập nhật v${BuildConfig.VERSION_NAME}"

        testButtons = mapOf(
            "dark" to findViewById(R.id.btnTestDark),
            "color" to findViewById(R.id.btnTestColor),
            "light" to findViewById(R.id.btnTestLight)
        )

        bgButtons = mapOf(
            "transparent" to findViewById(R.id.btnBgTransparent),
            "dark_25" to findViewById(R.id.btnBgDark25),
            "dark_55" to findViewById(R.id.btnBgDark55),
            "light_25" to findViewById(R.id.btnBgLight25),
            "light_60" to findViewById(R.id.btnBgLight60)
        )

        colorButtons = mapOf(
            "white_gold" to findViewById(R.id.btnColorWhiteGold),
            "white_minimal" to findViewById(R.id.btnColorWhiteMinimal),
            "black_red" to findViewById(R.id.btnColorBlackRed),
            "teal_white" to findViewById(R.id.btnColorTealWhite)
        )

        alignButtons = mapOf(
            "left" to findViewById(R.id.btnAlignLeft),
            "center" to findViewById(R.id.btnAlignCenter),
            "right" to findViewById(R.id.btnAlignRight)
        )

        sizeButtons = mapOf(
            "small" to findViewById(R.id.btnSizeSmall),
            "medium" to findViewById(R.id.btnSizeMedium),
            "large" to findViewById(R.id.btnSizeLarge)
        )
    }

    private fun styleStaticContainers() {
        val cardIds = listOf(
            R.id.cardBgMode,
            R.id.cardColorMode,
            R.id.cardLayoutMode,
            R.id.cardDisplayOption
        )
        for (id in cardIds) {
            findViewById<LinearLayout>(id).background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#1C1D21"))
                setStroke(dp(1), Color.parseColor("#2A2C32"))
            }
        }

        btnCheckUpdate.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor("#252830"))
            setStroke(dp(1), Color.parseColor("#3B82F6"))
        }

        findViewById<Button>(R.id.btnUpdateWidget).background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(Color.parseColor("#1E6B38"))
        }
    }

    private fun loadSavedState() {
        wallpaperMode = prefs.getString("wallpaper_mode", "dark") ?: "dark"
        bgMode = prefs.getString("bg_mode", "transparent") ?: "transparent"
        colorMode = prefs.getString("color_mode", "white_gold") ?: "white_gold"
        alignMode = prefs.getString("align_mode", "left") ?: "left"
        sizeMode = prefs.getString("size_mode", "medium") ?: "medium"
        onlyLunar = prefs.getBoolean("only_lunar", false)
        switchOnlyLunar.isChecked = onlyLunar
    }

    private fun bindListeners() {
        btnCheckUpdate.setOnClickListener {
            Toast.makeText(this, "Đang kiểm tra bản cập nhật mới...", Toast.LENGTH_SHORT).show()
            AppUpdater.checkForUpdates(this, silent = false)
        }

        // 1. Thử nền (đổi lớp hình nền giả lập của điện thoại phía sau widget)
        testButtons.forEach { (key, button) ->
            button.setOnClickListener {
                wallpaperMode = key
                prefs.edit().putString("wallpaper_mode", key).apply()
                refreshAllUI()
            }
        }

        // 2. Chế độ nền Widget
        bgButtons.forEach { (key, button) ->
            button.setOnClickListener {
                bgMode = key
                saveAndNotifyWidget()
                refreshAllUI()
            }
        }

        // 3. Bảng màu chữ
        colorButtons.forEach { (key, button) ->
            button.setOnClickListener {
                colorMode = key
                saveAndNotifyWidget()
                refreshAllUI()
            }
        }

        // 4. Căn lề
        alignButtons.forEach { (key, button) ->
            button.setOnClickListener {
                alignMode = key
                saveAndNotifyWidget()
                refreshAllUI()
            }
        }

        // 5. Kích thước chữ
        sizeButtons.forEach { (key, button) ->
            button.setOnClickListener {
                sizeMode = key
                saveAndNotifyWidget()
                refreshAllUI()
            }
        }

        // 6. Tùy chọn chỉ hiển thị dd/mm Âm lịch
        switchOnlyLunar.setOnCheckedChangeListener { _, isChecked ->
            onlyLunar = isChecked
            saveAndNotifyWidget()
            refreshAllUI()
        }

        // 7. Bấm trạng thái góc trên để ghim nhanh nếu chưa bật widget
        tvWidgetStatus.setOnClickListener {
            requestPinWidgetIfSupported()
        }

        // 8. Nút Cập nhật Widget thủ công
        findViewById<Button>(R.id.btnUpdateWidget).setOnClickListener {
            saveAndNotifyWidget()
            Toast.makeText(this, "Đã lưu và cập nhật Widget!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshAllUI() {
        updateButtonGroupStyles(testButtons, wallpaperMode)
        updateButtonGroupStyles(bgButtons, bgMode)
        updateButtonGroupStyles(colorButtons, colorMode)
        updateButtonGroupStyles(alignButtons, alignMode)
        updateButtonGroupStyles(sizeButtons, sizeMode)

        applyWallpaperPreview()
        updateWidgetPreview()
        updateWidgetPinStatus()
    }

    private fun updateButtonGroupStyles(group: Map<String, Button>, selectedKey: String) {
        group.forEach { (key, button) ->
            val isSelected = key == selectedKey
            button.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                if (isSelected) {
                    setColor(Color.parseColor("#7F1D1D"))
                    setStroke(dp(1) + 1, Color.parseColor("#EAB308"))
                } else {
                    setColor(Color.parseColor("#282A30"))
                    setStroke(dp(1), Color.parseColor("#383B42"))
                }
            }
            button.setTextColor(
                if (isSelected) Color.parseColor("#FFFFFF") else Color.parseColor("#CBD5E1")
            )
        }
    }

    private fun applyWallpaperPreview() {
        val gradientColors = when (wallpaperMode) {
            "color" -> intArrayOf(
                Color.parseColor("#312E81"),
                Color.parseColor("#BE185D"),
                Color.parseColor("#D97706")
            )
            "light" -> intArrayOf(
                Color.parseColor("#BAE6FD"),
                Color.parseColor("#F8FAFC"),
                Color.parseColor("#FEF3C7")
            )
            else -> intArrayOf(
                Color.parseColor("#0B1120"),
                Color.parseColor("#1E293B")
            )
        }

        val borderColor = if (wallpaperMode == "light") "#94A3B8" else "#3B82F6"

        previewWallpaperContainer.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            gradientColors
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), Color.parseColor(borderColor))
        }
    }

    private fun updateWidgetPreview() {
        val widgetBgColor = when (bgMode) {
            "dark_25" -> Color.argb(64, 15, 23, 42)
            "dark_55" -> Color.argb(140, 15, 23, 42)
            "light_25" -> Color.argb(64, 255, 255, 255)
            "light_60" -> Color.argb(153, 255, 255, 255)
            else -> Color.TRANSPARENT
        }

        val guideStrokeColor = if (wallpaperMode == "light" || bgMode.startsWith("light")) {
            Color.argb(55, 15, 23, 42)
        } else {
            Color.argb(55, 255, 255, 255)
        }

        previewWidgetCard.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(widgetBgColor)
            setStroke(dp(1), guideStrokeColor)
        }

        val (solarColor, lunarColor) = when (colorMode) {
            "white_minimal" -> Pair("#E2E8F0", "#FFFFFF")
            "black_red" -> Pair("#1E293B", "#B91C1C")
            "teal_white" -> Pair("#5EEAD4", "#FFFFFF")
            else -> Pair("#CBD5E1", "#FACC15")
        }
        tvPreviewSolar.setTextColor(Color.parseColor(solarColor))
        tvPreviewLunar.setTextColor(Color.parseColor(lunarColor))

        val horizontalGravity = when (alignMode) {
            "center" -> Gravity.CENTER_HORIZONTAL
            "right" -> Gravity.END
            else -> Gravity.START
        }
        previewWidgetCard.gravity = Gravity.CENTER_VERTICAL or horizontalGravity
        tvPreviewSolar.gravity = horizontalGravity
        tvPreviewLunar.gravity = horizontalGravity

        val (solarSp, lunarSp) = when (sizeMode) {
            "small" -> Pair(12f, 21f)
            "large" -> Pair(16f, 30f)
            else -> Pair(14f, 26f)
        }
        tvPreviewSolar.setTextSize(TypedValue.COMPLEX_UNIT_SP, solarSp)
        tvPreviewLunar.setTextSize(TypedValue.COMPLEX_UNIT_SP, lunarSp)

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

        tvPreviewSolar.visibility = if (onlyLunar) View.GONE else View.VISIBLE
        tvPreviewSolar.text = String.format(Locale.getDefault(), "%s, %02d/%02d/%04d", dayOfWeek, d, m, y)

        val lunar = LunarCalendar.solarToLunar(d, m, y)
        val leapSuffix = if (lunar[3] == 1) " (Nhuận)" else ""
        tvPreviewLunar.text = String.format(Locale.getDefault(), "%02d/%02d Âm lịch%s", lunar[0], lunar[1], leapSuffix)
    }

    private fun saveAndNotifyWidget() {
        prefs.edit()
            .putString("bg_mode", bgMode)
            .putString("color_mode", colorMode)
            .putString("align_mode", alignMode)
            .putString("size_mode", sizeMode)
            .putBoolean("only_lunar", onlyLunar)
            .apply()

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val widgetComponent = ComponentName(this, LunarWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(widgetComponent)

        val intent = Intent(this, LunarWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
        }
        sendBroadcast(intent)
    }

    private fun updateWidgetPinStatus() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val ids = appWidgetManager.getAppWidgetIds(ComponentName(this, LunarWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            tvWidgetStatus.text = "• Đang bật trên màn hình"
            tvWidgetStatus.setTextColor(Color.parseColor("#4ADE80"))
        } else {
            tvWidgetStatus.text = "+ Chạm để ghim Widget"
            tvWidgetStatus.setTextColor(Color.parseColor("#FACC15"))
        }
    }

    private fun requestPinWidgetIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appWidgetManager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, LunarWidgetProvider::class.java)
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                appWidgetManager.requestPinAppWidget(provider, null, null)
            }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
