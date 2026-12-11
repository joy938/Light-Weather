package com.joy.lightnotes

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class EditActivity : Activity() {

    private lateinit var rootView: LinearLayout
    private lateinit var etTitle: EditText
    private lateinit var etBody: EditText
    private lateinit var tvInfo: TextView
    private lateinit var btnPin: Button

    private var notes = ArrayList<Note>()
    private var note: Note? = null
    private var pinned = false
    private var colorIdx = 0
    private var deleted = false
    private val ui = Handler(Looper.getMainLooper())
    private val autosave = Runnable { persist() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notes = Store.load(this)
        val id = intent.getLongExtra("id", 0L)
        note = notes.firstOrNull { it.id == id }
        pinned = note?.pinned ?: false
        colorIdx = note?.color ?: 0

        rootView = LinearLayout(this)
        rootView.orientation = LinearLayout.VERTICAL
        rootView.setPadding(dp(14), dp(28), dp(14), dp(10))
        rootView.setBackgroundColor(NoteColors.editor(colorIdx))

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.addView(pill("←", "#2A2F3A", 18f) { finish() })
        val spacer = android.view.View(this)
        bar.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))
        btnPin = pill(if (pinned) "📌" else "📍", "#2A2F3A", 16f) { togglePin() }
        bar.addView(btnPin)
        bar.addView(pill("🎨", "#2A2F3A", 16f) { pickColor() }, lp(w = -2).also { it.marginStart = dp(8) })
        bar.addView(pill("⤴", "#2A2F3A", 16f) { share() }, lp(w = -2).also { it.marginStart = dp(8) })
        bar.addView(pill("🗑", "#5A2A2A", 16f) { confirmDelete() }, lp(w = -2).also { it.marginStart = dp(8) })
        rootView.addView(bar)

        etTitle = field("শিরোনাম", 22f)
        etTitle.setTypeface(etTitle.typeface, android.graphics.Typeface.BOLD)
        etTitle.setText(note?.title ?: "")
        rootView.addView(etTitle, lp(top = 10))

        etBody = field("এখানে লিখুন…", 17f, multiline = true)
        etBody.setText(note?.body ?: "")
        rootView.addView(etBody, lp(h = 0, top = 2, weight = 1f))

        tvInfo = label("", 12f, "#7C8594")
        rootView.addView(tvInfo, lp(top = 4))
        setContentView(rootView)
        updateInfo()

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                updateInfo()
                ui.removeCallbacks(autosave)
                ui.postDelayed(autosave, 1500)
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        etTitle.addTextChangedListener(watcher)
        etBody.addTextChangedListener(watcher)

        if (note == null) {
            etBody.requestFocus()
        }
    }

    private fun updateInfo() {
        val b = etBody.text.toString()
        val words = b.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
        tvInfo.text = "$words শব্দ  •  ${b.length} অক্ষর  •  নিজে নিজেই সেভ হয়"
    }

    private fun togglePin() {
        pinned = !pinned
        btnPin.text = if (pinned) "📌" else "📍"
        persist()
    }

    private fun pickColor() {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        row.setPadding(dp(8), dp(20), dp(8), dp(12))
        var dialog: AlertDialog? = null
        for (i in 0 until NoteColors.count) {
            val b = Button(this)
            b.background = roundBg(NoteColors.card(i), 24)
            if (i == colorIdx) b.text = "✓"
            b.setTextColor(Color.WHITE)
            b.setOnClickListener {
                colorIdx = i
                rootView.setBackgroundColor(NoteColors.editor(i))
                persist()
                dialog?.dismiss()
            }
            val p = LinearLayout.LayoutParams(dp(44), dp(44))
            p.setMargins(dp(5), 0, dp(5), 0)
            row.addView(b, p)
        }
        dialog = AlertDialog.Builder(this).setTitle("রং বাছুন").setView(row).setNegativeButton("বন্ধ", null).show()
    }

    private fun share() {
        val t = etTitle.text.toString().trim()
        val b = etBody.text.toString().trim()
        val i = Intent(Intent.ACTION_SEND)
        i.type = "text/plain"
        i.putExtra(Intent.EXTRA_TEXT, if (t.isEmpty()) b else "$t\n\n$b")
        startActivity(Intent.createChooser(i, "শেয়ার করুন"))
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("নোটটি মুছে ফেলবেন?")
            .setPositiveButton("মুছুন") { _, _ ->
                deleted = true
                ui.removeCallbacks(autosave)
                note?.let { notes.remove(it) }
                Store.save(this, notes)
                finish()
            }
            .setNegativeButton("না", null)
            .show()
    }

    private fun persist() {
        if (deleted) return
        val t = etTitle.text.toString().trim()
        val b = etBody.text.toString().trimEnd()
        val now = System.currentTimeMillis()
        if (t.isEmpty() && b.isBlank()) {
            note?.let {
                notes.remove(it)
                Store.save(this, notes)
                note = null
            }
            return
        }
        var n = note
        if (n == null) {
            n = Note(now, t, b, now, pinned, colorIdx)
            notes.add(n)
            note = n
        } else {
            if (n.title == t && n.body == b && n.pinned == pinned && n.color == colorIdx) return
            n.title = t
            n.body = b
            n.pinned = pinned
            n.color = colorIdx
            n.updated = now
        }
        Store.save(this, notes)
    }

    override fun onPause() {
        super.onPause()
        ui.removeCallbacks(autosave)
        persist()
    }
}
