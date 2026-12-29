package com.sigma.owneraichat

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

class SnowfallView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Flake(
        var x: Float,
        var y: Float,
        val radius: Float,
        val speedY: Float,
        val driftPhase: Float,
        val alpha: Int
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val flakes = mutableListOf<Flake>()
    private var lastFrameMs = 0L
    private var timeSec = 0f

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameMs = System.currentTimeMillis()
        postInvalidateOnAnimation()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        flakes.clear()
        if (w <= 0 || h <= 0) return
        val count = 65
        repeat(count) {
            flakes.add(
                Flake(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    radius = Random.nextFloat() * 4.5f + 2f,
                    speedY = Random.nextFloat() * 90f + 45f,
                    driftPhase = Random.nextFloat() * 6.28f,
                    alpha = Random.nextInt(110, 230)
                )
            )
        }
        lastFrameMs = System.currentTimeMillis()
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (visibility != VISIBLE || flakes.isEmpty()) return

        val now = System.currentTimeMillis()
        val dt = ((now - lastFrameMs).coerceIn(1L, 50L)) / 1000f
        lastFrameMs = now
        timeSec += dt

        val w = width.toFloat()
        val h = height.toFloat()

        for (flake in flakes) {
            flake.y += flake.speedY * dt
            flake.x += sin(timeSec * 1.5f + flake.driftPhase) * 22f * dt

            if (flake.y - flake.radius > h) {
                flake.y = -flake.radius
                flake.x = Random.nextFloat() * w
            }
            if (flake.x < 0f) flake.x = w
            if (flake.x > w) flake.x = 0f

            paint.alpha = flake.alpha
            canvas.drawCircle(flake.x, flake.y, flake.radius, paint)
        }

        postInvalidateOnAnimation()
    }
}
