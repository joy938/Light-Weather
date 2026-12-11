package com.joy.lightnotes

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotesActivity : Activity() {

    private val all = ArrayList<Note>()
    private val shown = ArrayList<Note>()
    private lateinit var search: EditText
    private lateinit var tvCount: TextView
    private lateinit var list: ListView
    private val adapter = NotesAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val frame = FrameLayout(this)
        frame.setBackgroundColor(Color.parseColor("#14161A"))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(32), dp(16), dp(8))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(label("📝 নোটস", 26f, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tvCount = label("", 13f, "#9AA0A6")
        head.addView(tvCount)
        col.addView(head)

        search = field("🔍 খুঁজুন…", 16f)
        search.background = roundBg(Color.parseColor("#1F232A"), 14)
        search.setPadding(dp(14), dp(10), dp(14), dp(10))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { applyFilter() }
            override fun afterTextChanged(s: Editable?) {}
        })
        col.addView(search, lp(top = 12))

        val empty = label("এখনো কোনো নোট নেই\nনিচের ＋ চেপে লেখা শুরু করুন", 15f, "#9AA0A6")
        empty.gravity = Gravity.CENTER
        list = ListView(this)
        list.divider = null
        list.selector = null
        list.clipToPadding = false
        list.setPadding(0, dp(12), 0, dp(90))
        list.adapter = adapter
        list.emptyView = empty
        list.setOnItemClickListener { _, _, pos, _ -> openNote(shown[pos].id) }
        col.addView(list, lp(h = 0, weight = 1f))
        col.addView(empty, lp(top = 40))
        frame.addView(col, FrameLayout.LayoutParams(-1, -1))

        val fab = Button(this)
        fab.text = "＋"
        fab.textSize = 30f
        fab.setTextColor(Color.parseColor("#1A1A1A"))
        fab.background = roundBg(Color.parseColor("#FFB300"), 32)
        fab.setPadding(0, 0, 0, dp(4))
        fab.setOnClickListener { openNote(0L) }
        val fp = FrameLayout.LayoutParams(dp(64), dp(64), Gravity.BOTTOM or Gravity.END)
        fp.setMargins(0, 0, dp(22), dp(26))
        frame.addView(fab, fp)

        setContentView(frame)
    }

    override fun onResume() {
        super.onResume()
        all.clear()
        all.addAll(Store.load(this))
        applyFilter()
    }

    private fun openNote(id: Long) {
        startActivity(Intent(this, EditActivity::class.java).putExtra("id", id))
    }

    private fun applyFilter() {
        val q = search.text.toString().trim().lowercase(Locale.getDefault())
        shown.clear()
        for (n in all) {
            if (q.isEmpty() || n.title.lowercase(Locale.getDefault()).contains(q) ||
                n.body.lowercase(Locale.getDefault()).contains(q)
            ) shown.add(n)
        }
        shown.sortWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updated })
        tvCount.text = all.size.toString() + " টি নোট"
        adapter.notifyDataSetChanged()
    }

    private inner class NotesAdapter : BaseAdapter() {
        override fun getCount(): Int = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int): Long = shown[position].id

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val n = shown[position]
            val wrap = LinearLayout(this@NotesActivity)
            wrap.orientation = LinearLayout.VERTICAL
            wrap.setPadding(0, 0, 0, dp(10))

            val card = LinearLayout(this@NotesActivity)
            card.orientation = LinearLayout.VERTICAL
            card.setPadding(dp(16), dp(12), dp(16), dp(12))
            card.background = roundBg(NoteColors.card(n.color), 16)

            val titleText = (if (n.pinned) "📌 " else "") + (if (n.title.isEmpty()) "(শিরোনাম নেই)" else n.title)
            val tt = label(titleText, 17f, bold = true)
            tt.maxLines = 1
            tt.ellipsize = TextUtils.TruncateAt.END
            card.addView(tt)

            if (n.body.isNotBlank()) {
                val bt = label(n.body.trim(), 14f, "#B8BEC8")
                bt.maxLines = 3
                bt.ellipsize = TextUtils.TruncateAt.END
                card.addView(bt, lp(top = 4))
            }
            val date = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(n.updated))
            card.addView(label(date, 12f, "#7C8594"), lp(top = 6))
            wrap.addView(card)
            return wrap
        }
    }
}
