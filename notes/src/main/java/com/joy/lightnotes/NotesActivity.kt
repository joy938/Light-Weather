package com.joy.lightnotes

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Bundle
import android.os.CancellationSignal
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotesActivity : Activity() {

    private val all = ArrayList<Note>()
    private val shown = ArrayList<Note>()
    private lateinit var search: EditText
    private lateinit var tvCount: TextView
    private lateinit var btnLock: Button
    private lateinit var list: ListView
    private lateinit var lockOverlay: LinearLayout
    private lateinit var etUnlockPass: EditText
    private lateinit var btnBioUnlock: Button
    private val adapter = NotesAdapter()

    private var unlocked = false

    private val prefs by lazy { getSharedPreferences("lightnotes_lock", Context.MODE_PRIVATE) }
    private fun isLockEnabled(): Boolean = prefs.getBoolean("lock_enabled", false)
    private fun getSavedPass(): String = prefs.getString("lock_pass", "") ?: ""
    private fun isBioEnabled(): Boolean = prefs.getBoolean("bio_enabled", true)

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
        head.addView(
            label("📝 Light Notes", 26f, bold = true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        tvCount = label("", 13f, "#9AA0A6")
        head.addView(tvCount)

        btnLock = pill("🔓", "#232832", 14f) { showLockSettingsDialog() }
        val lockLp = LinearLayout.LayoutParams(-2, -2)
        lockLp.leftMargin = dp(8)
        head.addView(btnLock, lockLp)
        col.addView(head)

        search = field("🔍 নোট খুঁজুন...", 16f)
        search.background = roundBg(Color.parseColor("#1F232A"), 14)
        search.setPadding(dp(14), dp(10), dp(14), dp(10))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { applyFilter() }
            override fun afterTextChanged(s: Editable?) {}
        })
        col.addView(search, lp(top = 12))

        val empty = label("কোনো নোট নেই\nনিচের + বাটনে চাপ দিয়ে নতুন নোট লিখুন", 15f, "#9AA0A6")
        empty.gravity = Gravity.CENTER
        list = ListView(this)
        list.divider = null
        list.selector = ColorDrawable(Color.TRANSPARENT)
        list.clipToPadding = false
        list.setPadding(0, dp(12), 0, dp(90))
        list.adapter = adapter
        list.emptyView = empty
        list.setOnItemClickListener { _, _, pos, _ -> openNote(shown[pos].id) }
        col.addView(list, lp(h = 0, weight = 1f))
        col.addView(empty, lp(top = 40))
        frame.addView(col, FrameLayout.LayoutParams(-1, -1))

        val fab = Button(this)
        fab.text = "+"
        fab.textSize = 30f
        fab.setTextColor(Color.parseColor("#1A1A1A"))
        fab.background = roundBg(Color.parseColor("#FFB300"), 32)
        fab.setPadding(0, 0, 0, dp(4))
        fab.setOnClickListener { openNote(0L) }
        val fp = FrameLayout.LayoutParams(dp(64), dp(64), Gravity.BOTTOM or Gravity.END)
        fp.setMargins(0, 0, dp(22), dp(26))
        frame.addView(fab, fp)

        // Lock Overlay
        lockOverlay = LinearLayout(this)
        lockOverlay.orientation = LinearLayout.VERTICAL
        lockOverlay.gravity = Gravity.CENTER
        lockOverlay.setBackgroundColor(Color.parseColor("#14161A"))
        lockOverlay.setPadding(dp(28), dp(28), dp(28), dp(28))

        lockOverlay.addView(label("🔒 Light Notes লক করা আছে", 20f, "#F8FAFC", bold = true))

        etUnlockPass = field("পাসওয়ার্ড দিন", 16f)
        etUnlockPass.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        etUnlockPass.background = roundBg(Color.parseColor("#1F232A"), 14)
        etUnlockPass.setPadding(dp(14), dp(12), dp(14), dp(12))
        lockOverlay.addView(etUnlockPass, lp(top = 18))

        val btnUnlock = pill("আনলক করুন", "#FFB300", 15f) {
            val entered = etUnlockPass.text.toString()
            if (entered == getSavedPass()) {
                unlockSuccess()
            } else {
                Toast.makeText(this, "ভুল পাসওয়ার্ড!", Toast.LENGTH_SHORT).show()
            }
        }
        btnUnlock.setTextColor(Color.parseColor("#1A1A1A"))
        lockOverlay.addView(btnUnlock, lp(top = 12))

        btnBioUnlock = pill("👆 ফিঙ্গারপ্রিন্ট দিয়ে আনলক", "#232832", 14f) {
            triggerFingerprint()
        }
        lockOverlay.addView(btnBioUnlock, lp(top = 10))

        frame.addView(lockOverlay, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)

        updateLockIcon()
        if (isLockEnabled()) {
            lockOverlay.visibility = View.VISIBLE
            btnBioUnlock.visibility = if (isBioEnabled() && canUseBiometric()) View.VISIBLE else View.GONE
            if (isBioEnabled() && canUseBiometric()) {
                triggerFingerprint()
            }
        } else {
            unlocked = true
            lockOverlay.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        updateLockIcon()
        if (!isLockEnabled() || unlocked) {
            all.clear()
            all.addAll(Store.load(this))
            applyFilter()
        }
    }

    private fun updateLockIcon() {
        btnLock.text = if (isLockEnabled()) "🔒" else "🔓"
    }

    private fun unlockSuccess() {
        unlocked = true
        etUnlockPass.setText("")
        lockOverlay.visibility = View.GONE
        all.clear()
        all.addAll(Store.load(this))
        applyFilter()
    }

    private fun canUseBiometric(): Boolean {
        val bm = getSystemService(BiometricManager::class.java) ?: return false
        return bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun triggerFingerprint() {
        if (!canUseBiometric()) return
        val prompt = BiometricPrompt.Builder(this)
            .setTitle("Light Notes আনলক")
            .setSubtitle("নোট দেখতে ফিঙ্গারপ্রিন্ট দিন")
            .setNegativeButton("পাসওয়ার্ড ব্যবহার করুন", mainExecutor) { _, _ -> }
            .build()

        prompt.authenticate(
            CancellationSignal(),
            mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    runOnUiThread { unlockSuccess() }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    // User can still use password box
                }
            }
        )
    }

    private fun showLockSettingsDialog() {
        if (!isLockEnabled()) {
            showSetPasswordDialog(isChanging = false)
        } else {
            val options = arrayOf("পাসওয়ার্ড / ফিঙ্গারপ্রিন্ট পরিবর্তন করুন", "অ্যাপ লক বন্ধ করুন")
            AlertDialog.Builder(this)
                .setTitle("অ্যাপ লক সেটিংস")
                .setItems(options) { _, which ->
                    if (which == 0) {
                        showSetPasswordDialog(isChanging = true)
                    } else {
                        prefs.edit()
                            .putBoolean("lock_enabled", false)
                            .remove("lock_pass")
                            .apply()
                        unlocked = true
                        updateLockIcon()
                        Toast.makeText(this, "অ্যাপ লক বন্ধ করা হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("বাতিল", null)
                .show()
        }
    }

    private fun showSetPasswordDialog(isChanging: Boolean) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(12), dp(20), dp(4))

        val etPass = EditText(this)
        etPass.hint = "নতুন পাসওয়ার্ড বা পিন লিখুন"
        etPass.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        box.addView(etPass)

        val cbBio = CheckBox(this)
        cbBio.text = "ফিঙ্গারপ্রিন্ট লকও চালু রাখুন"
        cbBio.isChecked = isBioEnabled()
        cbBio.isEnabled = canUseBiometric()
        box.addView(cbBio)

        AlertDialog.Builder(this)
            .setTitle(if (isChanging) "লক আপডেট করুন" else "পাসওয়ার্ড ও ফিঙ্গারপ্রিন্ট সেট করুন")
            .setView(box)
            .setPositiveButton("সেভ করুন") { _, _ ->
                val p = etPass.text.toString().trim()
                if (p.length < 4) {
                    Toast.makeText(this, "কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                prefs.edit()
                    .putBoolean("lock_enabled", true)
                    .putString("lock_pass", p)
                    .putBoolean("bio_enabled", cbBio.isChecked)
                    .apply()
                unlocked = true
                updateLockIcon()
                Toast.makeText(this, "লক চালু হয়েছে!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("বাতিল", null)
            .show()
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
        tvCount.text = all.size.toString() + " টি"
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

            val titleText = (if (n.pinned) "📌 " else "") + (if (n.title.isEmpty()) "(শিরোনামহীন)" else n.title)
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
