package com.joy.lightweather

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** তথ্য আসে Open-Meteo থেকে (ফ্রি, কোনো API key লাগে না)। */
object Repo {

    class City(val name: String, val lat: Double, val lon: Double)
    class Hour(val h: Int, val temp: Double, val code: Int, val isDay: Boolean, val pop: Int)
    class Day(
        val date: String, val code: Int, val max: Double, val min: Double, val pop: Int,
        val uv: Double, val sunrise: String, val sunset: String
    )

    class Snap(
        val city: String, val ts: Long,
        val temp: Double, val feels: Double, val humidity: Int,
        val wind: Double, val gust: Double, val windDir: Int,
        val pressure: Double, val code: Int, val isDay: Boolean, val cloud: Int,
        val visKm: Double, val aqi: Int, val pm25: Double,
        val hours: List<Hour>, val days: List<Day>
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("wx", Context.MODE_PRIVATE)

    // ---------- শহর ----------
    fun cities(ctx: Context): ArrayList<City> {
        val out = ArrayList<City>()
        val s = prefs(ctx).getString("cities", null)
        if (s != null) {
            try {
                val a = JSONArray(s)
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    out.add(City(o.getString("n"), o.getDouble("a"), o.getDouble("o")))
                }
            } catch (_: Exception) { }
        }
        if (out.isEmpty()) {
            out.add(City("চট্টগ্রাম", 22.3569, 91.7832))
            out.add(City("ঢাকা", 23.8103, 90.4125))
        }
        return out
    }

    private fun saveCities(ctx: Context, list: List<City>, sel: Int) {
        val a = JSONArray()
        for (c in list) {
            val o = JSONObject()
            o.put("n", c.name); o.put("a", c.lat); o.put("o", c.lon)
            a.put(o)
        }
        prefs(ctx).edit().putString("cities", a.toString()).putInt("sel", sel).apply()
    }

    fun selectedIndex(ctx: Context): Int =
        prefs(ctx).getInt("sel", 0).coerceIn(0, cities(ctx).size - 1)

    fun selected(ctx: Context): City = cities(ctx)[selectedIndex(ctx)]

    fun select(ctx: Context, idx: Int) {
        saveCities(ctx, cities(ctx), idx)
    }

    fun addCity(ctx: Context, c: City) {
        val list = cities(ctx)
        list.removeAll { it.name == c.name }
        list.add(c)
        saveCities(ctx, list, list.size - 1)
    }

    fun removeCity(ctx: Context, idx: Int) {
        val list = cities(ctx)
        if (list.size <= 1 || idx !in list.indices) return
        var sel = selectedIndex(ctx)
        list.removeAt(idx)
        if (sel >= idx && sel > 0) sel--
        saveCities(ctx, list, sel.coerceIn(0, list.size - 1))
    }

    // ---------- ইউনিট ----------
    fun useF(ctx: Context): Boolean = prefs(ctx).getBoolean("f", false)
    fun setUseF(ctx: Context, v: Boolean) { prefs(ctx).edit().putBoolean("f", v).apply() }

    fun t(c: Double, f: Boolean): String {
        val v = if (f) c * 9.0 / 5.0 + 32.0 else c
        return Math.round(v).toString() + "°"
    }

    // ---------- নেটওয়ার্ক ----------
    private fun http(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "LightWeather/1.0")
        try {
            if (c.responseCode != 200) throw IOException("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    fun geocode(q: String): List<City> {
        val out = ArrayList<City>()
        val u = "https://geocoding-api.open-meteo.com/v1/search?name=" +
            URLEncoder.encode(q, "UTF-8") + "&count=8&language=bn&format=json"
        val o = JSONObject(http(u))
        val r = o.optJSONArray("results") ?: return out
        for (i in 0 until r.length()) {
            val x = r.getJSONObject(i)
            val parts = ArrayList<String>()
            parts.add(x.optString("name"))
            val a1 = x.optString("admin1", "")
            if (a1.isNotEmpty() && a1 != x.optString("name")) parts.add(a1)
            val co = x.optString("country", "")
            if (co.isNotEmpty()) parts.add(co)
            out.add(City(parts.joinToString(", "), x.getDouble("latitude"), x.getDouble("longitude")))
        }
        return out
    }

    fun fetchAndCache(ctx: Context): Boolean {
        val c = selected(ctx)
        return try {
            val fu = "https://api.open-meteo.com/v1/forecast?latitude=${c.lat}&longitude=${c.lon}" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code," +
                "cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
                "&hourly=temperature_2m,precipitation_probability,weather_code,is_day,visibility" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset," +
                "uv_index_max,precipitation_probability_max" +
                "&timezone=auto&forecast_days=7&wind_speed_unit=kmh"
            val w = JSONObject(http(fu))
            var a: JSONObject? = null
            try {
                a = JSONObject(
                    http(
                        "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${c.lat}&longitude=${c.lon}" +
                            "&current=us_aqi,pm2_5&timezone=auto"
                    )
                )
            } catch (_: Exception) { }
            val o = JSONObject()
            o.put("w", w)
            if (a != null) o.put("a", a)
            o.put("ts", System.currentTimeMillis())
            o.put("lat", c.lat)
            o.put("lon", c.lon)
            prefs(ctx).edit().putString("cache", o.toString()).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- ক্যাশ থেকে পড়া ----------
    fun snap(ctx: Context): Snap? {
        val str = prefs(ctx).getString("cache", null) ?: return null
        return try {
            val o = JSONObject(str)
            val c = selected(ctx)
            if (Math.abs(o.optDouble("lat") - c.lat) > 1e-6 || Math.abs(o.optDouble("lon") - c.lon) > 1e-6) null
            else parse(o, c.name)
        } catch (e: Exception) {
            null
        }
    }

    private fun parse(o: JSONObject, city: String): Snap {
        val w = o.getJSONObject("w")
        val cur = w.getJSONObject("current")
        val hr = w.getJSONObject("hourly")
        val dl = w.getJSONObject("daily")

        val times = hr.getJSONArray("time")
        val curKey = cur.getString("time").substring(0, 13)
        var idx = 0
        for (i in 0 until times.length()) {
            if (times.getString(i).startsWith(curKey)) { idx = i; break }
        }
        val temps = hr.getJSONArray("temperature_2m")
        val pops = hr.optJSONArray("precipitation_probability")
        val codes = hr.getJSONArray("weather_code")
        val days = hr.optJSONArray("is_day")
        val vis = hr.optJSONArray("visibility")

        val hours = ArrayList<Hour>()
        for (i in idx until minOf(idx + 24, times.length())) {
            hours.add(
                Hour(
                    times.getString(i).substring(11, 13).toInt(),
                    temps.optDouble(i, 0.0), codes.optInt(i, 0),
                    (days?.optInt(i, 1) ?: 1) == 1, pops?.optInt(i, 0) ?: 0
                )
            )
        }

        val dt = dl.getJSONArray("time")
        val dc = dl.getJSONArray("weather_code")
        val dmax = dl.getJSONArray("temperature_2m_max")
        val dmin = dl.getJSONArray("temperature_2m_min")
        val dsr = dl.getJSONArray("sunrise")
        val dss = dl.getJSONArray("sunset")
        val duv = dl.optJSONArray("uv_index_max")
        val dpop = dl.optJSONArray("precipitation_probability_max")
        val dayList = ArrayList<Day>()
        for (i in 0 until dt.length()) {
            dayList.add(
                Day(
                    dt.getString(i), dc.optInt(i, 0), dmax.optDouble(i, 0.0), dmin.optDouble(i, 0.0),
                    dpop?.optInt(i, 0) ?: 0, duv?.optDouble(i, 0.0) ?: 0.0,
                    dsr.optString(i, ""), dss.optString(i, "")
                )
            )
        }

        val acur = o.optJSONObject("a")?.optJSONObject("current")
        val aqi = acur?.optInt("us_aqi", -1) ?: -1
        val pm = acur?.optDouble("pm2_5", 0.0) ?: 0.0

        return Snap(
            city, o.optLong("ts", 0L),
            cur.optDouble("temperature_2m", 0.0), cur.optDouble("apparent_temperature", 0.0),
            cur.optInt("relative_humidity_2m", 0),
            cur.optDouble("wind_speed_10m", 0.0), cur.optDouble("wind_gusts_10m", 0.0),
            cur.optInt("wind_direction_10m", 0),
            cur.optDouble("pressure_msl", 0.0), cur.optInt("weather_code", 0),
            cur.optInt("is_day", 1) == 1, cur.optInt("cloud_cover", 0),
            (vis?.optDouble(idx, 10000.0) ?: 10000.0) / 1000.0, aqi, pm,
            hours, dayList
        )
    }
}
