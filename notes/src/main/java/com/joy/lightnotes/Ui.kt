package com.joy.lightnotes

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

fun Context.label(text: String, size: Float = 16f, color: String = "#E8EAED", bold: Boolean = false): TextView {
    val t = TextView(this)
    t.text = text
    t.textSize = size
    t.setTextColor(Color.parseColor(color))
    if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
    return t
}

fun Context.pill(text: String, bg: String = "#2A2F3A", size: Float = 16f, onClick: (View) -> Unit): Button {
    val b = Button(this)
    b.text = text
    b.textSize = size
    b.isAllCaps = false
    b.setTextColor(Color.WHITE)
    val g = GradientDrawable()
    g.setColor(Color.parseColor(bg))
    g.cornerRadius = dp(22).toFloat()
    b.background = g
    b.minWidth = 0
    b.minimumWidth = 0
    b.minHeight = 0
    b.minimumHeight = 0
    b.setPadding(dp(14), dp(8), dp(14), dp(8))
    b.setOnClickListener(onClick)
    return b
}

fun Context.field(hint: String, size: Float = 16f, multiline: Boolean = false): EditText {
    val e = EditText(this)
    e.hint = hint
    e.setHintTextColor(Color.parseColor("#6B7280"))
    e.setTextColor(Color.parseColor("#E8EAED"))
    e.textSize = size
    e.background = null
    if (multiline) {
        e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        e.gravity = Gravity.TOP or Gravity.START
    } else {
        e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        e.setSingleLine(true)
    }
    return e
}

fun Context.lp(w: Int = -1, h: Int = -2, top: Int = 0, weight: Float = 0f): LinearLayout.LayoutParams {
    val p = LinearLayout.LayoutParams(w, h, weight)
    p.topMargin = dp(top)
    return p
}

fun Context.roundBg(color: Int, radiusDp: Int): GradientDrawable {
    val g = GradientDrawable()
    g.setColor(color)
    g.cornerRadius = dp(radiusDp).toFloat()
    return g
}
