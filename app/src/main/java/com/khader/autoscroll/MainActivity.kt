package com.khader.autoscroll
import android.app.Activity
import android.content.*
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private lateinit var p: SharedPreferences
    private lateinit var sA: Switch
    private lateinit var sO: Switch
    private fun d(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val ACC = Color.parseColor("#A8C4FF")

    private fun card(parent: LinearLayout, title: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(d(20), d(16), d(20), d(16))
            background = GradientDrawable().apply { cornerRadius = d(24).toFloat(); setColor(Color.parseColor("#1E1E24")) }
        }
        c.addView(TextView(this).apply { text = title; textSize = 20f; setTextColor(Color.WHITE); setTypeface(null, 1) })
        parent.addView(c, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = d(14) })
        return c
    }
    private fun seek(c: LinearLayout, label: String, key: String, def: Int, max: Int, suf: String, min: Int = 0) {
        val t = TextView(this).apply { setTextColor(Color.LTGRAY); textSize = 15f; setPadding(0, d(12), 0, 0) }
        fun upd(v: Int) { t.text = "$label: $v$suf" }
        val s = SeekBar(this).apply {
            this.max = max - min; progress = p.getInt(key, def) - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar?, v: Int, u: Boolean) { p.edit().putInt(key, v + min).apply(); upd(v + min) }
                override fun onStartTrackingTouch(b: SeekBar?) {}
                override fun onStopTrackingTouch(b: SeekBar?) {}
            })
        }
        upd(p.getInt(key, def)); c.addView(t); c.addView(s)
    }
    private fun choice(c: LinearLayout, key: String, def: Int, names: List<String>) {
        val row = LinearLayout(this); val bs = ArrayList<Button>()
        fun paint() { bs.forEachIndexed { i, b -> val on = p.getInt(key, def) == i
            b.setBackgroundColor(if (on) ACC else Color.parseColor("#2A2A32")); b.setTextColor(if (on) Color.parseColor("#0B2A6B") else Color.WHITE) } }
        names.forEachIndexed { i, n ->
            val b = Button(this).apply { text = n; textSize = 13f; setOnClickListener { p.edit().putInt(key, i).apply(); paint() } }
            bs.add(b); row.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        paint(); c.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
    }
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = getSharedPreferences("p", 0)
        window.statusBarColor = Color.parseColor("#111114"); window.navigationBarColor = Color.parseColor("#111114")
        val root = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#111114")); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(16), d(40), d(16), d(24)) }
        root.addView(col); setContentView(root)

        val c1 = card(col, "الأذونات المطلوبة")
        sA = Switch(this).apply { text = "إذن خدمة تسهيلات الاستخدام"; setTextColor(Color.LTGRAY); setPadding(0, d(14), 0, d(6))
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
        sO = Switch(this).apply { text = "إذن النافذة العائمة"; setTextColor(Color.LTGRAY); setPadding(0, d(10), 0, d(6))
            setOnClickListener { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) } }
        c1.addView(sA); c1.addView(sO)

        val c2 = card(col, "التفضيلات")
        seek(c2, "سرعة التمرير", "speed", 50, 100, "")
        seek(c2, "عتامة لوحة التحكم", "alpha", 40, 100, "%")
        c2.addView(TextView(this).apply { text = "نمط التوقف"; setTextColor(Color.LTGRAY); setPadding(0, d(14), 0, 0) })
        choice(c2, "mode", 2, listOf("وقت عشوائي", "وقت ثابت", "بدون توقف"))
        seek(c2, "مدة التوقف الثابت", "pause", 2, 10, " ث", 1)

        val c3 = card(col, "ميزات إضافية")
        c3.addView(TextView(this).apply { text = "اتجاه التمرير"; setTextColor(Color.LTGRAY); setPadding(0, d(14), 0, 0) })
        choice(c3, "dir", 0, listOf("للأسفل ⬇", "للأعلى ⬆"))
        seek(c3, "إيقاف تلقائي بعد (0 = بدون)", "timer", 0, 120, " دقيقة")

        col.addView(Button(this).apply {
            text = "ابدأ"; textSize = 20f; setTextColor(Color.parseColor("#0B2A6B"))
            background = GradientDrawable().apply { cornerRadius = d(40).toFloat(); setColor(ACC) }
            setOnClickListener { start() }
        }, LinearLayout.LayoutParams(-1, d(60)))
        col.addView(TextView(this).apply { text = "المطور: خضر أبو صالحة"; setTextColor(Color.GRAY); gravity = Gravity.CENTER; setPadding(0, d(24), 0, 0) })
    }
    private fun start() {
        val s = ScrollService.inst
        if (s == null) { Toast.makeText(this, "فعّل خدمة تسهيلات الاستخدام أولاً", Toast.LENGTH_LONG).show(); return }
        if (!Settings.canDrawOverlays(this)) { Toast.makeText(this, "فعّل إذن النافذة العائمة أولاً", Toast.LENGTH_LONG).show(); return }
        s.showPanel(); s.toggle(true); moveTaskToBack(true)
    }
    override fun onResume() {
        super.onResume()
        sA.isChecked = ScrollService.inst != null; sO.isChecked = Settings.canDrawOverlays(this)
    }
}
