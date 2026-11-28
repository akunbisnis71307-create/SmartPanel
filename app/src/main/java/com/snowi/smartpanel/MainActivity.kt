package com.snowi.smartpanel

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var ring: View
    private lateinit var core: TextView
    private lateinit var status: TextView
    private lateinit var statApps: TextView
    private lateinit var statClips: TextView
    private lateinit var statCols: TextView
    private var spin: ObjectAnimator? = null
    private var pulse: ValueAnimator? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = Prefs(this)
        C.apply(prefs)
        if (!OnboardActivity.allOk(this)) {
            startActivity(Intent(this, OnboardActivity::class.java)); finish(); return
        }
        build()
        if (prefs.enabled) { PanelService.start(this); KeepAliveJob.schedule(this) }
    }

    override fun onResume() {
        super.onResume()
        if (!OnboardActivity.allOk(this)) {
            startActivity(Intent(this, OnboardActivity::class.java)); finish(); return
        }
        if (::statApps.isInitialized) {
            statApps.text = prefs.apps.size.toString()
            statClips.text = prefs.clips.size.toString()
            statCols.text = prefs.cols.toString()
        }
    }

    override fun onDestroy() { spin?.cancel(); pulse?.cancel(); super.onDestroy() }

    // =============================== layout ===============================
    private fun build() {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(52), dp(20), dp(48))
        }

        col.addView(label("Smart Panel", 32f, C.TEXT).apply {
            typeface = Typeface.DEFAULT_BOLD
            paint.shader = LinearGradient(0f, 0f, dp(190).toFloat(), 0f, C.A1, C.A2, Shader.TileMode.CLAMP)
        })
        col.addView(label("Panel samping cepat, lembut, dan selalu hidup", 13f, C.SUB)
            .apply { setPadding(0, dp(4), 0, dp(20)) })

        // ---- hero: big power button ----
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            glassBg(30f); setPadding(dp(20), dp(26), dp(20), dp(22))
        }
        val stack = FrameLayout(this)
        ring = View(this)
        stack.addView(ring, FrameLayout.LayoutParams(dp(150), dp(150), Gravity.CENTER))
        core = label("OFF", 26f, C.SUB).apply {
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; circle(0xFF0B0B0D.toInt())
        }
        stack.addView(core, FrameLayout.LayoutParams(dp(126), dp(126), Gravity.CENTER))
        stack.setOnClickListener { v ->
            v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).withEndAction {
                v.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(OvershootInterpolator(3f)).start()
            }.start()
            setEnabled(!prefs.enabled, true)
        }
        hero.addView(stack, LinearLayout.LayoutParams(dp(150), dp(150)))
        status = label("", 14f, C.SUB).apply { gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0) }
        hero.addView(status)
        col.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
        setEnabled(prefs.enabled, false)

        // ---- stats ----
        val stats = LinearLayout(this)
        statApps = stat(stats, "Aplikasi", prefs.apps.size.toString(), false)
        statClips = stat(stats, "Klip", prefs.clips.size.toString(), true)
        statCols = stat(stats, "Kolom", prefs.cols.toString(), true)
        col.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })

        // ---- TAMPILAN ----
        col.addView(section("TAMPILAN"))
        col.addView(swatches())
        col.addView(chips("Sisi layar", listOf("Kiri", "Kanan"), if (prefs.left) 0 else 1) { prefs.left = it == 0; refresh() })
        col.addView(slider("Lebar garis", 5, 120, prefs.handleW, " dp") { prefs.handleW = it; refresh() })
        col.addView(slider("Tinggi garis", 5, 120, prefs.handleH, " dp") { prefs.handleH = it; refresh() })
        col.addView(slider("Transparansi garis", 20, 100, prefs.handleAlpha, "%") { prefs.handleAlpha = it; refresh() })

        // ---- PANEL ----
        col.addView(section("PANEL"))
        col.addView(slider("Lebar panel", 5, 120, prefs.panelW, "") { prefs.panelW = it; refresh() })
        col.addView(slider("Tinggi panel", 5, 120, prefs.panelH, "") { prefs.panelH = it; refresh() })
        col.addView(chips("Aplikasi per baris", listOf("1", "2", "3"), prefs.cols - 1) {
            prefs.cols = it + 1; statCols.text = prefs.cols.toString(); refresh()
        })
        col.addView(chips("Urutan aplikasi", listOf("Manual", "Sering dipakai"), if (prefs.sortRecent) 1 else 0) {
            prefs.sortRecent = it == 1; refresh()
        })

        // ---- PERILAKU ----
        col.addView(section("PERILAKU"))
        col.addView(toggleRow("Freeform", "Buka aplikasi sebagai jendela melayang (default mati = layar penuh)", prefs.freeform) {
            prefs.freeform = it; refresh()
        })
        col.addView(toggleRow("Getar", "Getaran halus saat panel terbuka", prefs.haptic) { prefs.haptic = it })
        col.addView(toggleRow("Tutup panel setelah buka app", "Panel menutup otomatis saat aplikasi dipilih", prefs.closeOnLaunch) {
            prefs.closeOnLaunch = it
        })

        // ---- APLIKASI ----
        col.addView(section("APLIKASI"))
        col.addView(button("Kelola aplikasi di panel", true) { startActivity(Intent(this, PickerActivity::class.java)) })
        col.addView(button("Reset posisi panel", false) { prefs.resetPosition(); refresh() })
        col.addView(label("Freeform butuh Opsi Pengembang: aktifkan \"jendela freeform\" dan \"paksa aktivitas dapat diubah ukurannya\", lalu reboot.", 12f, C.SUB)
            .apply { setPadding(dp(4), dp(10), dp(4), 0) })

        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) }
        val root = FrameLayout(this).apply { setBackgroundColor(C.BG) }
        root.addView(orb(C.A1, 320, Gravity.TOP or Gravity.END, -100, -80, 7000L))
        root.addView(orb(C.A2, 280, Gravity.BOTTOM or Gravity.START, -90, -70, 9000L))
        root.addView(scroll)
        setContentView(root)

        for (i in 0 until col.childCount) col.getChildAt(i).apply {
            alpha = 0f; translationY = dp(24).toFloat()
            animate().alpha(1f).translationY(0f).setStartDelay(45L * i).setDuration(400).start()
        }
    }

    // =============================== logic ===============================
    private fun setEnabled(on: Boolean, user: Boolean) {
        prefs.enabled = on
        spin?.cancel(); pulse?.cancel()
        core.text = if (on) "ON" else "OFF"
        core.setTextColor(if (on) C.A2 else C.SUB)
        if (on) {
            ring.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; gradientType = GradientDrawable.SWEEP_GRADIENT
                colors = intArrayOf(C.A1, C.A2, C.A1)
            }
            spin = ObjectAnimator.ofFloat(ring, "rotation", 0f, 360f).apply {
                duration = 5000; interpolator = LinearInterpolator(); repeatCount = ValueAnimator.INFINITE; start()
            }
            pulse = ValueAnimator.ofFloat(0.6f, 1f).apply {
                duration = 1400; repeatMode = ValueAnimator.REVERSE; repeatCount = ValueAnimator.INFINITE
                addUpdateListener { ring.alpha = it.animatedValue as Float }; start()
            }
            status.text = "Aktif • geser garis di tepi layar ke dalam"
            status.setTextColor(C.A2)
            if (user) { PanelService.start(this); KeepAliveJob.schedule(this) }
        } else {
            ring.rotation = 0f; ring.alpha = 1f
            ring.circle(0xFF1E1E22.toInt())
            status.text = "Mati • ketuk untuk mengaktifkan"
            status.setTextColor(C.SUB)
            if (user) { PanelService.stop(this); KeepAliveJob.cancel(this) }
        }
    }

    private fun refresh() { PanelService.refresh(this) }

    // =============================== UI builders ===============================
    private fun label(t: String, size: Float, color: Int) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color)
    }

    private fun section(t: String) = label(t, 11f, C.SUB).apply {
        letterSpacing = 0.15f; typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(4), dp(10), 0, dp(10))
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        rounded(C.CARD, 20f, C.LINE, 1)
        setPadding(dp(18), dp(14), dp(18), dp(14))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
    }

    private fun stat(row: LinearLayout, name: String, value: String, margin: Boolean): TextView {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            rounded(C.CARD, 18f, C.LINE, 1); setPadding(0, dp(12), 0, dp(12))
        }
        val v = label(value, 22f, C.TEXT).apply { typeface = Typeface.DEFAULT_BOLD }
        c.addView(v); c.addView(label(name, 11f, C.SUB))
        row.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { if (margin) leftMargin = dp(10) })
        return v
    }

    private fun swatches(): View {
        val c = card()
        c.addView(label("Warna tema", 14f, C.TEXT))
        val row = LinearLayout(this).apply { setPadding(0, dp(12), 0, 0) }
        C.themes.forEachIndexed { i, t ->
            val sw = View(this).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(t.second, t.third)).apply {
                    shape = GradientDrawable.OVAL
                    if (i == prefs.accent) setStroke(dp(3), if (i < 3) 0xFF70707A.toInt() else Color.WHITE)
                }
                setOnClickListener {
                    if (prefs.accent != i) {
                        prefs.accent = i; C.apply(prefs); refresh(); recreate()
                    }
                }
            }
            row.addView(sw, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(12) })
        }
        c.addView(row)
        return c
    }

    private fun slider(name: String, lo: Int, hi: Int, cur: Int, unit: String, onChange: (Int) -> Unit): View {
        val c = card()
        val head = label("$name: $cur$unit", 14f, C.TEXT)
        c.addView(head)
        c.addView(SeekBar(this).apply {
            max = hi - lo; progress = cur - lo
            progressTintList = ColorStateList.valueOf(C.A2)
            thumbTintList = ColorStateList.valueOf(C.A1)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    head.text = "$name: ${p + lo}$unit"
                    if (u) onChange(p + lo)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
        return c
    }

    private fun chips(name: String, opts: List<String>, sel: Int, onPick: (Int) -> Unit): View {
        val c = card()
        c.addView(label(name, 14f, C.TEXT))
        val row = LinearLayout(this).apply { setPadding(0, dp(10), 0, 0) }
        val views = ArrayList<TextView>()
        fun paint(s: Int) = views.forEachIndexed { i, v ->
            if (i == s) { v.gradient(14f); v.setTextColor(C.onAccent) }
            else { v.rounded(0xFF1C1C20.toInt(), 14f); v.setTextColor(C.SUB) }
        }
        opts.forEachIndexed { i, o ->
            val v = label(o, 14f, C.SUB).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
                setOnClickListener { paint(i); onPick(i) }
            }
            views.add(v)
            row.addView(v, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(8) })
        }
        paint(sel); c.addView(row)
        return c
    }

    private fun toggleRow(title: String, desc: String, init: Boolean, onChange: (Boolean) -> Unit): View {
        val c = card().apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        t.addView(label(title, 15f, C.TEXT)); t.addView(label(desc, 12f, C.SUB))
        c.addView(t, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(12) })
        val track = FrameLayout(this)
        val knob = View(this).apply { circle(C.onAccent) }
        track.addView(knob, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER_VERTICAL).apply { leftMargin = dp(3) })
        var on = init
        fun paint(animate: Boolean) {
            val x = if (on) dp(22).toFloat() else 0f
            if (animate) knob.animate().translationX(x).setDuration(200).start() else knob.translationX = x
            if (on) track.gradient(15f) else track.rounded(0xFF2A2A2E.toInt(), 15f)
            knob.circle(if (on) C.onAccent else 0xFFD0D0D4.toInt())
        }
        paint(false)
        track.setOnClickListener { on = !on; paint(true); onChange(on) }
        c.addView(track, LinearLayout.LayoutParams(dp(50), dp(28)))
        return c
    }

    private fun button(t: String, primary: Boolean, onClick: () -> Unit): View = label(t, 15f, if (primary) C.onAccent else C.SUB).apply {
        gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(14))
        if (primary) gradient(18f) else rounded(0, 18f, C.LINE, 1)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
    }

    private fun orb(color: Int, sizeDp: Int, g: Int, mx: Int, my: Int, dur: Long): View {
        val v = View(this)
        v.background = GradientDrawable().apply {
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = dp(sizeDp) / 2f
            colors = intArrayOf(C.alpha(color, 0x26), C.alpha(color, 0))
        }
        v.layoutParams = FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp), g).apply {
            setMargins(dp(mx), dp(my), dp(mx), dp(my))
        }
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = dur; repeatMode = ValueAnimator.REVERSE; repeatCount = ValueAnimator.INFINITE
            addUpdateListener { val t = it.animatedValue as Float; v.translationX = dp(40) * t; v.translationY = dp(50) * (1 - t) }
            start()
        }
        return v
    }
}
