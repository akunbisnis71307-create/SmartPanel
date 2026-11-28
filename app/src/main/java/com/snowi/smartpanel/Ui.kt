package com.snowi.smartpanel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.MotionEvent
import android.view.View

object C {
    const val BG = 0xFF050506.toInt()
    const val CARD = 0xFF111114.toInt()
    const val GLASS = 0xEE0F0F12.toInt()
    const val LINE = 0x33FFFFFF
    const val TEXT = 0xFFF2F3FA.toInt()
    const val SUB = 0xFF8C8C94.toInt()
    const val DANGER = 0xFFE6E6E6.toInt()

    var A1 = 0xFF7C5CFF.toInt()
    var A2 = 0xFF00E5FF.toInt()
    /** text/icon colour that stays readable on top of the accent gradient */
    var onAccent = 0xFF0A0A0F.toInt()

    /** accent themes: name -> (color 1, color 2) */
    val themes: List<Triple<String, Int, Int>> = listOf(
        Triple("Mono", 0xFFFFFFFF.toInt(), 0xFFA6A6A6.toInt()),
        Triple("Graphite", 0xFFCFCFCF.toInt(), 0xFF6B6B6B.toInt()),
        Triple("Smoke", 0xFF8E8E8E.toInt(), 0xFF3F3F3F.toInt()),
        Triple("Neon", 0xFF7C5CFF.toInt(), 0xFF00E5FF.toInt()),
        Triple("Aurora", 0xFF00C98D.toInt(), 0xFF3D8BFF.toInt()),
        Triple("Sunset", 0xFFFF6A3D.toInt(), 0xFFFFC93D.toInt()),
        Triple("Sakura", 0xFFFF4F9A.toInt(), 0xFFB36BFF.toInt()),
        Triple("Ice", 0xFF4F7CFF.toInt(), 0xFF9BE7FF.toInt())
    )

    fun apply(p: Prefs) {
        val t = themes[p.accent.coerceIn(0, themes.lastIndex)]
        A1 = t.second; A2 = t.third
        fun lum(c: Int) = 0.299 * ((c shr 16) and 255) + 0.587 * ((c shr 8) and 255) + 0.114 * (c and 255)
        onAccent = if ((lum(A1) + lum(A2)) / 2 > 135) 0xFF0A0A0F.toInt() else 0xFFFFFFFF.toInt()
    }

    fun alpha(color: Int, a: Int) = (color and 0x00FFFFFF) or (a shl 24)
}

fun Context.dp(v: Number): Int = (v.toFloat() * resources.displayMetrics.density).toInt()
fun View.dp(v: Number): Int = context.dp(v)

fun View.rounded(color: Int, radiusDp: Float, strokeColor: Int = 0, strokeDp: Int = 0) {
    background = GradientDrawable().apply {
        setColor(color)
        cornerRadius = context.dp(radiusDp).toFloat()
        if (strokeDp > 0) setStroke(context.dp(strokeDp), strokeColor)
    }
}

fun View.circle(color: Int, strokeColor: Int = 0, strokeDp: Int = 0) {
    background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        if (strokeDp > 0) setStroke(context.dp(strokeDp), strokeColor)
    }
}

fun View.gradient(radiusDp: Float, vertical: Boolean = false) {
    background = GradientDrawable(
        if (vertical) GradientDrawable.Orientation.TOP_BOTTOM else GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(C.A1, C.A2)
    ).apply { cornerRadius = context.dp(radiusDp).toFloat() }
}

fun View.gradientCircle() {
    background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(C.A1, C.A2))
        .apply { shape = GradientDrawable.OVAL }
}

/** Frosted dark glass with a soft accent gradient border. */
fun View.glassBg(radiusDp: Float) {
    val r = context.dp(radiusDp).toFloat()
    val i = context.dp(1)
    val border = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        intArrayOf(C.alpha(C.A1, 0x99), C.alpha(C.A2, 0x99))).apply { cornerRadius = r }
    val fill = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(0xF4161618.toInt(), 0xF40A0A0B.toInt())).apply { cornerRadius = r - i }
    background = LayerDrawable(arrayOf(border, fill)).apply { setLayerInset(1, i, i, i, i) }
}

/** Soft press feedback (scale down) without stealing the click. */
@SuppressLint("ClickableViewAccessibility")
fun View.pressable() {
    setOnTouchListener { v, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
        }
        false
    }
}
