package com.example.system

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Lightweight SYSTEM_ALERT_WINDOW overlay service that:
 * 1. Anchors a 1px invisible window with SCREEN_ORIENTATION_SENSOR_LANDSCAPE so external
 *    portrait-only apps remain locked in Landscape Desktop Mode.
 * 2. Shows a compact draggable edge pill ("Return to Linux Desktop") so the user can jump
 *    back into DevDesk with a single tap or dismiss the lock overlay.
 */
class LandscapeLockOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var lockAnchorView: View? = null
    private var returnPillView: View? = null
    private var returnPillParams: WindowManager.LayoutParams? = null
    private var activeAppLabel: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                removeAllOverlays()
                _isRunning.value = false
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_HIDE_PILL -> {
                removeReturnPill()
                return START_STICKY
            }
            ACTION_SHOW_PILL -> {
                if (canDrawOverlays(this)) {
                    ensureLockAnchor()
                    ensureReturnPill()
                }
                return START_STICKY
            }
            else -> {
                activeAppLabel = intent?.getStringExtra(EXTRA_APP_LABEL)
                if (!canDrawOverlays(this)) {
                    _isRunning.value = false
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureLockAnchor()
                val showPill = intent?.getBooleanExtra(EXTRA_SHOW_PILL, true) ?: true
                if (showPill) {
                    ensureReturnPill()
                } else {
                    removeReturnPill()
                }
                _isRunning.value = true
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        removeAllOverlays()
        _isRunning.value = false
        super.onDestroy()
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun ensureLockAnchor() {
        if (lockAnchorView != null) return
        val wm = windowManager ?: return
        val anchor = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }
        val params = WindowManager.LayoutParams(
            1,
            1,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            screenOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            alpha = 0f
        }
        runCatching {
            wm.addView(anchor, params)
            lockAnchorView = anchor
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureReturnPill() {
        if (returnPillView != null) {
            (returnPillView?.findViewWithTag<TextView>("pill_label"))?.text = buildPillText()
            return
        }
        val wm = windowManager ?: return
        val container = buildReturnPillView()
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dpToPx(10)
            y = dpToPx(44)
        }

        var initialX = 0
        var initialY = 0
        var downRawX = 0f
        var downRawY = 0f
        var dragged = false

        val dragTarget = container.findViewWithTag<TextView>("pill_label") ?: container
        dragTarget.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > dpToPx(4) || abs(dy) > dpToPx(4)) {
                        dragged = true
                    }
                    // Gravity is TOP | END, so dragging left increases x offset from right edge
                    params.x = (initialX - dx).coerceAtLeast(0)
                    params.y = (initialY + dy).coerceAtLeast(dpToPx(8))
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) {
                        returnToDesktop()
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            returnPillView = container
            returnPillParams = params
        }
    }

    private fun buildPillText(): String {
        val label = activeAppLabel?.take(12)
        return if (label.isNullOrBlank()) "◀ Linux Desktop" else "◀ Desktop · $label"
    }

    private fun buildReturnPillView(): LinearLayout {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(18).toFloat()
            setColor(0xE60F172A.toInt())
            setStroke(dpToPx(1), 0xCC38BDF8.toInt())
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
            setPadding(dpToPx(12), dpToPx(2), dpToPx(4), dpToPx(2))
            elevation = dpToPx(8).toFloat()

            val labelView = TextView(this@LandscapeLockOverlayService).apply {
                tag = "pill_label"
                text = buildPillText()
                setTextColor(0xFFE2E8F0.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setPadding(0, dpToPx(6), dpToPx(4), dpToPx(6))
                paint.isFakeBoldText = true
            }
            addView(labelView)

            val closeView = TextView(this@LandscapeLockOverlayService).apply {
                tag = "pill_close"
                text = "×"
                setTextColor(0xFF94A3B8.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding(dpToPx(10), dpToPx(6), dpToPx(10), dpToPx(6))
                isClickable = true
                contentDescription = "Unlock orientation and dismiss overlay"
                setOnClickListener {
                    removeAllOverlays()
                    _isRunning.value = false
                    stopSelf()
                }
            }
            addView(closeView)
        }
    }

    private fun returnToDesktop() {
        val homeIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        runCatching { startActivity(homeIntent) }
        removeAllOverlays()
        _isRunning.value = false
        stopSelf()
    }

    private fun removeReturnPill() {
        val view = returnPillView ?: return
        runCatching { windowManager?.removeViewImmediate(view) }
        returnPillView = null
        returnPillParams = null
    }

    private fun removeAllOverlays() {
        removeReturnPill()
        lockAnchorView?.let { anchor ->
            runCatching { windowManager?.removeViewImmediate(anchor) }
        }
        lockAnchorView = null
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }

    companion object {
        const val ACTION_START = "com.example.action.LANDSCAPE_LOCK_START"
        const val ACTION_STOP = "com.example.action.LANDSCAPE_LOCK_STOP"
        const val ACTION_SHOW_PILL = "com.example.action.LANDSCAPE_LOCK_SHOW_PILL"
        const val ACTION_HIDE_PILL = "com.example.action.LANDSCAPE_LOCK_HIDE_PILL"
        const val EXTRA_SHOW_PILL = "extra_show_pill"
        const val EXTRA_APP_LABEL = "extra_app_label"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun canDrawOverlays(context: Context): Boolean {
            return Settings.canDrawOverlays(context)
        }

        fun start(context: Context, showReturnPill: Boolean = true, appLabel: String? = null): Boolean {
            if (!canDrawOverlays(context)) return false
            val intent = Intent(context, LandscapeLockOverlayService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SHOW_PILL, showReturnPill)
                if (!appLabel.isNullOrBlank()) {
                    putExtra(EXTRA_APP_LABEL, appLabel)
                }
            }
            return runCatching {
                context.startService(intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context, LandscapeLockOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
            _isRunning.value = false
        }
    }
}
