package com.waleed.animeglass

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ResolveInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LauncherActivity : Activity() {

    private data class Palette(
        val name: String,
        val background: Int,
        val surface: Int,
        val surfaceRaised: Int,
        val accent: Int,
        val text: Int,
        val muted: Int
    )

    companion object {
        private const val REQUEST_WALLPAPER = 110
        private const val REQUEST_APP_ICON = 111
        private const val REQUEST_THEME_FILE = 112
        private const val PREFS = "animeglass_preferences"
        private const val PREF_THEME = "theme_id"
        private const val PREF_WALLPAPER = "wallpaper_uri"
    }

    private lateinit var prefs: SharedPreferences
    private var activeTab = "home"
    private var pendingIconPackage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) updateSystemBars()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun palette(): Palette {
        return when (prefs.getString(PREF_THEME, "koi")) {
            "sakura" -> Palette(
                "Sakura Night",
                Color.rgb(25, 15, 31),
                Color.rgb(48, 29, 53),
                Color.rgb(67, 39, 70),
                Color.rgb(255, 164, 208),
                Color.rgb(255, 245, 251),
                Color.rgb(197, 166, 194)
            )
            "sunset" -> Palette(
                "Sunset Soul",
                Color.rgb(35, 18, 25),
                Color.rgb(59, 31, 37),
                Color.rgb(79, 42, 43),
                Color.rgb(255, 174, 112),
                Color.rgb(255, 247, 239),
                Color.rgb(204, 169, 153)
            )
            "midnight" -> Palette(
                "Midnight Oni",
                Color.rgb(13, 15, 34),
                Color.rgb(30, 33, 61),
                Color.rgb(43, 47, 82),
                Color.rgb(163, 153, 255),
                Color.rgb(245, 244, 255),
                Color.rgb(174, 177, 211)
            )
            "imported" -> {
                val accent = safeColor(prefs.getString("custom_accent", "#62E7D4"), Color.CYAN)
                val bg = safeColor(prefs.getString("custom_background", "#071A20"), Color.BLACK)
                val surface = safeColor(prefs.getString("custom_surface", "#12313A"), Color.DKGRAY)
                val foreground = safeColor(prefs.getString("custom_text", "#F0FFFC"), Color.WHITE)
                Palette(
                    prefs.getString("custom_name", "My Anime Theme") ?: "My Anime Theme",
                    bg,
                    surface,
                    blend(surface, Color.WHITE, 0.10f),
                    accent,
                    foreground,
                    blend(foreground, bg, 0.42f)
                )
            }
            else -> Palette(
                "Koi Glass",
                Color.rgb(7, 26, 32),
                Color.rgb(17, 48, 57),
                Color.rgb(25, 67, 75),
                Color.rgb(98, 231, 212),
                Color.rgb(239, 255, 251),
                Color.rgb(163, 203, 199)
            )
        }
    }

    private fun safeColor(value: String?, fallback: Int): Int {
        return try {
            Color.parseColor(value ?: return fallback)
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blend(first: Int, second: Int, amount: Float): Int {
        val inverse = 1f - amount
        return Color.rgb(
            (Color.red(first) * inverse + Color.red(second) * amount).toInt(),
            (Color.green(first) * inverse + Color.green(second) * amount).toInt(),
            (Color.blue(first) * inverse + Color.blue(second) * amount).toInt()
        )
    }

    private fun updateSystemBars() {
        val p = palette()
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        window.statusBarColor = p.background
        window.navigationBarColor = p.background
        window.decorView.systemUiVisibility = 0
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    private fun rounded(color: Int, radius: Int = 22, stroke: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }
    }

    private fun newPanel(p: Palette = palette()): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(withAlpha(p.surface, 218), 22, withAlpha(blend(p.accent, p.surface, 0.70f), 190))
        }
    }

    private fun text(
        value: CharSequence,
        size: Float,
        color: Int = palette().text,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            this.text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            includeFontPadding = true
        }
    }

    private fun addButton(
        parent: LinearLayout,
        label: String,
        filled: Boolean = false,
        action: () -> Unit
    ) {
        val p = palette()
        val button = TextView(this).apply {
            text = label
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(if (filled) p.background else p.text)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(
                if (filled) withAlpha(p.accent, 240) else withAlpha(p.surfaceRaised, 224),
                15,
                if (filled) 0 else blend(p.accent, p.surfaceRaised, 0.68f)
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        parent.addView(button, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(9) })
    }

    private fun addSectionTitle(parent: LinearLayout, title: String, subtitle: String? = null) {
        parent.addView(text(title.uppercase(Locale.getDefault()), 11f, palette().accent, true))
        if (subtitle != null) {
            parent.addView(text(subtitle, 13f, palette().muted).apply {
                setPadding(0, dp(4), 0, dp(9))
            })
        } else {
            parent.addView(View(this), LinearLayout.LayoutParams(1, dp(8)))
        }
    }

    private fun render() {
        updateSystemBars()
        val p = palette()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(10), dp(17), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    withAlpha(p.background, 190),
                    withAlpha(blend(p.background, p.surface, 0.45f), 205),
                    withAlpha(p.background, 190)
                )
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(7), 0, dp(13))
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("ANIMEGLASS", 18f, p.text, true))
        brand.addView(text("YOUR PERSONAL ANIME HOME", 9f, p.muted, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val settings = text("⚙", 23f, p.accent, true).apply {
            gravity = Gravity.CENTER
            background = rounded(withAlpha(p.surface, 220), 16)
            setOnClickListener { activeTab = "style"; render() }
        }
        header.addView(settings, LinearLayout.LayoutParams(dp(46), dp(44)))
        root.addView(header)

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(p.surface, 17)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        addTab(tabs, "HOME", "home")
        addTab(tabs, "APPS", "apps")
        addTab(tabs, "STYLE", "style")
        root.addView(tabs, LinearLayout.LayoutParams(-1, dp(46)).apply { bottomMargin = dp(12) })

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(0, 0, 0, dp(18))
        }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content, FrameLayout.LayoutParams(-1, -2))
        when (activeTab) {
            "apps" -> renderApps(content)
            "style" -> renderStyle(content)
            else -> renderHome(content)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun addTab(parent: LinearLayout, label: String, id: String) {
        val selected = activeTab == id
        val p = palette()
        val tab = text(label, 11f, if (selected) p.background else p.muted, true).apply {
            gravity = Gravity.CENTER
            background = if (selected) rounded(withAlpha(p.accent, 240), 13) else rounded(Color.TRANSPARENT, 13)
            setOnClickListener {
                activeTab = id
                render()
            }
        }
        parent.addView(tab, LinearLayout.LayoutParams(0, -1, 1f).apply {
            marginStart = dp(2)
            marginEnd = dp(2)
        })
    }

    private fun renderHome(parent: LinearLayout) {
        val p = palette()
        parent.addView(text("Your anime world", 25f, p.text, true))
        parent.addView(text("A quieter, cleaner home screen.", 13f, p.muted).apply {
            setPadding(0, dp(3), 0, dp(14))
        })

        val clockPanel = newPanel()
        val clock = TextClock(this).apply {
            format12Hour = "h:mm"
            format24Hour = "HH:mm"
            textSize = 42f
            setTextColor(p.text)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        clockPanel.addView(clock)
        clockPanel.addView(text(
            SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
            12f, p.muted
        ))
        clockPanel.addView(text("CURRENT LOOK  ·  " + p.name, 10f, p.accent, true).apply {
            setPadding(0, dp(13), 0, 0)
        })
        parent.addView(clockPanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(15)
        })

        val wallpaperPanel = newPanel()
        addSectionTitle(wallpaperPanel, "Your artwork", "Import your own anime image, then apply it to home, lock screen or both.")
        addButton(wallpaperPanel, "＋  Import anime wallpaper", true) { pickWallpaper() }
        val savedWallpaper = prefs.getString(PREF_WALLPAPER, null)
        if (!savedWallpaper.isNullOrBlank()) {
            addButton(wallpaperPanel, "Apply saved wallpaper", false) {
                chooseWallpaperTarget(Uri.parse(savedWallpaper))
            }
        }
        parent.addView(wallpaperPanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(15)
        })

        val themePanel = newPanel()
        addSectionTitle(themePanel, "Free built-in looks", "Choose a palette for the launcher. You can import your own theme file in Style.")
        addThemeRow(themePanel, "Koi Glass", "Teal glass • aqua highlights", "koi")
        addThemeRow(themePanel, "Sakura Night", "Rose glass • midnight plum", "sakura")
        addThemeRow(themePanel, "Sunset Soul", "Warm amber • deep sunset", "sunset")
        addThemeRow(themePanel, "Midnight Oni", "Violet glass • dark navy", "midnight")
        parent.addView(themePanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(15)
        })

        val appsPanel = newPanel()
        addSectionTitle(appsPanel, "Your apps", "Long-press an app to change its icon or open app details.")
        val installed = launchableApps()
        if (installed.isEmpty()) {
            appsPanel.addView(text("No launchable apps were found.", 13f, p.muted))
        } else {
            addAppGrid(appsPanel, installed.take(8))
        }
        addButton(appsPanel, "Open full app drawer  →", false) {
            activeTab = "apps"
            render()
        }
        parent.addView(appsPanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(15)
        })

        val quick = newPanel()
        addSectionTitle(quick, "Make it yours")
        addButton(quick, "Customize icons, grid and colors", false) {
            activeTab = "style"
            render()
        }
        addButton(quick, "Choose default Home app", false) {
            openHomeSettings()
        }
        parent.addView(quick)
    }

    private fun addThemeRow(parent: LinearLayout, title: String, description: String, id: String) {
        val p = palette()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        val previewColor = when (id) {
            "sakura" -> Color.rgb(255, 164, 208)
            "sunset" -> Color.rgb(255, 174, 112)
            "midnight" -> Color.rgb(163, 153, 255)
            else -> Color.rgb(98, 231, 212)
        }
        val preview = View(this).apply { background = rounded(previewColor, 10) }
        row.addView(preview, LinearLayout.LayoutParams(dp(38), dp(38)).apply {
            marginEnd = dp(11)
        })
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(text(title, 14f, p.text, true))
        labels.addView(text(description, 11f, p.muted))
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val use = text(if (prefs.getString(PREF_THEME, "koi") == id) "✓" else "USE", 11f, p.accent, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = rounded(p.surfaceRaised, 12)
            setOnClickListener {
                prefs.edit().putString(PREF_THEME, id).apply()
                render()
            }
        }
        row.addView(use)
        parent.addView(row)
    }

    private fun renderApps(parent: LinearLayout) {
        val p = palette()
        parent.addView(text("App library", 24f, p.text, true))
        parent.addView(text("Search and open apps installed on your phone.", 13f, p.muted).apply {
            setPadding(0, dp(4), 0, dp(14))
        })

        val search = EditText(this).apply {
            hint = "Search apps"
            textSize = 14f
            setSingleLine(true)
            setTextColor(p.text)
            setHintTextColor(p.muted)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(p.surface, 15, blend(p.accent, p.surface, 0.72f))
        }
        parent.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply {
            bottomMargin = dp(13)
        })

        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        parent.addView(holder)
        val apps = launchableApps()
        fun populate(query: String) {
            holder.removeAllViews()
            val visible = apps.filter {
                it.loadLabel(packageManager).toString().contains(query, ignoreCase = true)
            }
            if (visible.isEmpty()) {
                holder.addView(text("No matching apps.", 13f, p.muted))
            } else {
                addAppGrid(holder, visible)
            }
        }
        populate("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                populate(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun renderStyle(parent: LinearLayout) {
        val p = palette()
        parent.addView(text("Theme studio", 24f, p.text, true))
        parent.addView(text("Tune the launcher without heavy background services.", 13f, p.muted).apply {
            setPadding(0, dp(4), 0, dp(14))
        })

        val themePanel = newPanel()
        addSectionTitle(themePanel, "Color themes", "These styles change the launcher surface and highlights.")
        addThemeRow(themePanel, "Koi Glass", "Teal / aqua", "koi")
        addThemeRow(themePanel, "Sakura Night", "Rose / plum", "sakura")
        addThemeRow(themePanel, "Sunset Soul", "Amber / wine", "sunset")
        addThemeRow(themePanel, "Midnight Oni", "Violet / navy", "midnight")
        parent.addView(themePanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        })

        val layoutPanel = newPanel()
        addSectionTitle(layoutPanel, "App grid", "Choose how many app columns appear in Home and Apps.")
        val columnsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(3, 4, 5).forEach { columns ->
            val selected = prefs.getInt("columns", 4) == columns
            val chip = text("$columns columns", 11f, if (selected) p.background else p.text, true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (selected) p.accent else p.surfaceRaised, 12)
                setPadding(dp(8), dp(12), dp(8), dp(12))
                setOnClickListener {
                    prefs.edit().putInt("columns", columns).apply()
                    render()
                }
            }
            columnsRow.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = dp(6)
            })
        }
        layoutPanel.addView(columnsRow)
        addSectionTitle(layoutPanel, "Icon size")
        val iconRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(40, 48, 56).forEach { size ->
            val selected = prefs.getInt("icon_size", 48) == size
            val chip = text("$size dp", 11f, if (selected) p.background else p.text, true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (selected) p.accent else p.surfaceRaised, 12)
                setPadding(dp(8), dp(12), dp(8), dp(12))
                setOnClickListener {
                    prefs.edit().putInt("icon_size", size).apply()
                    render()
                }
            }
            iconRow.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = dp(6)
            })
        }
        layoutPanel.addView(iconRow)
        parent.addView(layoutPanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        })

        val importPanel = newPanel()
        addSectionTitle(importPanel, "Import and share", "Theme files are small JSON files. The project README includes an example.")
        addButton(importPanel, "Import theme JSON", true) { pickThemeFile() }
        addButton(importPanel, "Share current theme", false) { shareTheme() }
        addButton(importPanel, "Import wallpaper from gallery", false) { pickWallpaper() }
        parent.addView(importPanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        })

        val systemPanel = newPanel()
        addSectionTitle(systemPanel, "Android settings")
        addButton(systemPanel, "Set AnimeGlass as default Home", false) { openHomeSettings() }
        addButton(systemPanel, "Open Android wallpaper settings", false) {
            try {
                startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
            } catch (_: Exception) {
                Toast.makeText(this, "Wallpaper settings are unavailable.", Toast.LENGTH_SHORT).show()
            }
        }
        parent.addView(systemPanel, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        })

        val notes = newPanel()
        addSectionTitle(notes, "What this app can change")
        notes.addView(text(
            "Home screen, app drawer, launcher colors, grid, icon size, per-app icon images, and static home/lock wallpapers.",
            13f, p.text
        ))
        notes.addView(View(this), LinearLayout.LayoutParams(1, dp(9)))
        addSectionTitle(notes, "What Android keeps protected")
        notes.addView(text(
            "TECNO Settings screens, system-wide status bar, Always-On Display and some lock-screen styling remain controlled by HiOS. This app does not use root, Shizuku, Accessibility, or an always-running service.",
            13f, p.muted
        ))
        parent.addView(notes)
    }

    private fun launchableApps(): List<ResolveInfo> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(query, 0)
            .filter { it.activityInfo?.packageName != packageName }
            .distinctBy { it.activityInfo?.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
    }

    private fun addAppGrid(parent: LinearLayout, apps: List<ResolveInfo>) {
        if (apps.isEmpty()) return
        val columns = prefs.getInt("columns", 4).coerceIn(3, 5)
        val size = prefs.getInt("icon_size", 48).coerceIn(36, 64)
        val grid = GridLayout(this).apply { columnCount = columns }
        apps.forEachIndexed { index, info ->
            val appPackage = info.activityInfo?.packageName ?: return@forEachIndexed
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                isClickable = true
                isFocusable = true
                setOnClickListener { openApp(appPackage) }
                setOnLongClickListener {
                    showAppOptions(info)
                    true
                }
            }
            val icon = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                background = rounded(palette().surfaceRaised, 17)
                setPadding(dp(7), dp(7), dp(7), dp(7))
                setImageDrawable(loadAppIcon(info))
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(size), dp(size)))
            tile.addView(text(
                info.loadLabel(packageManager).toString(),
                10.5f,
                palette().text
            ).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(5), 0, 0)
            }, LinearLayout.LayoutParams(-1, -2))
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(index / columns),
                GridLayout.spec(index % columns, 1f)
            ).apply {
                width = 0
                height = dp(100)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            grid.addView(tile, lp)
        }
        parent.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }

    private fun loadAppIcon(info: ResolveInfo): Drawable {
        val appPackage = info.activityInfo?.packageName.orEmpty()
        val saved = prefs.getString("custom_icon_$appPackage", null)
        if (!saved.isNullOrBlank()) {
            try {
                contentResolver.openInputStream(Uri.parse(saved))?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                    if (bitmap != null) return BitmapDrawable(resources, bitmap)
                }
            } catch (_: Exception) {
                prefs.edit().remove("custom_icon_$appPackage").apply()
            }
        }
        return info.loadIcon(packageManager)
    }

    private fun openApp(appPackage: String) {
        try {
            val launch = packageManager.getLaunchIntentForPackage(appPackage)
            if (launch != null) startActivity(launch)
            else Toast.makeText(this, "This app has no launch screen.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open this app.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAppOptions(info: ResolveInfo) {
        val appPackage = info.activityInfo?.packageName ?: return
        val options = arrayOf("Change icon image", "Open app info", "Reset custom icon")
        android.app.AlertDialog.Builder(this)
            .setTitle(info.loadLabel(packageManager))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> pickAppIcon(appPackage)
                    1 -> {
                        try {
                            startActivity(Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:$appPackage")
                            ))
                        } catch (_: Exception) {
                            Toast.makeText(this, "App info is unavailable.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    2 -> {
                        prefs.edit().remove("custom_icon_$appPackage").apply()
                        render()
                    }
                }
            }
            .show()
    }

    private fun pickAppIcon(appPackage: String) {
        pendingIconPackage = appPackage
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_APP_ICON)
    }

    private fun pickWallpaper() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_WALLPAPER)
    }

    private fun chooseWallpaperTarget(uri: Uri) {
        val choices = arrayOf("Home screen", "Lock screen", "Both screens")
        android.app.AlertDialog.Builder(this)
            .setTitle("Apply anime artwork")
            .setItems(choices) { _, which ->
                val target = when (which) {
                    0 -> WallpaperManager.FLAG_SYSTEM
                    1 -> WallpaperManager.FLAG_LOCK
                    else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                setWallpaper(uri, target)
            }
            .show()
    }

    private fun setWallpaper(uri: Uri, target: Int) {
        try {
            val stream = contentResolver.openInputStream(uri)
                ?: throw IOException("Could not open image")
            stream.use {
                WallpaperManager.getInstance(this).setStream(it, null, true, target)
            }
            Toast.makeText(this, "Wallpaper applied.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(
                this,
                "HiOS could not apply this image directly. Try Android wallpaper settings. (" + error.javaClass.simpleName + ")",
                Toast.LENGTH_LONG
            ).show()
            try {
                startActivity(Intent(Intent.ACTION_ATTACH_DATA).apply {
                    setDataAndType(uri, "image/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            } catch (_: Exception) {
                // The first error message is already shown.
            }
        }
    }

    private fun pickThemeFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_THEME_FILE)
    }

    private fun importTheme(uri: Uri) {
        try {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IOException("Could not read theme file")
            val json = JSONObject(raw)
            val name = json.optString("name", "My Anime Theme")
            val accent = json.getString("accent")
            val background = json.getString("background")
            val surface = json.optString("surface", "#12313A")
            val foreground = json.optString("text", "#F0FFFC")
            Color.parseColor(accent)
            Color.parseColor(background)
            Color.parseColor(surface)
            Color.parseColor(foreground)
            prefs.edit()
                .putString(PREF_THEME, "imported")
                .putString("custom_name", name)
                .putString("custom_accent", accent)
                .putString("custom_background", background)
                .putString("custom_surface", surface)
                .putString("custom_text", foreground)
                .apply()
            Toast.makeText(this, "Theme imported: " + name, Toast.LENGTH_LONG).show()
            activeTab = "home"
            render()
        } catch (_: Exception) {
            Toast.makeText(this, "Theme file could not be imported. Check the JSON format.", Toast.LENGTH_LONG).show()
        }
    }

    private fun shareTheme() {
        val p = palette()
        val json = JSONObject()
            .put("name", p.name)
            .put("background", hex(p.background))
            .put("surface", hex(p.surface))
            .put("accent", hex(p.accent))
            .put("text", hex(p.text))
            .toString(2)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "AnimeGlass theme: " + p.name)
            putExtra(Intent.EXTRA_TEXT, json)
        }
        startActivity(Intent.createChooser(intent, "Share theme file"))
    }

    private fun hex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)

    private fun openHomeSettings() {
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, "Open Settings and choose Default apps → Home app.", Toast.LENGTH_LONG).show()
            }
        }
    }

    @Deprecated("Uses the activity result API supported on the minimum Android version.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return

        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
            // Some document providers do not offer persistable permissions.
        }

        when (requestCode) {
            REQUEST_WALLPAPER -> {
                prefs.edit().putString(PREF_WALLPAPER, uri.toString()).apply()
                chooseWallpaperTarget(uri)
            }
            REQUEST_APP_ICON -> {
                val appPackage = pendingIconPackage
                if (appPackage != null) {
                    prefs.edit().putString("custom_icon_$appPackage", uri.toString()).apply()
                    pendingIconPackage = null
                    Toast.makeText(this, "App icon updated.", Toast.LENGTH_SHORT).show()
                    render()
                }
            }
            REQUEST_THEME_FILE -> importTheme(uri)
        }
    }
}
