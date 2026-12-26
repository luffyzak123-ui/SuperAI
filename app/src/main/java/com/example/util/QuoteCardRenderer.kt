package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.QuoteCardStyle

object QuoteCardRenderer {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    fun renderCard(
        text: String,
        title: String,
        subtitle: String,
        style: QuoteCardStyle
    ): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val (startColor, midColor, endColor, accentColor) = when (style) {
            QuoteCardStyle.AURORA -> Quad(
                Color.parseColor("#0B1628"),
                Color.parseColor("#11325B"),
                Color.parseColor("#0C4E5A"),
                Color.parseColor("#4EEAD5")
            )
            QuoteCardStyle.SUNSET -> Quad(
                Color.parseColor("#210E1F"),
                Color.parseColor("#6B2440"),
                Color.parseColor("#B8502E"),
                Color.parseColor("#FFBE76")
            )
            QuoteCardStyle.EMERALD -> Quad(
                Color.parseColor("#0A1F18"),
                Color.parseColor("#124234"),
                Color.parseColor("#1C6149"),
                Color.parseColor("#F3C969")
            )
            QuoteCardStyle.MINIMAL -> Quad(
                Color.parseColor("#0F1115"),
                Color.parseColor("#181C24"),
                Color.parseColor("#232833"),
                Color.parseColor("#A8B4C8")
            )
        }

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                intArrayOf(startColor, midColor, endColor),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Decorative glowing orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 40
        }
        canvas.drawCircle(CARD_WIDTH * 0.85f, CARD_HEIGHT * 0.14f, 260f, orbPaint)
        orbPaint.alpha = 26
        canvas.drawCircle(CARD_WIDTH * 0.12f, CARD_HEIGHT * 0.88f, 220f, orbPaint)

        // Frosted inner frame
        val frameRect = RectF(64f, 80f, CARD_WIDTH - 64f, CARD_HEIGHT - 80f)
        val frameFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(72, 255, 255, 255)
        }
        canvas.drawRoundRect(frameRect, 48f, 48f, frameFill)
        canvas.drawRoundRect(frameRect, 48f, 48f, frameStroke)

        // Title badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 52
        }
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val safeTitle = title.trim().ifBlank { "SuperAI" }.take(28).uppercase()
        val badgeWidth = badgeTextPaint.measureText(safeTitle) + 64f
        val badgeRect = RectF(120f, 148f, (120f + badgeWidth).coerceAtMost(CARD_WIDTH - 120f), 216f)
        canvas.drawRoundRect(badgeRect, 34f, 34f, badgePaint)
        canvas.drawText(safeTitle, badgeRect.left + 32f, badgeRect.centerY() + 11f, badgeTextPaint)

        // Main quote / study card body (auto-scales to fit cleanly)
        val cleanBody = text
            .replace(Regex("```[\\s\\S]*?```"), "")
            .replace(Regex("[*_~#]+"), "")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .trim()
            .take(520)
            .ifBlank { "Stay curious, keep learning." }

        val contentWidth = CARD_WIDTH - 240
        val maxBodyHeight = 760
        var chosenSize = 54f
        var layout: StaticLayout
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        do {
            bodyPaint.textSize = chosenSize
            layout = StaticLayout.Builder
                .obtain(cleanBody, 0, cleanBody.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.15f)
                .build()
            if (layout.height <= maxBodyHeight || chosenSize <= 30f) break
            chosenSize -= 4f
        } while (true)

        val bodyTop = (260f + (maxBodyHeight - layout.height) / 2f).coerceAtLeast(270f)
        canvas.save()
        canvas.translate(120f, bodyTop)
        layout.draw(canvas)
        canvas.restore()

        // Divider line & footer
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 255, 255)
            strokeWidth = 2f
        }
        canvas.drawLine(120f, CARD_HEIGHT - 208f, CARD_WIDTH - 120f, CARD_HEIGHT - 208f, divPaint)

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(subtitle.trim().take(40).ifBlank { "Created with SuperAI" }, 120f, CARD_HEIGHT - 144f, footerPaint)
        val brand = "✦ SuperAI"
        val brandW = brandPaint.measureText(brand)
        canvas.drawText(brand, CARD_WIDTH - 120f - brandW, CARD_HEIGHT - 144f, brandPaint)

        return bmp
    }

    private data class Quad(val a: Int, val b: Int, val c: Int, val d: Int)
}
