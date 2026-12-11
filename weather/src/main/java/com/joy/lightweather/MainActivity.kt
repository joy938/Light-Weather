package com.joy.lightweather

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private lateinit var tvCity: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnUnit: Button
    private lateinit var content: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private var loading = false
    private var useF = false
    private val reqLoc = 7

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        useF = Repo.useF(this)

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(android.graphics.Color.parseColor("#2E86DE"))
        root.setPadding(dp(16), dp(30), dp(16), dp(8))

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        tvCity = label("…", 20f, bold = true)
        tvCity.maxLines = 1
        tvCity.ellipsize = TextUtils.TruncateAt.END
        tvCity.setOnClickListener { showCities() }
        bar.addView(tvCity, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        btnUnit = pill(if (useF) "°F" else "°C") { toggleUnit() }
        bar.addView(btnUnit)
        val rb = pill("🔄") { refresh() }
        val rp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rp.marginStart = dp(8)
        bar.addView(rb, rp)
        root.addView(bar)

        tvStatus = label("", 12f, "#CCFFFFFF")
        root.addView(tvStatus, lp(top = 4))

        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, 0, 0, dp(20))
        scroll.addView(content)
        root.addView(scroll, lp(h = 0, top = 8, weight = 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val s = Repo.snap(this)
        if (s != null) show(s, false)
        else tvCity.text = "📍 " + Repo.selected(this).name + " ▾"
        val stale = s == null || System.currentTimeMillis() - s.ts > 15 * 60 * 1000
        if (stale) refresh()
        WeatherWidget.render(this)
    }

    // ---------- রিফ্রেশ ----------
    private fun refresh() {
        if (loading) return
        loading = true
        tvStatus.text = "আপডেট হচ্ছে…"
        val app = applicationContext
        Thread {
            val ok = Repo.fetchAndCache(app)
            main.post {
                loading = false
                val s = Repo.snap(app)
                if (s != null) {
                    show(s, !ok)
                } else {
                    tvCity.text = "📍 " + Repo.selected(app).name + " ▾"
                    tvStatus.text = "ইন্টারনেট সংযোগ চেক করে 🔄 চাপুন"
                }
                WeatherWidget.render(app)
            }
        }.start()
    }

    private fun toggleUnit() {
        useF = !useF
        Repo.setUseF(this, useF)
        btnUnit.text = if (useF) "°F" else "°C"
        val s = Repo.snap(this)
        if (s != null) show(s, false)
        WeatherWidget.render(this)
    }

    // ---------- ছবি আঁকা ----------
    private fun show(s: Repo.Snap, offline: Boolean) {
        val c = Wx.bg(s.code, s.isDay)
        root.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(c[0], c[1]))
        tvCity.text = "📍 " + s.city.removePrefix("📍 ") + " ▾"
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(s.ts))
        tvStatus.text = if (offline) "অফলাইন — পুরনো তথ্য ($time)" else "আপডেট: $time"
        content.removeAllViews()
        val today = s.days.firstOrNull()

        // মূল কার্ড
        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.VERTICAL
        hero.gravity = Gravity.CENTER_HORIZONTAL
        hero.setPadding(0, dp(8), 0, dp(8))
        val e = label(Wx.emoji(s.code, s.isDay), 64f)
        e.gravity = Gravity.CENTER
        hero.addView(e, lp())
        val tt = label(Repo.t(s.temp, useF), 76f, bold = true)
        tt.gravity = Gravity.CENTER
        hero.addView(tt, lp())
        val d = label(Wx.desc(s.code), 20f)
        d.gravity = Gravity.CENTER
        hero.addView(d, lp())
        val fl = label("অনুভূত হচ্ছে " + Repo.t(s.feels, useF), 15f, "#DDFFFFFF")
        fl.gravity = Gravity.CENTER
        hero.addView(fl, lp(top = 2))
        if (today != null) {
            val hl = label("সর্বোচ্চ " + Repo.t(today.max, useF) + "   সর্বনিম্ন " + Repo.t(today.min, useF), 16f)
            hl.gravity = Gravity.CENTER
            hero.addView(hl, lp(top = 6))
        }
        content.addView(hero)

        // বিস্তারিত
        val tiles = ArrayList<View>()
        tiles.add(tile("💧 আর্দ্রতা", s.humidity.toString() + "%"))
        tiles.add(tile("💨 বাতাস", Math.round(s.wind).toString() + " কিমি/ঘণ্টা",
            Wx.windDir(s.windDir) + " • দমকা " + Math.round(s.gust)))
        tiles.add(tile("🌡 বায়ুচাপ", Math.round(s.pressure).toString() + " hPa"))
        tiles.add(tile("👁 দৃষ্টিসীমা", String.format(Locale.US, "%.1f", s.visKm) + " কিমি"))
        if (today != null) {
            tiles.add(tile("☀ UV সূচক", String.format(Locale.US, "%.0f", today.uv), Wx.uvLevel(today.uv)))
            tiles.add(tile("🌧 বৃষ্টির সম্ভাবনা", today.pop.toString() + "%", "আজ"))
        }
        tiles.add(tile("☁ মেঘ", s.cloud.toString() + "%"))
        tiles.add(tile("🏭 বায়ুর মান (AQI)", if (s.aqi >= 0) s.aqi.toString() else "—",
            if (s.aqi >= 0) Wx.aqiLevel(s.aqi) + " • PM2.5 " + Math.round(s.pm25) else ""))
        if (today != null) {
            tiles.add(tile("🌅 সূর্যোদয়", Wx.hm(today.sunrise)))
            tiles.add(tile("🌇 সূর্যাস্ত", Wx.hm(today.sunset)))
        }
        var i = 0
        while (i < tiles.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            val p1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            p1.marginEnd = dp(4)
            val p2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            p2.marginStart = dp(4)
            row.addView(tiles[i], p1)
            if (i + 1 < tiles.size) row.addView(tiles[i + 1], p2)
            else row.addView(View(this), p2)
            content.addView(row, lp(top = 8))
            i += 2
        }

        // ঘণ্টাভিত্তিক
        val hc = glass()
        hc.addView(label("🕒 পরের ২৪ ঘণ্টা", 14f, "#DDFFFFFF", true))
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        val hrow = LinearLayout(this)
        hrow.orientation = LinearLayout.HORIZONTAL
        for ((idx, h) in s.hours.withIndex()) {
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            col.setPadding(dp(10), dp(8), dp(10), dp(4))
            col.addView(label(if (idx == 0) "এখন" else Wx.hourLabel(h.h), 12f, "#CCFFFFFF"))
            col.addView(label(Wx.emoji(h.code, h.isDay), 22f), lp(top = 4))
            col.addView(label(Repo.t(h.temp, useF), 16f, bold = true), lp(top = 2))
            col.addView(label(if (h.pop >= 20) "💧" + h.pop + "%" else " ", 11f, "#CCFFFFFF"), lp(top = 2))
            hrow.addView(col)
        }
        hs.addView(hrow)
        hc.addView(hs, lp(top = 6))
        content.addView(hc, lp(top = 12))

        // ৭ দিন
        val dc = glass()
        dc.addView(label("📅 ৭ দিনের পূর্বাভাস", 14f, "#DDFFFFFF", true))
        val names = arrayOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
        val fmtDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        for ((idx, dd) in s.days.withIndex()) {
            val name = when (idx) {
                0 -> "আজ"
                1 -> "আগামীকাল"
                else -> try {
                    val cal = Calendar.getInstance()
                    cal.time = fmtDate.parse(dd.date)!!
                    names[cal.get(Calendar.DAY_OF_WEEK) - 1]
                } catch (_: Exception) { dd.date }
            }
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.addView(label(name, 15f), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f))
            row.addView(label(Wx.emoji(dd.code, true), 20f))
            val pop = label(if (dd.pop >= 10) "  💧" + dd.pop + "%" else "", 12f, "#CCFFFFFF")
            row.addView(pop, LinearLayout.LayoutParams(dp(64), ViewGroup.LayoutParams.WRAP_CONTENT))
            row.addView(label(Repo.t(dd.min, useF), 15f, "#CCFFFFFF"))
            row.addView(label("  " + Repo.t(dd.max, useF), 15f, bold = true))
            dc.addView(row, lp(top = 10))
        }
        content.addView(dc, lp(top = 12))

        val foot = label("তথ্য: Open-Meteo.com", 11f, "#99FFFFFF")
        foot.gravity = Gravity.CENTER
        content.addView(foot, lp(top = 14))
    }

    private fun tile(title: String, value: String, sub: String = ""): View {
        val t = glass()
        t.addView(label(title, 12f, "#CCFFFFFF"))
        t.addView(label(value, 19f, bold = true), lp(top = 4))
        if (sub.isNotEmpty()) t.addView(label(sub, 12f, "#CCFFFFFF"), lp(top = 2))
        return t
    }

    // ---------- শহর ----------
    private fun showCities() {
        val cities = Repo.cities(this)
        val sel = Repo.selectedIndex(this)
        val names = ArrayList<String>()
        for ((i, c) in cities.withIndex()) names.add((if (i == sel) "✓ " else "") + c.name)
        names.add("🔍 শহর খুঁজুন…")
        names.add("📍 আমার বর্তমান অবস্থান")
        val lv = ListView(this)
        lv.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, names)
        val dialog = AlertDialog.Builder(this)
            .setTitle("শহর বাছুন (চেপে ধরলে মুছবে)")
            .setView(lv)
            .setNegativeButton("বন্ধ", null)
            .create()
        lv.setOnItemClickListener { _, _, pos, _ ->
            dialog.dismiss()
            when {
                pos < cities.size -> { Repo.select(this, pos); onResume() }
                pos == cities.size -> searchDialog()
                else -> useGps()
            }
        }
        lv.setOnItemLongClickListener { _, _, pos, _ ->
            if (pos < cities.size && cities.size > 1) {
                dialog.dismiss()
                Repo.removeCity(this, pos)
                onResume()
                showCities()
            }
            true
        }
        dialog.show()
    }

    private fun searchDialog() {
        val et = EditText(this)
        et.hint = "শহরের নাম (বাংলা বা ইংরেজি)"
        et.setSingleLine(true)
        AlertDialog.Builder(this)
            .setTitle("শহর খুঁজুন")
            .setView(et)
            .setPositiveButton("খুঁজুন") { _, _ ->
                val q = et.text.toString().trim()
                if (q.isNotEmpty()) search(q)
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun search(q: String) {
        Toast.makeText(this, "খোঁজা হচ্ছে…", Toast.LENGTH_SHORT).show()
        Thread {
            val res = try { Repo.geocode(q) } catch (e: Exception) { null }
            main.post {
                if (res == null) {
                    Toast.makeText(this, "ইন্টারনেট সংযোগ চেক করুন", Toast.LENGTH_SHORT).show()
                } else if (res.isEmpty()) {
                    Toast.makeText(this, "কোনো শহর পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
                } else {
                    val items = res.map { it.name }.toTypedArray()
                    AlertDialog.Builder(this)
                        .setTitle("শহর বাছুন")
                        .setItems(items) { _, which ->
                            Repo.addCity(this, res[which])
                            onResume()
                        }
                        .show()
                }
            }
        }.start()
    }

    // ---------- GPS ----------
    private fun useGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), reqLoc)
            return
        }
        Toast.makeText(this, "লোকেশন খোঁজা হচ্ছে…", Toast.LENGTH_SHORT).show()
        val lm = getSystemService(LocationManager::class.java)
        var best: Location? = null
        try {
            for (p in lm.getProviders(true)) {
                val l = lm.getLastKnownLocation(p)
                if (l != null && (best == null || l.time > best.time)) best = l
            }
        } catch (_: SecurityException) { }
        if (best != null) {
            gotLocation(best)
            return
        }
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            Toast.makeText(this, "ফোনের লোকেশন চালু করুন", Toast.LENGTH_LONG).show()
            return
        }
        try {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(provider, object : LocationListener {
                override fun onLocationChanged(location: Location) { gotLocation(location) }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(p: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) {}
            }, Looper.getMainLooper())
        } catch (e: SecurityException) {
            Toast.makeText(this, "লোকেশনের অনুমতি লাগবে", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code == reqLoc) {
            if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) useGps()
            else Toast.makeText(this, "লোকেশনের অনুমতি ছাড়া বর্তমান অবস্থান পাওয়া যাবে না", Toast.LENGTH_LONG).show()
        }
    }

    @Suppress("DEPRECATION")
    private fun gotLocation(l: Location) {
        val app = applicationContext
        Thread {
            var name = "আমার অবস্থান"
            try {
                val g = Geocoder(app, Locale("bn"))
                val a = g.getFromLocation(l.latitude, l.longitude, 1)
                if (a != null && a.isNotEmpty()) {
                    val x = a[0]
                    name = x.locality ?: x.subAdminArea ?: x.adminArea ?: name
                }
            } catch (_: Exception) { }
            Repo.addCity(app, Repo.City("📍 $name", l.latitude, l.longitude))
            main.post { onResume() }
        }.start()
    }
}
