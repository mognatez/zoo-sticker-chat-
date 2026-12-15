package com.zoo.stickerchat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

object StickerRenderer {

    fun render(emoji: String, color: Int, size: Int, withPlay: Boolean = false): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = color
        val pad = size * 0.04f
        c.drawRoundRect(RectF(pad, pad, size - pad, size - pad), size * 0.28f, size * 0.28f, paint)
        paint.color = Color.argb(40, 0, 0, 0)
        c.drawRoundRect(
            RectF(pad, pad, size - pad, size - pad), size * 0.28f, size * 0.28f, paint
        )
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size * 0.52f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val baseline = size * 0.5f - (emojiPaint.ascent() + emojiPaint.descent()) / 2f
        c.drawText(emoji, size / 2f, baseline, emojiPaint)
        if (withPlay) {
            val play = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                setColor(Color.WHITE)
                setShadowLayer(size * 0.02f, 0f, 0f, Color.argb(120, 0, 0, 0))
            }
            val cx = size * 0.74f
            val cy = size * 0.74f
            val r = size * 0.10f
            val tri = android.graphics.Path()
            tri.moveTo(cx - r * 0.5f, cy - r)
            tri.lineTo(cx - r * 0.5f, cy + r)
            tri.lineTo(cx + r, cy)
            tri.close()
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            glow.setColor(Color.argb(140, 0, 0, 0))
            c.drawCircle(cx, cy, r * 1.6f, glow)
            c.drawPath(tri, play)
        }
        return bmp
    }

    fun stickerFile(context: Context, sticker: AudioSticker): File {
        val dir = File(context.filesDir, "wa_stickers").apply { mkdirs() }
        val f = File(dir, "${sticker.id}.webp")
        if (!f.exists() || f.length() == 0L) {
            var quality = 92
            do {
                val bmp = render(sticker.emoji, sticker.color, 512)
                val out: FileOutputStream = FileOutputStream(f)
                try {
                    bmp.compress(Bitmap.CompressFormat.WEBP, quality, out)
                } finally {
                    out.close()
                }
                bmp.recycle()
                quality -= 12
            } while (f.length() > 90_000 && quality > 20)
        }
        return f
    }

    fun trayFile(context: Context, packId: String): File {
        val dir = File(context.filesDir, "wa_stickers").apply { mkdirs() }
        val f = File(dir, "${packId}_tray.webp")
        if (!f.exists() || f.length() == 0L) {
            val bmp = render("🐾", 0xFF2B2B2B.toInt(), 96)
            val out: FileOutputStream = FileOutputStream(f)
            try {
                bmp.compress(Bitmap.CompressFormat.WEBP, 90, out)
            } finally {
                out.close()
            }
            bmp.recycle()
        }
        return f
    }
}
