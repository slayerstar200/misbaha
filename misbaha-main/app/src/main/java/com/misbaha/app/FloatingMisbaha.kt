package com.misbaha.app

import androidx.compose.ui.graphics.toArgb
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings as SystemSettings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/** المسبحة العائمة: زر دائري فوق التطبيقات. ضغطة = تسبيحة، سحب = تحريك، ضغط مطوّل = إغلاق. */
object FloatingMisbaha {
    private var bubble: TextView? = null

    /** يضبطها النشاط الرئيسي: تعدّ تسبيحة وتُرجع العدد الحالي. */
    var onTap: ((View) -> String)? = null

    @SuppressLint("ClickableViewAccessibility")
    fun show(context: Context, label: String, color: Int): Boolean {
        val app = context.applicationContext
        if (!SystemSettings.canDrawOverlays(app)) {
            Toast.makeText(app, "فعّل إذن «الظهور فوق التطبيقات» ثم أعد المحاولة", Toast.LENGTH_LONG).show()
            runCatching {
                context.startActivity(
                    Intent(SystemSettings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + app.packageName))
                )
            }
            return false
        }
        hide(app)
        val d = app.resources.displayMetrics.density
        val size = (72 * d).toInt()
        val view = TextView(app).apply {
            text = label
            textSize = 24f
            typeface = app.resources.getFont(R.font.tajawal_bold)
            gravity = Gravity.CENTER
            setTextColor(AppTheme.colors.onAccent.toArgb())
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
                setStroke((3 * d).toInt(), AppTheme.colors.accentStrong.toArgb())
            }
        }
        val params = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.LEFT; x = (16 * d).toInt(); y = (200 * d).toInt() }

        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        var startX = 0f
        var startY = 0f
        var baseX = 0
        var baseY = 0
        var dragged = false
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = e.rawX; startY = e.rawY; baseX = params.x; baseY = params.y; dragged = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - startX
                    val dy = e.rawY - startY
                    if (abs(dx) > 10 * d || abs(dy) > 10 * d) dragged = true
                    if (dragged) {
                        params.x = baseX + dx.toInt(); params.y = baseY + dy.toInt()
                        wm.updateViewLayout(v, params)
                    }
                }
                MotionEvent.ACTION_UP -> if (!dragged) {
                    if (e.eventTime - e.downTime > 600) hide(app)
                    else onTap?.let { (v as TextView).text = it(v) }
                }
            }
            true
        }
        if (runCatching { wm.addView(view, params) }.isFailure) return false
        bubble = view
        return true
    }

    fun hide(context: Context) {
        val v = bubble ?: return
        bubble = null
        runCatching {
            (context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v)
        }
    }
}
