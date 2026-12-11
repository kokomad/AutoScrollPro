package com.khader.autoscroll
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.*

class ScrollService : AccessibilityService() {
    companion object { var inst: ScrollService? = null }
    private val h = Handler(Looper.getMainLooper())
    private var running = false
    private var panel: View? = null
    private var btn: TextView? = null
    private lateinit var wm: WindowManager
    private lateinit var p: SharedPreferences

    override fun onServiceConnected() {
        inst = this; wm = getSystemService(WINDOW_SERVICE) as WindowManager
        p = getSharedPreferences("p", 0)
    }
    override fun onUnbind(i: Intent?): Boolean { toggle(false); hidePanel(); inst = null; return super.onUnbind(i) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() { toggle(false) }

    fun toggle(on: Boolean) {
        running = on; h.removeCallbacksAndMessages(null)
        btn?.text = if (on) "⏸" else "▶"
        if (on) {
            val t = p.getInt("timer", 0)
            if (t > 0) h.postDelayed({ toggle(false) }, t * 60000L)
            swipe()
        }
    }
    private fun swipe() {
        if (!running) return
        val m = resources.displayMetrics; val x = m.widthPixels / 2f
        val a = m.heightPixels * 0.72f; val b = m.heightPixels * 0.28f
        val down = p.getInt("dir", 0) == 0
        val path = Path().apply { moveTo(x, if (down) a else b); lineTo(x, if (down) b else a) }
        val dur = (1600 - p.getInt("speed", 50) * 14).toLong().coerceAtLeast(200)
        val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, dur)).build()
        val ok = dispatchGesture(g, object : GestureResultCallback() {
            override fun onCompleted(d: GestureDescription?) { next() }
            override fun onCancelled(d: GestureDescription?) { next() }
        }, null)
        if (!ok) next()
    }
    private fun next() {
        val delay = when (p.getInt("mode", 2)) {
            0 -> (500L..3000L).random()
            1 -> p.getInt("pause", 2) * 1000L
            else -> 50L
        }
        h.postDelayed({ if (running) swipe() }, delay)
    }

    fun showPanel() {
        if (panel != null) return
        val d = resources.displayMetrics.density
        val bg = GradientDrawable().apply {
            cornerRadius = 40 * d; setColor(Color.parseColor("#1C1C22"))
            alpha = p.getInt("alpha", 40) * 255 / 100 + 60
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = bg; setPadding((8*d).toInt(), (4*d).toInt(), (8*d).toInt(), (4*d).toInt()) }
        val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START; lp.x = 40; lp.y = 300
        fun tv(t: String, f: () -> Unit) = TextView(this).apply {
            text = t; textSize = 22f; setTextColor(Color.parseColor("#A8C4FF"))
            setPadding((12*d).toInt(), (8*d).toInt(), (12*d).toInt(), (8*d).toInt()); setOnClickListener { f() }
        }
        val handle = tv("⠿") {}
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0
        handle.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y }
                MotionEvent.ACTION_MOVE -> { lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt(); wm.updateViewLayout(row, lp) }
            }; true
        }
        btn = tv("▶") { toggle(!running) }
        row.addView(handle); row.addView(btn)
        row.addView(tv("⇅") { p.edit().putInt("dir", 1 - p.getInt("dir", 0)).apply(); Toast.makeText(this, if (p.getInt("dir", 0) == 0) "للأسفل" else "للأعلى", Toast.LENGTH_SHORT).show() })
        row.addView(tv("✕") { toggle(false); hidePanel() })
        wm.addView(row, lp); panel = row
    }
    fun hidePanel() { panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }; panel = null; btn = null }
}
