package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GoodNewsPosterGenerator {

    private const val POSTER_W = 1080
    private const val POSTER_H = 1350

    /**
     * Builds a privacy-safe celebratory status poster PNG (NO lab reports, NO numbers, NO medical history).
     */
    fun generateAndSharePoster(
        context: Context,
        event: MilestoneCelebrationEvent,
        mamaName: String,
        babyNickname: String,
        lang: AppLang
    ): Result<File> {
        return runCatching {
            val bitmap = renderPosterBitmap(event, mamaName, babyNickname, lang)
            val posterDir = File(context.cacheDir, "posters").apply { mkdirs() }
            val safeName = event.key.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
            val outFile = File(posterDir, "good_news_${safeName}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, event.whatsAppShareText)
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(waIntent) }.isFailure) {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, event.whatsAppShareText)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    tr(lang, "Share Good News Poster", "खुशखबरी पोस्टर शेयर करें")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                context.startActivity(chooser)
            }
            outFile
        }
    }

    internal fun renderPosterBitmap(
        event: MilestoneCelebrationEvent,
        mamaName: String,
        babyNickname: String,
        lang: AppLang
    ): Bitmap {
        val isGolden = event.kind == CelebrationKind.IVF_POSITIVE || event.kind == CelebrationKind.BABY_ARRIVAL
        val bitmap = Bitmap.createBitmap(POSTER_W, POSTER_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Festive Gradient Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, POSTER_W.toFloat(), POSTER_H.toFloat(),
                if (isGolden) intArrayOf(
                    Color.rgb(42, 22, 68),
                    Color.rgb(104, 41, 90),
                    Color.rgb(180, 96, 36)
                ) else intArrayOf(
                    Color.rgb(36, 18, 60),
                    Color.rgb(92, 33, 98),
                    Color.rgb(184, 58, 108)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, POSTER_W.toFloat(), POSTER_H.toFloat(), bgPaint)

        // Soft firework sparkles around borders
        val sparkCenters = listOf(
            Triple(165f, 195f, Color.rgb(251, 191, 36)),
            Triple(910f, 225f, Color.rgb(255, 138, 178)),
            Triple(540f, 130f, Color.rgb(167, 139, 250)),
            Triple(185f, 1140f, Color.rgb(52, 211, 153)),
            Triple(895f, 1110f, Color.rgb(251, 191, 36))
        )
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 5f; strokeCap = Paint.Cap.ROUND }
        sparkCenters.forEach { (cx, cy, col) ->
            sparkPaint.color = col
            sparkPaint.alpha = 215
            for (r in 0 until 12) {
                val ang = (2.0 * PI * r) / 12.0
                val x1 = cx + (cos(ang) * 20f).toFloat()
                val y1 = cy + (sin(ang) * 20f).toFloat()
                val x2 = cx + (cos(ang) * 76f).toFloat()
                val y2 = cy + (sin(ang) * 76f).toFloat()
                canvas.drawLine(x1, y1, x2, y2, sparkPaint)
            }
        }

        // Decorative Balloons (Gubbare)
        val balloonSpecs = listOf(
            Triple(120f, 360f, Color.rgb(255, 122, 162)),
            Triple(955f, 390f, Color.rgb(251, 191, 36)),
            Triple(140f, 950f, Color.rgb(167, 139, 250)),
            Triple(935f, 930f, Color.rgb(52, 211, 153))
        )
        val strPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 255, 255, 255)
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }
        val bPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        balloonSpecs.forEach { (bx, by, col) ->
            val p = Path().apply {
                moveTo(bx, by + 64f)
                quadTo(bx + 20f, by + 110f, bx - 12f, by + 160f)
            }
            canvas.drawPath(p, strPaint)
            bPaint.color = col
            canvas.drawOval(RectF(bx - 52f, by - 64f, bx + 52f, by + 64f), bPaint)
            bPaint.color = Color.argb(95, 255, 255, 255)
            canvas.drawOval(RectF(bx - 30f, by - 40f, bx - 8f, by - 6f), bPaint)
        }

        // Center white celebration card
        val cardRect = RectF(108f, 240f, POSTER_W - 108f, POSTER_H - 220f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(248, 255, 252, 255) }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isGolden) Color.rgb(217, 119, 6) else Color.rgb(225, 29, 72)
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        canvas.drawRoundRect(cardRect, 54f, 54f, cardPaint)
        canvas.drawRoundRect(cardRect, 54f, 54f, cardBorder)

        // Glowing top badge circle
        val accent = if (isGolden) Color.rgb(217, 119, 6) else Color.rgb(225, 29, 72)
        val circleBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 36 }
        canvas.drawCircle(POSTER_W / 2f, 385f, 84f, circleBg)

        val emojiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 76f
            textAlign = Paint.Align.CENTER
            color = accent
        }
        val symbolText = when (event.kind) {
            CelebrationKind.BABY_ARRIVAL, CelebrationKind.POSTPARTUM_WELCOME -> "👶"
            CelebrationKind.IVF_POSITIVE -> "✨"
            else -> "💖"
        }
        canvas.drawText(symbolText, POSTER_W / 2f, 412f, emojiPaint)

        // Pill label
        val pillText = tr(lang, "GOOD NEWS • KHUSHKHABRI", "खुशखबरी • GOOD NEWS")
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 32 }
        val pillRect = RectF(270f, 500f, POSTER_W - 270f, 560f)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillBg)
        val pillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(pillText, POSTER_W / 2f, 539f, pillPaint)

        // Title (wrapped cleanly)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawCenteredTextBlock(canvas, event.title, titlePaint, 160f, 600f, POSTER_W - 320)

        // Subtitle
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(66, 52, 92)
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawCenteredTextBlock(canvas, event.subtitle, subPaint, 160f, 755f, POSTER_W - 320)

        // Privacy-safe personal family line
        val cleanMama = mamaName.trim()
        val cleanBaby = babyNickname.trim()
        val familyLine = when {
            cleanBaby.isNotBlank() && cleanMama.isNotBlank() -> "$cleanMama & $cleanBaby"
            cleanMama.isNotBlank() -> cleanMama
            cleanBaby.isNotBlank() -> cleanBaby
            else -> tr(lang, "Our Growing Family", "हमारा प्यारा परिवार")
        }
        val famPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(91, 70, 198)
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawCenteredTextBlock(canvas, "✦ $familyLine ✦", famPaint, 160f, 845f, POSTER_W - 320)

        // Privacy-safe short blessing (never includes clinical/lab details!)
        val blessing = event.whatsAppShareText.take(180)
        val msgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(74, 70, 88)
            textSize = 31f
        }
        drawCenteredTextBlock(canvas, blessing, msgPaint, 170f, 925f, POSTER_W - 340)

        // Footer watermark
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Maa See Care • Celebrating Every Milestone", POSTER_W / 2f, POSTER_H - 125f, footerPaint)

        val privacyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 255, 255, 255)
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            tr(lang, "Privacy-safe status card • No medical report details included", "सुरक्षित स्टेटस कार्ड • कोई रिपोर्ट विवरण शामिल नहीं"),
            POSTER_W / 2f,
            POSTER_H - 82f,
            privacyPaint
        )

        return bitmap
    }

    private fun drawCenteredTextBlock(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        left: Float,
        top: Float,
        width: Int
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.08f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }
}
