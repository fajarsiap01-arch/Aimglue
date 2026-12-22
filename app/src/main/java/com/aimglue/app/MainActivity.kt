package com.aimglue.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Button
import android.widget.Toast
import android.content.Context
import android.view.Gravity
import android.widget.FrameLayout
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("aim_glue", Context.MODE_PRIVATE) }
    private lateinit var xValue: TextView
    private lateinit var yValue: TextView
    private lateinit var pad: TouchPad
    private var sx = 1.0f
    private var sy = 1.0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sx = prefs.getFloat("sx", 1.0f)
        sy = prefs.getFloat("sy", 1.0f)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(18))
            setBackgroundColor(Color.rgb(12, 17, 29))
        }
        fun heading(text: String, size: Float = 20f) = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.WHITE)
        }
        page.addView(heading("AIM GLUE", 26f))
        page.addView(heading("Touch response calibration", 14f).apply {
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(18))
        })

        xValue = heading("")
        page.addView(xValue)
        val xSeek = SeekBar(this).apply {
            max = 280
            progress = ((sx - 0.2f) * 100).toInt().coerceIn(0, max)
        }
        page.addView(xSeek)

        yValue = heading("")
        page.addView(yValue.apply { setPadding(0, dp(12), 0, 0) })
        val ySeek = SeekBar(this).apply {
            max = 280
            progress = ((sy - 0.2f) * 100).toInt().coerceIn(0, max)
        }
        page.addView(ySeek)

        pad = TouchPad(this).apply {
            sensitivityX = sx
            sensitivityY = sy
        }
        page.addView(heading("TEST PAD — drag your finger here", 14f).apply {
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(18), 0, dp(8))
        })
        page.addView(pad, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val reset = Button(this).apply {
            text = "Reset to 1.00×"
            setOnClickListener {
                sx = 1f; sy = 1f
                xSeek.progress = 80; ySeek.progress = 80
                updateValues()
                saveValues()
            }
        }
        page.addView(reset)

        xSeek.setOnSeekBarChangeListener(listener { value ->
            sx = value
            pad.sensitivityX = sx
            updateValues(); saveValues()
        })
        ySeek.setOnSeekBarChangeListener(listener { value ->
            sy = value
            pad.sensitivityY = sy
            updateValues(); saveValues()
        })
        updateValues()
        setContentView(page)
    }

    private fun listener(change: (Float) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
            change(0.2f + progress / 100f)
        }
        override fun onStartTrackingTouch(bar: SeekBar?) {}
        override fun onStopTrackingTouch(bar: SeekBar?) {}
    }

    private fun updateValues() {
        xValue.text = "Horizontal X: ${String.format(Locale.US, "%.2f", sx)}×"
        yValue.text = "Vertical Y: ${String.format(Locale.US, "%.2f", sy)}×"
    }

    private fun saveValues() {
        prefs.edit().putFloat("sx", sx).putFloat("sy", sy).apply()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

private class TouchPad(context: Context) : View(context) {
    var sensitivityX = 1f
    var sensitivityY = 1f
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(57, 72, 96); strokeWidth = 1.5f
    }
    private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(60, 210, 180); strokeWidth = 7f
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; style = Paint.Style.FILL
    }
    private val trail = ArrayList<Pair<Float, Float>>()
    private var cursorX = 0f
    private var cursorY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var active = false

    init { setBackgroundColor(Color.rgb(22, 31, 48)) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawLine(cx, 0f, cx, height.toFloat(), grid)
        canvas.drawLine(0f, cy, width.toFloat(), cy, grid)
        val step = 48f * resources.displayMetrics.density
        var x = cx % step
        while (x < width) { canvas.drawLine(x, 0f, x, height.toFloat(), grid); x += step }
        var y = cy % step
        while (y < height) { canvas.drawLine(0f, y, width.toFloat(), y, grid); y += step }
        for (i in 1 until trail.size) {
            canvas.drawLine(trail[i-1].first, trail[i-1].second,
                trail[i].first, trail[i].second, pathPaint)
        }
        if (active || trail.isNotEmpty()) canvas.drawCircle(cursorX, cursorY, 9f, dotPaint)
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY; textSize = 12f
        }
        canvas.drawText("Drag to test scaled X/Y response", 14f, 24f, label)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                active = true
                lastRawX = event.x; lastRawY = event.y
                cursorX = event.x; cursorY = event.y
                trail.clear(); trail.add(cursorX to cursorY)
                parent.requestDisallowInterceptTouchEvent(true)
                invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastRawX
                val dy = event.y - lastRawY
                cursorX = (cursorX + dx * sensitivityX).coerceIn(0f, width.toFloat())
                cursorY = (cursorY + dy * sensitivityY).coerceIn(0f, height.toFloat())
                lastRawX = event.x; lastRawY = event.y
                trail.add(cursorX to cursorY)
                if (trail.size > 500) trail.removeAt(0)
                invalidate(); return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                active = false
                invalidate(); return true
            }
        }
        return true
    }
}
