package io.github.luffy016.roottoreal.focus

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import io.github.luffy016.roottoreal.RtrApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * BLOCK//IT enforcement (08-block-it §4.2). Receives window-state events only, with window content
 * retrieval off: it learns which package came to the front and nothing else.
 * The block screen is an accessibility overlay drawn by this service, so no background activity launch is needed.
 */
class BlockItService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var overlay: LinearLayout? = null
    private val lastLogged = HashMap<String, Long>()
    private val bypassed = HashSet<String>() // Normal mode: allowed after the deliberate hold, for this session only
    private var bypassSession = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        val f = Focus.active(this)
        // Enforcement ends exactly at endAt even if the end alarm is late (08 §4.2).
        if (f == null || !f.running() ) { hide(); return }
        if (f.id != bypassSession) { bypassed.clear(); bypassSession = f.id }
        if (pkg !in f.apps || pkg in bypassed) { hide(); return }
        show(f, pkg)
        val now = System.currentTimeMillis()
        if (now - (lastLogged[pkg] ?: 0) > 30_000) { // one log per app per 30 s
            lastLogged[pkg] = now
            scope.launch { (application as RtrApp).repo.logBlock(f.id, pkg, "blocked") }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun show(f: ActiveFocus, pkg: String) {
        if (overlay != null) return
        val label = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        val minutes = ((f.endAt - System.currentTimeMillis()) / 60_000) + 1
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.parseColor("#F20B0D10")); setPadding(64, 64, 64, 64)
        }
        fun text(s: String, size: Float, color: String) = TextView(this).apply { text = s; textSize = size; setTextColor(Color.parseColor(color)); gravity = Gravity.CENTER; setPadding(0, 12, 0, 12) }
        box.addView(text("BLOCK//IT", 14f, "#3DDC84"))
        box.addView(text("$label is blocked", 24f, "#E6E8EB"))
        box.addView(text("$minutes min of focus left", 16f, "#9AA3AD"))
        box.addView(Button(this).apply { text = "Go home"; setOnClickListener { hide(); performGlobalAction(GLOBAL_ACTION_HOME) } })
        // The phone is never blocked: emergencies always stay one tap away (08 §5).
        box.addView(Button(this).apply {
            text = "Phone"
            setOnClickListener { hide(); startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        })
        if (f.mode == FocusMode.NORMAL) box.addView(Button(this).apply {
            text = "Hold 5 s to open anyway"
            var downAt = 0L
            setOnTouchListener { _, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> downAt = System.currentTimeMillis()
                    MotionEvent.ACTION_UP -> if (System.currentTimeMillis() - downAt >= 5_000) {
                        bypassed += pkg; hide()
                        scope.launch { (application as RtrApp).repo.logBlock(f.id, pkg, "bypassed") }
                    }
                }
                true
            }
        })
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT,
        )
        getSystemService(WindowManager::class.java).addView(box, params)
        overlay = box
    }

    private fun hide() {
        overlay?.let { runCatching { getSystemService(WindowManager::class.java).removeView(it) } }
        overlay = null
    }

    override fun onInterrupt() = hide()
    override fun onDestroy() { hide(); super.onDestroy() }
}
