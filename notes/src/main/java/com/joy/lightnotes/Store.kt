package com.joy.lightnotes

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Note(
    var id: Long,
    var title: String,
    var body: String,
    var updated: Long,
    var pinned: Boolean,
    var color: Int
)

object NoteColors {
    private val card = arrayOf("#1F232A", "#4A3F1A", "#1E3A2B", "#1E3350", "#4A2336", "#35284F")
    private val editor = arrayOf("#14161A", "#2A2410", "#10261A", "#0F1F36", "#2E1220", "#1F1633")
    val count: Int get() = card.size
    fun card(i: Int): Int = Color.parseColor(card[i.coerceIn(0, card.size - 1)])
    fun editor(i: Int): Int = Color.parseColor(editor[i.coerceIn(0, editor.size - 1)])
}

/** নোটগুলো ফোনের ভেতরে একটা JSON ফাইলে জমা থাকে (ইন্টারনেট লাগে না)। */
object Store {
    private fun file(ctx: Context) = File(ctx.filesDir, "notes.json")

    fun load(ctx: Context): ArrayList<Note> {
        val out = ArrayList<Note>()
        val f = file(ctx)
        if (!f.exists()) return out
        try {
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Note(
                        o.getLong("id"), o.optString("title", ""), o.optString("body", ""),
                        o.optLong("updated", 0L), o.optBoolean("pinned", false), o.optInt("color", 0)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun save(ctx: Context, list: List<Note>) {
        val arr = JSONArray()
        for (n in list) {
            val o = JSONObject()
            o.put("id", n.id)
            o.put("title", n.title)
            o.put("body", n.body)
            o.put("updated", n.updated)
            o.put("pinned", n.pinned)
            o.put("color", n.color)
            arr.put(o)
        }
        val tmp = File(ctx.filesDir, "notes.json.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(file(ctx))
    }
}
