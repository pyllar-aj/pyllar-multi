package com.pyllar.consumer.presentation.referral

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import com.pyllar.consumer.R

object ReferralCardDrawer {
    fun drawCard(
        context: Context,
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        @Suppress("UNUSED_PARAMETER") referralCode: String = ""
    ) {
        val horizontalPadding = 56f
        val cardRect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())

        // 1. Background vertical gradient matching wallet card colors (0xFF0C3320 to 0xFF04190F)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, heightPx.toFloat(),
                Color.parseColor("#0C3320"),
                Color.parseColor("#04190F"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, bgPaint)

        // 2. Texture Circles
        val accentBubble = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(18, 255, 255, 255)
        }
        canvas.drawCircle(widthPx * 0.88f, heightPx * 0.20f, widthPx * 0.22f, accentBubble)
        canvas.drawCircle(widthPx * 0.84f, heightPx * 0.48f, widthPx * 0.14f, accentBubble)

        // 3. Tag "Pyllar Money"
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 255, 255, 255)
        }
        val tagRect = RectF(horizontalPadding, 42f, horizontalPadding + 280f, 98f)
        canvas.drawRoundRect(tagRect, 28f, 28f, tagPaint)

        val textColorPrimary = Color.parseColor("#A5D6A7")
        val tagTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorPrimary
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        canvas.drawText("PYLLAR MONEY", horizontalPadding + 24f, 80f, tagTextPaint)

        // 4. Picture on the right side: Gold & Silver high-res image (matching native Android)
        AppCompatResources.getDrawable(context, R.drawable.gold_silver)?.let { drawable ->
            val originalBitmap = (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                ?: drawable.toBitmap()
            val desiredHeight = 320f
            val desiredWidth = (originalBitmap.width.toFloat() * desiredHeight) / originalBitmap.height.toFloat()

            // Calculate destination rect aligned to the right
            val destRect = RectF(
                widthPx - horizontalPadding - desiredWidth + 20f, // slightly pushed right
                50f,
                widthPx - horizontalPadding + 20f,
                50f + desiredHeight
            )

            val hqPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isFilterBitmap = true
                isDither = true
            }

            canvas.drawBitmap(originalBitmap, null, destRect, hqPaint)
        }

        // 5. START FROM
        val startFromPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            alpha = 190
            letterSpacing = 0.02f
        }
        canvas.drawText("START FROM", horizontalPadding, 220f, startFromPaint)

        // 6. ₹101
        val modernTypeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 120f
            typeface = modernTypeface
            alpha = 255
        }
        canvas.drawText("₹101", horizontalPadding, 325f, amountPaint)

        // 7. a day
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            alpha = 215
        }
        canvas.drawText("a day", horizontalPadding, 370f, dayPaint)

        // 8. No GST / No lock-in
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorPrimary
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            alpha = 190
        }
        val dot1 = "• No GST"
        val dot2 = "• No lock-in"
        val dot1Width = dotPaint.measureText(dot1)
        val spacing = 16f
        canvas.drawText(dot1, horizontalPadding, 440f, dotPaint)
        canvas.drawText(dot2, horizontalPadding + dot1Width + spacing, 440f, dotPaint)

        // 9. Investment Types: SILVER · SAVINGS
        val investmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF59D")
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            alpha = 255
            letterSpacing = 0.01f
        }
        canvas.drawText("SILVER · SAVINGS", horizontalPadding, 500f, investmentPaint)

        // 10. Saved Count Subtitle
        val savedCountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            alpha = 190
        }
        canvas.drawText("₹20 Lakh+ saved by our members", horizontalPadding, 542f, savedCountPaint)

        // 11. Divider Line
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(horizontalPadding, 568f, widthPx - horizontalPadding, 570f), 2f, 2f, dividerPaint)

        // 12. Footer
        val smallTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            alpha = 150
        }
        canvas.drawText("AMFI registered · pyllar.in · ARN-341847", horizontalPadding, 605f, smallTextPaint)
    }
}
