package com.tank2.projector

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.tank2.projector.protocol.PpcpCommands

class TestPatternActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val patternId = intent.getIntExtra("pattern", PpcpCommands.TestPattern.CHECKERBOARD)
        val patternView = PatternView(this, patternId)
        patternView.setOnClickListener { finish() }
        setContentView(patternView)
    }

    private class PatternView(context: Context, private val patternId: Int) : View(context) {
        private val paint = Paint()

        override fun onDraw(canvas: Canvas) {
            val w = width
            val h = height

            when (patternId) {
                PpcpCommands.TestPattern.CHECKERBOARD -> drawCheckerboard(canvas, w, h)
                PpcpCommands.TestPattern.GRID_16X12 -> drawGrid(canvas, w, h)
                PpcpCommands.TestPattern.CROSSHAIR -> drawCrosshair(canvas, w, h)
                PpcpCommands.TestPattern.ALL_ON -> canvas.drawColor(Color.WHITE)
                PpcpCommands.TestPattern.ALL_OFF -> canvas.drawColor(Color.BLACK)
                PpcpCommands.TestPattern.NINE_POINT -> drawNinePoint(canvas, w, h)
                else -> canvas.drawColor(Color.BLACK)
            }
        }

        private fun drawCheckerboard(canvas: Canvas, w: Int, h: Int) {
            canvas.drawColor(Color.BLACK)
            paint.color = Color.WHITE
            val cellSize = w / 16
            for (row in 0 until h / cellSize + 1) {
                for (col in 0 until 16) {
                    if ((row + col) % 2 == 0) {
                        canvas.drawRect(
                            (col * cellSize).toFloat(), (row * cellSize).toFloat(),
                            ((col + 1) * cellSize).toFloat(), ((row + 1) * cellSize).toFloat(),
                            paint
                        )
                    }
                }
            }
        }

        private fun drawGrid(canvas: Canvas, w: Int, h: Int) {
            canvas.drawColor(Color.BLACK)
            paint.color = Color.WHITE
            paint.strokeWidth = 1f
            // Square cells based on shorter dimension
            val cellSize = minOf(w, h) / 9f
            val cols = (w / cellSize).toInt()
            val rows = (h / cellSize).toInt()
            val offsetX = (w - cols * cellSize) / 2f
            val offsetY = (h - rows * cellSize) / 2f
            for (i in 0..cols) {
                val x = offsetX + i * cellSize
                canvas.drawLine(x, offsetY, x, offsetY + rows * cellSize, paint)
            }
            for (i in 0..rows) {
                val y = offsetY + i * cellSize
                canvas.drawLine(offsetX, y, offsetX + cols * cellSize, y, paint)
            }
        }

        private fun drawCrosshair(canvas: Canvas, w: Int, h: Int) {
            canvas.drawColor(Color.BLACK)
            paint.color = Color.WHITE
            paint.strokeWidth = 2f
            val cx = w / 2f
            val cy = h / 2f
            canvas.drawLine(cx, 0f, cx, h.toFloat(), paint)
            canvas.drawLine(0f, cy, w.toFloat(), cy, paint)
            canvas.drawCircle(cx, cy, h / 6f, paint.apply { style = Paint.Style.STROKE })
            paint.style = Paint.Style.FILL
        }

        private fun drawNinePoint(canvas: Canvas, w: Int, h: Int) {
            canvas.drawColor(Color.BLACK)
            paint.color = Color.WHITE
            val r = w / 80f
            val margin = w / 10f
            val positions = listOf(
                margin to margin,
                w / 2f to margin,
                w - margin to margin,
                margin to h / 2f,
                w / 2f to h / 2f,
                w - margin to h / 2f,
                margin to h - margin,
                w / 2f to h - margin,
                w - margin to h - margin
            )
            for ((x, y) in positions) {
                canvas.drawCircle(x, y, r, paint)
            }
        }
    }
}
