package com.joy.lightweather

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeatherWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH = "com.joy.lightweather.WIDGET_REFRESH"

        fun render(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, WeatherWidget::class.java))
            if (ids.isEmpty()) {
                WeatherJobService.cancel(ctx)
                return
            }
            WeatherJobService.schedule(ctx)
            mgr.updateAppWidget(ids, build(ctx))
        }

        private fun build(ctx: Context): RemoteViews {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_weather)
            val s = Repo.snap(ctx)
            val f = Repo.useF(ctx)
            if (s == null) {
                rv.setTextViewText(R.id.w_city, Repo.selected(ctx).name)
                rv.setTextViewText(R.id.w_desc, "লোড হচ্ছে… 🔄 চাপুন")
                rv.setTextViewText(R.id.w_range, "")
                rv.setTextViewText(R.id.w_updated, "")
            } else {
                val today = s.days.firstOrNull()
                rv.setTextViewText(R.id.w_emoji, Wx.emoji(s.code, s.isDay))
                rv.setTextViewText(R.id.w_temp, Repo.t(s.temp, f))
                rv.setTextViewText(R.id.w_city, s.city.removePrefix("📍 "))
                rv.setTextViewText(R.id.w_desc, Wx.desc(s.code))
                if (today != null) {
                    rv.setTextViewText(
                        R.id.w_range,
                        Repo.t(today.max, f) + " / " + Repo.t(today.min, f) + "   💧" + today.pop + "%"
                    )
                }
                val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(s.ts))
                rv.setTextViewText(R.id.w_updated, "আপডেট: $time")
                rv.setInt(R.id.w_root, "setBackgroundResource", Wx.widgetBg(s.code, s.isDay))
            }
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.w_root, open)
            val refresh = PendingIntent.getBroadcast(
                ctx, 1, Intent(ctx, WeatherWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.w_refresh, refresh)
            return rv
        }
    }

    override fun onEnabled(context: Context) {
        WeatherJobService.schedule(context)
    }

    override fun onDisabled(context: Context) {
        WeatherJobService.cancel(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        render(context)
        refreshAsync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAsync(context)
    }

    private fun refreshAsync(context: Context) {
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                Repo.fetchAndCache(app)
                render(app)
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }.start()
    }
}
