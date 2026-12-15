package com.zoo.stickerchat

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.Drawable

object Pattern {
    fun tileBitmap(theme: ZooTheme, size: Int = 140): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(theme.color)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.symbolColor }
        val half = size / 2f
        when (theme.symbol) {
            Symbol.DOTS -> {
                for ((x, y, r) in listOf(
                    Triple(half * 0.5f, half * 0.5f, size * 0.09f),
                    Triple(half * 1.5f, half * 1.5f, size * 0.09f),
                    Triple(half * 1.5f, half * 0.5f, size * 0.07f),
                    Triple(half * 0.5f, half * 1.5f, size * 0.07f)
                )) {
                    c.drawCircle(x, y, r, p)
                }
            }
            Symbol.PAW -> {
                val cx = half
                val cy = half * 1.15f
                c.drawCircle(cx, cy, size * 0.13f, p)
                for (i in 0..3) {
                    val ang = Math.toRadians((200 + i * 40).toDouble())
                    c.drawCircle(
                        cx + (Math.cos(ang) * size * 0.22f).toFloat(),
                        cy + (Math.sin(ang) * size * 0.22f).toFloat(),
                        size * 0.055f, p
                    )
                }
            }
            Symbol.BUTTERFLY -> {
                val cx = half
                val cy = half
                c.drawOval(cx - size * 0.20f, cy - size * 0.16f, cx - size * 0.04f, cy + size * 0.16f, p)
                c.drawOval(cx + size * 0.04f, cy - size * 0.16f, cx + size * 0.20f, cy + size * 0.16f, p)
                c.drawRect(cx - size * 0.015f, cy - size * 0.20f, cx + size * 0.015f, cy + size * 0.20f, p)
            }
            Symbol.STRIPES -> {
                p.strokeWidth = size * 0.10f
                for (i in 0..2) {
                    val y = size * (0.25f + i * 0.25f)
                    c.drawLine(0f, y, size.toFloat(), y, p)
                }
            }
            Symbol.TRIANGLES -> {
                val path = Path()
                path.moveTo(half, size * 0.28f)
                path.lineTo(size * 0.72f, size * 0.72f)
                path.lineTo(size * 0.28f, size * 0.72f)
                path.close()
                c.drawPath(path, p)
            }
            Symbol.SHELL -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = size * 0.06f
                for (i in 1..3) {
                    c.drawCircle(half, half, size * 0.14f * i, p)
                }
                p.style = Paint.Style.FILL
            }
            Symbol.EARS -> {
                for (dx in listOf(-half * 0.35f, half * 0.35f)) {
                    c.drawCircle(half + dx, half, size * 0.16f, p)
                }
                c.drawCircle(half, half * 1.35f, size * 0.20f, p)
            }
            Symbol.BONE -> {
                val y = half
                c.drawRoundRect(size * 0.2f, y - size * 0.05f, size * 0.8f, y + size * 0.05f, size * 0.05f, size * 0.05f, p)
                for (dx in listOf(-half * 0.42f, half * 0.42f)) {
                    c.drawCircle(half + dx, y - size * 0.07f, size * 0.07f, p)
                    c.drawCircle(half + dx, y + size * 0.07f, size * 0.07f, p)
                }
            }
        }
        return bmp
    }

    fun tileDrawable(theme: ZooTheme, size: Int = 140): Drawable {
        val shader = BitmapShader(tileBitmap(theme, size), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val m = Matrix()
        val paint = Paint()
        paint.setShader(shader)
        return object : Drawable() {
            override fun draw(canvas: Canvas) {
                canvas.drawRect(bounds, paint)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
    }
}
