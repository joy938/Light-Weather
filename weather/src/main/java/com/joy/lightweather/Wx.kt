package com.joy.lightweather

import android.graphics.Color

/** আবহাওয়া কোড (WMO) → বাংলা বর্ণনা, ইমোজি, রং */
object Wx {
    fun desc(c: Int): String = when (c) {
        0 -> "পরিষ্কার আকাশ"
        1 -> "প্রায় পরিষ্কার"
        2 -> "আংশিক মেঘলা"
        3 -> "মেঘলা"
        45, 48 -> "কুয়াশা"
        51, 53, 55 -> "গুঁড়ি গুঁড়ি বৃষ্টি"
        56, 57 -> "ঠান্ডা গুঁড়ি বৃষ্টি"
        61 -> "হালকা বৃষ্টি"
        63 -> "মাঝারি বৃষ্টি"
        65 -> "ভারী বৃষ্টি"
        66, 67 -> "ঠান্ডা বৃষ্টি"
        71, 73, 75, 77 -> "তুষারপাত"
        80, 81 -> "বৃষ্টির ঝাপটা"
        82 -> "প্রবল বৃষ্টির ঝাপটা"
        85, 86 -> "তুষারের ঝাপটা"
        95 -> "বজ্রসহ বৃষ্টি"
        96, 99 -> "শিলাবৃষ্টিসহ বজ্রঝড়"
        else -> "আবহাওয়া"
    }

    fun emoji(c: Int, day: Boolean): String = when (c) {
        0 -> if (day) "☀️" else "🌙"
        1 -> if (day) "🌤️" else "🌙"
        2 -> if (day) "⛅" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 80, 81 -> "🌦️"
        56, 57, 61, 63, 65, 66, 67, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    // 0 দিন, 1 রাত, 2 বৃষ্টি, 3 বজ্রঝড়
    fun kind(c: Int, day: Boolean): Int = when (c) {
        95, 96, 99 -> 3
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 45, 48 -> 2
        else -> if (day) 0 else 1
    }

    fun bg(c: Int, day: Boolean): IntArray = when (kind(c, day)) {
        3 -> intArrayOf(Color.parseColor("#2B2D42"), Color.parseColor("#5B5F7A"))
        2 -> if (day) intArrayOf(Color.parseColor("#3D5A80"), Color.parseColor("#6B8BA8"))
        else intArrayOf(Color.parseColor("#1B263B"), Color.parseColor("#2F3E55"))
        1 -> if (c >= 2) intArrayOf(Color.parseColor("#1C2833"), Color.parseColor("#34495E"))
        else intArrayOf(Color.parseColor("#0F2027"), Color.parseColor("#2C5364"))
        else -> if (c >= 2) intArrayOf(Color.parseColor("#4A6FA5"), Color.parseColor("#8AA6C1"))
        else intArrayOf(Color.parseColor("#2E86DE"), Color.parseColor("#6DD5FA"))
    }

    fun widgetBg(c: Int, day: Boolean): Int = when (kind(c, day)) {
        3 -> R.drawable.widget_bg_storm
        2 -> R.drawable.widget_bg_rain
        1 -> R.drawable.widget_bg_night
        else -> R.drawable.widget_bg_day
    }

    fun windDir(deg: Int): String {
        val n = arrayOf("উত্তর", "উত্তর-পূর্ব", "পূর্ব", "দক্ষিণ-পূর্ব", "দক্ষিণ", "দক্ষিণ-পশ্চিম", "পশ্চিম", "উত্তর-পশ্চিম")
        return n[(((deg % 360) + 22) / 45) % 8]
    }

    fun uvLevel(u: Double): String = when {
        u < 3 -> "কম"
        u < 6 -> "মাঝারি"
        u < 8 -> "বেশি"
        u < 11 -> "খুব বেশি"
        else -> "ভয়াবহ"
    }

    fun aqiLevel(a: Int): String = when {
        a < 0 -> "—"
        a <= 50 -> "ভালো"
        a <= 100 -> "মোটামুটি"
        a <= 150 -> "সংবেদনশীলদের জন্য ক্ষতিকর"
        a <= 200 -> "অস্বাস্থ্যকর"
        a <= 300 -> "খুব অস্বাস্থ্যকর"
        else -> "বিপজ্জনক"
    }

    fun hm(iso: String): String {
        if (iso.length < 16) return "—"
        val h = iso.substring(11, 13).toInt()
        val m = iso.substring(14, 16)
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:$m " + (if (h < 12) "AM" else "PM")
    }

    fun hourLabel(h: Int): String {
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12 " + (if (h < 12) "AM" else "PM")
    }
}
