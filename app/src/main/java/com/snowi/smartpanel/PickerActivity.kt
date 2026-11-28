package com.snowi.smartpanel

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Pick which apps appear in the panel. Tap row to toggle the checkmark. */
class PickerActivity : Activity() {
    private lateinit var prefs: Prefs
    private val selected = LinkedHashSet<String>()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = Prefs(this)
        C.apply(prefs)
        selected.addAll(prefs.apps)

        val pm = packageManager
        val all: List<ResolveInfo> = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        ).filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
        var items: List<ResolveInfo> = all

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            glassBg(26f)
            setPadding(dp(16), dp(16), dp(16), dp(12))
        }
        card.addView(TextView(this).apply {
            text = "Pilih aplikasi"; setTextColor(C.TEXT); textSize = 18f
            setPadding(dp(6), 0, 0, dp(8))
        })
        val rv = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@PickerActivity)
            adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount() = items.size
                override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
                    val row = LinearLayout(p.context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                        layoutParams = ViewGroup.LayoutParams(-1, -2)
                        addView(ImageView(context).apply { id = 1 }, LinearLayout.LayoutParams(dp(40), dp(40)))
                        addView(TextView(context).apply {
                            id = 2; setTextColor(C.TEXT); textSize = 15f
                            setPadding(dp(14), 0, 0, 0)
                        }, LinearLayout.LayoutParams(0, -2, 1f))
                        addView(TextView(context).apply {
                            id = 3; textSize = 18f; gravity = Gravity.CENTER
                        }, LinearLayout.LayoutParams(dp(32), dp(32)))
                    }
                    return object : RecyclerView.ViewHolder(row) {}
                }
                override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                    val ri = items[pos]; val pkg = ri.activityInfo.packageName
                    val v = h.itemView
                    v.findViewById<ImageView>(1).setImageDrawable(ri.loadIcon(pm))
                    v.findViewById<TextView>(2).text = ri.loadLabel(pm)
                    val chk = v.findViewById<TextView>(3)
                    fun paint() {
                        val on = pkg in selected
                        chk.text = if (on) "✓" else ""
                        chk.setTextColor(C.onAccent)
                        if (on) chk.gradient(16f) else chk.rounded(0, 16f, C.LINE, 1)
                    }
                    paint()
                    v.setOnClickListener {
                        if (!selected.add(pkg)) selected.remove(pkg)
                        paint()
                    }
                }
            }
        }
        card.addView(android.widget.EditText(this).apply {
            hint = "Cari aplikasi..."; setHintTextColor(C.SUB); setTextColor(C.TEXT); textSize = 14f
            isSingleLine = true
            rounded(0xFF1C1C20.toInt(), 14f); setPadding(dp(14), dp(10), dp(14), dp(10))
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(e: android.text.Editable?) {
                    val q = e?.toString()?.trim()?.lowercase().orEmpty()
                    items = if (q.isEmpty()) all else all.filter { it.loadLabel(pm).toString().lowercase().contains(q) }
                    rv.adapter?.notifyDataSetChanged()
                }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        card.addView(rv, LinearLayout.LayoutParams(-1, 0, 1f))
        card.addView(TextView(this).apply {
            text = "Selesai"; setTextColor(C.onAccent); textSize = 15f
            gravity = Gravity.CENTER; gradient(16f)
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { prefs.apps = selected.toList(); PanelService.refresh(this@PickerActivity); finish() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        val root = LinearLayout(this).apply {
            setPadding(dp(20), dp(60), dp(20), dp(40))
            setBackgroundColor(0x99000000.toInt())
            addView(card, LinearLayout.LayoutParams(-1, -1))
        }
        setContentView(root)
    }
}
