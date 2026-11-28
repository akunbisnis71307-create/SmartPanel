package com.snowi.smartpanel

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class PanelView(ctx: Context, private val svc: PanelService, private val prefs: Prefs) : LinearLayout(ctx) {

    private var tab = 0 // 0 = apps, 1 = clips
    private val content = FrameLayout(ctx)
    private val tabApps = TextView(ctx)
    private val tabClips = TextView(ctx)
    private val tabTools = TextView(ctx)
    private val addBtn = TextView(ctx)
    private val pm = ctx.packageManager

    init {
        orientation = VERTICAL
        glassBg(26f)
        elevation = dp(12).toFloat()
        setPadding(dp(8), 0, dp(8), dp(10))

        // grip "---" : press and drag vertically to move the panel
        val grip = FrameLayout(ctx)
        grip.addView(View(ctx).apply { rounded(0x66FFFFFF, 2f) },
            FrameLayout.LayoutParams(dp(34), dp(4), Gravity.CENTER))
        grip.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> svc.movePanel(e.rawY, false)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> svc.movePanel(e.rawY, true)
            }
            true
        }
        addView(grip, LayoutParams(-1, dp(26)))

        val tabs = LinearLayout(ctx)
        listOf(tabApps to "Apps", tabClips to "Klip", tabTools to "Tools").forEachIndexed { i, (v, t) ->
            v.text = t; v.textSize = 11f; v.gravity = Gravity.CENTER
            v.setPadding(0, dp(6), 0, dp(6))
            v.setOnClickListener { tab = i; render() }
            tabs.addView(v, LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(4) })
        }
        addView(tabs, LayoutParams(-1, -2))
        addView(content, LayoutParams(-1, 0, 1f).apply { topMargin = dp(6) })

        addBtn.text = "+"; addBtn.textSize = 22f; addBtn.gravity = Gravity.CENTER
        addBtn.setTextColor(C.onAccent); addBtn.gradient(20f)
        addBtn.setOnClickListener { if (tab == 0) svc.addAppsPicker() else pasteClipboard() }
        addView(addBtn, LayoutParams(-1, dp(40)).apply { topMargin = dp(6) })

        setOnDragListener { _, e -> onDrag(e) }
        render()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_OUTSIDE) svc.closePanel()
        return super.onTouchEvent(e)
    }

    companion object { private var torchOn = false }

    fun reload() = render()

    private fun render() {
        fun paint(v: TextView, on: Boolean) {
            if (on) { v.gradient(12f); v.setTextColor(C.onAccent) }
            else { v.rounded(0xFF1C1C20.toInt(), 12f); v.setTextColor(C.SUB) }
        }
        paint(tabApps, tab == 0); paint(tabClips, tab == 1); paint(tabTools, tab == 2)
        addBtn.visibility = if (tab == 2) View.GONE else View.VISIBLE
        content.removeAllViews()
        content.addView(when (tab) { 0 -> appsList(); 1 -> clipsList(); else -> toolsGrid() }, FrameLayout.LayoutParams(-1, -1))
        content.alpha = 0f; content.animate().alpha(1f).setDuration(180).start()
    }

    // ---------------- apps (wheel list: faded at top/bottom, bright in the middle) ----------------
    private fun appsList(): View {
        val cols = prefs.cols
        val pkgs = prefs.apps.filter { pm.getLaunchIntentForPackage(it) != null }
            .let { l -> if (prefs.sortRecent) l.sortedByDescending { prefs.count(it) } else l }
        val cell = ((svc.panelWidthPx() - dp(16)) / cols) - dp(6)
        val icon = minOf(dp(52), cell - dp(8)).coerceAtLeast(dp(24))

        val rv = RecyclerView(context)
        rv.layoutManager = GridLayoutManager(context, cols)
        rv.clipToPadding = false
        rv.overScrollMode = OVER_SCROLL_NEVER
        rv.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = pkgs.size
            override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
                val f = FrameLayout(p.context)
                f.layoutParams = ViewGroup.LayoutParams(-1, icon + dp(16))
                f.addView(ImageView(p.context).apply {
                    setPadding(dp(5), dp(5), dp(5), dp(5)); rounded(0x16FFFFFF, 16f)
                }, FrameLayout.LayoutParams(icon, icon, Gravity.CENTER))
                return object : RecyclerView.ViewHolder(f) {}
            }
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val pkg = pkgs[pos]
                val iv = (h.itemView as FrameLayout).getChildAt(0) as ImageView
                iv.setImageDrawable(try { pm.getApplicationIcon(pkg) } catch (_: Exception) { null })
                h.itemView.pressable()
                h.itemView.setOnClickListener { svc.launch(pkg) }
                h.itemView.setOnLongClickListener { svc.showMenu(pkg); true }
            }
        }
        val fade = { fadeChildren(rv) }
        rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(r: RecyclerView, dx: Int, dy: Int) = fade()
        })
        rv.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> rv.post { fade() } }
        rv.post {
            val pad = (rv.height / 2 - (icon + dp(16)) / 2).coerceAtLeast(0)
            rv.setPadding(0, pad, 0, pad); fade()
        }
        if (pkgs.isEmpty()) return emptyHint("Tekan + untuk menambah aplikasi")
        return rv
    }

    private fun fadeChildren(rv: RecyclerView) {
        val mid = rv.height / 2f
        if (mid <= 0f) return
        for (i in 0 until rv.childCount) {
            val c = rv.getChildAt(i)
            val d = (abs((c.top + c.bottom) / 2f - mid) / mid).coerceIn(0f, 1f)
            c.alpha = 1f - 0.85f * d * d
            val s = 1f - 0.3f * d
            c.scaleX = s; c.scaleY = s
        }
    }

    // ---------------- clips (drop text/files here; swipe to delete) ----------------
    private fun clipsList(): View {
        var data = prefs.clips.sortedByDescending { it.ts }.toMutableList()
        if (data.isEmpty()) return emptyHint("Seret teks / file ke sini,\natau tekan + untuk tempel")
        val rv = RecyclerView(context)
        rv.layoutManager = LinearLayoutManager(context)
        val ad = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = data.size
            override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
                val tv = TextView(p.context)
                tv.layoutParams = ViewGroup.MarginLayoutParams(-1, -2).apply { bottomMargin = dp(6) }
                tv.rounded(0x1FFFFFFF, 14f)
                tv.setPadding(dp(10), dp(8), dp(10), dp(8))
                tv.setTextColor(C.TEXT); tv.textSize = 12f; tv.maxLines = 4
                tv.ellipsize = android.text.TextUtils.TruncateAt.END
                return object : RecyclerView.ViewHolder(tv) {}
            }
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val c = data[pos]; val tv = h.itemView as TextView
                tv.text = if (c.type == "text") c.value else "📎 " + (Uri.parse(c.value).lastPathSegment ?: "file")
                tv.setOnClickListener { useClip(c) }
            }
        }
        rv.adapter = ad
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(r: RecyclerView, a: RecyclerView.ViewHolder, b: RecyclerView.ViewHolder) = false
            override fun onSwiped(h: RecyclerView.ViewHolder, d: Int) {
                val pos = h.bindingAdapterPosition
                if (pos < 0) return
                val gone = data.removeAt(pos)
                prefs.clips = prefs.clips.filter { it.ts != gone.ts || it.value != gone.value }
                ad.notifyItemRemoved(pos)
                if (data.isEmpty()) render()
            }
        }).attachToRecyclerView(rv)
        val box = LinearLayout(context).apply { orientation = VERTICAL }
        box.addView(TextView(context).apply {
            text = "Hapus semua"; textSize = 11f; setTextColor(C.DANGER); gravity = Gravity.END
            setPadding(dp(6), dp(2), dp(6), dp(6))
            setOnClickListener { prefs.clips = emptyList(); render() }
        }, LayoutParams(-1, -2))
        box.addView(rv, LayoutParams(-1, 0, 1f))
        return box
    }

    // ---------------- tools ----------------
    private class Tool(val icon: String, val name: String, val act: () -> Unit)

    private fun settings(action: String) {
        try {
            svc.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); svc.closePanel()
        } catch (_: Exception) { svc.toast("Tidak tersedia") }
    }

    private fun volume(dir: Int) {
        (context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager)
            .adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, dir, android.media.AudioManager.FLAG_SHOW_UI)
    }

    private fun torch() {
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
            val id = cm.cameraIdList.first {
                cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
        } catch (_: Exception) { torchOn = false; svc.toast("Senter tidak tersedia") }
    }

    private fun toolsGrid(): View {
        val tools = listOf(
            Tool("🔦", "Senter") { torch() },
            Tool("🔊", "Volume +") { volume(android.media.AudioManager.ADJUST_RAISE) },
            Tool("🔉", "Volume -") { volume(android.media.AudioManager.ADJUST_LOWER) },
            Tool("🔇", "Bisu") { volume(android.media.AudioManager.ADJUST_TOGGLE_MUTE) },
            Tool("📶", "Wi-Fi") { settings(android.provider.Settings.ACTION_WIFI_SETTINGS) },
            Tool("🔵", "Bluetooth") { settings(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS) },
            Tool("☀️", "Layar") { settings(android.provider.Settings.ACTION_DISPLAY_SETTINGS) },
            Tool("⚙️", "Setelan") { settings(android.provider.Settings.ACTION_SETTINGS) },
            Tool("📋", "Tempel") { tab = 1; pasteClipboard() }
        )
        val span = if (svc.panelWidthPx() >= dp(140)) 2 else 1
        val rv = RecyclerView(context)
        rv.layoutManager = GridLayoutManager(context, span)
        rv.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = tools.size
            override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
                val tv = TextView(p.context)
                tv.layoutParams = ViewGroup.MarginLayoutParams(-1, dp(if (span == 1) 48 else 66)).apply {
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
                tv.gravity = Gravity.CENTER; tv.setTextColor(C.TEXT); tv.textSize = 12f
                tv.rounded(0x1AFFFFFF, 16f)
                return object : RecyclerView.ViewHolder(tv) {}
            }
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val t = tools[pos]; val tv = h.itemView as TextView
                tv.text = if (span == 1) t.icon else t.icon + "\n" + t.name
                tv.pressable()
                tv.setOnClickListener { t.act() }
            }
        }
        return rv
    }

    private fun useClip(c: Clip) {
        if (c.type == "text") {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("clip", c.value))
            svc.toast("Disalin")
        } else {
            try {
                svc.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.value))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
                svc.closePanel()
            } catch (_: Exception) { svc.toast("File tidak bisa dibuka") }
        }
    }

    private fun pasteClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val t = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        if (t.isNullOrBlank()) { svc.toast("Clipboard kosong"); return }
        prefs.clips = prefs.clips + Clip("text", t)
        render()
    }

    private fun onDrag(e: DragEvent): Boolean {
        when (e.action) {
            DragEvent.ACTION_DRAG_STARTED -> return true
            DragEvent.ACTION_DRAG_ENTERED -> rounded(C.GLASS, 26f, C.A2, 2)
            DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> glassBg(26f)
            DragEvent.ACTION_DROP -> {
                val cd = e.clipData ?: return false
                val add = ArrayList<Clip>()
                for (i in 0 until cd.itemCount) {
                    val it = cd.getItemAt(i)
                    if (it.uri != null) add.add(Clip("uri", it.uri.toString()))
                    else it.coerceToText(context)?.toString()?.takeIf { s -> s.isNotBlank() }?.let { s -> add.add(Clip("text", s)) }
                }
                if (add.isEmpty()) return false
                prefs.clips = prefs.clips + add
                tab = 1; render(); svc.toast("Disimpan di panel")
                return true
            }
        }
        return true
    }

    private fun emptyHint(t: String) = TextView(context).apply {
        text = t; setTextColor(C.SUB); textSize = 12f; gravity = Gravity.CENTER
    }
}
