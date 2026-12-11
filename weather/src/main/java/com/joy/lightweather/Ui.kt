package com.joy.lightweather

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

fun Context.label(text: String, size: Float = 16f, color: String = "#FFFFFF", bold: Boolean = false): TextView {
    val t = TextView(this)
    t.text = text
    t.textSize = size
    t.setTextColor(Color.parseColor(color))
    if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
    return t
}

fun Context.pill(text: String, size: Float = 15f, onClick: (View) -> Unit): Button {
    val b = Button(this)
    b.text = text
    b.textSize = size
    b.isAllCaps = false
    b.setTextColor(Color.WHITE)
    val g = GradientDrawable()
    g.setColor(Color.parseColor("#33FFFFFF"))
    g.cornerRadius = dp(20).toFloat()
    b.background = g
    b.minWidth = 0
    b.minimumWidth = 0
    b.minHeight = 0
    b.minimumHeight = 0
    b.setPadding(dp(14), dp(8), dp(14), dp(8))
    b.setOnClickListener(onClick)
    return b
}

fun Context.glass(): LinearLayout {
    val l = LinearLayout(this)
    l.orientation = LinearLayout.VERTICAL
    val g = GradientDrawable()
    g.setColor(Color.parseColor("#26FFFFFF"))
    g.cornerRadius = dp(18).toFloat()
    l.background = g
    l.setPadding(dp(14), dp(12), dp(14), dp(12))
    return l
}

fun Context.lp(w: Int = -1, h: Int = -2, top: Int = 0, weight: Float = 0f): LinearLayout.LayoutParams {
    val p = LinearLayout.LayoutParams(w, h, weight)
    p.topMargin = dp(top)
    return p
}
