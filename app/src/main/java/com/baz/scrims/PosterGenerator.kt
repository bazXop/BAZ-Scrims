package com.baz.scrims

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore

enum class PosterTheme(
    val label: String,
    val bgTop: Int,
    val bgBottom: Int,
    val accent: Int,
    val secondary: Int,
    val cardBg: Int
) {
    CYBER_GOLD(
        label = "Cyber Gold",
        bgTop = AColor.parseColor("#141720"),
        bgBottom = AColor.parseColor("#090B10"),
        accent = AColor.parseColor("#FFD600"),
        secondary = AColor.parseColor("#00E5FF"),
        cardBg = AColor.parseColor("#1C202B")
    ),
    CRIMSON_FIRE(
        label = "Crimson Fire",
        bgTop = AColor.parseColor("#240B10"),
        bgBottom = AColor.parseColor("#0B0709"),
        accent = AColor.parseColor("#FF2E4C"),
        secondary = AColor.parseColor("#FF9100"),
        cardBg = AColor.parseColor("#211216")
    ),
    ICE_CYAN(
        label = "Ice Cyan",
        bgTop = AColor.parseColor("#0B1A26"),
        bgBottom = AColor.parseColor("#060C12"),
        accent = AColor.parseColor("#00E5FF"),
        secondary = AColor.parseColor("#7C4DFF"),
        cardBg = AColor.parseColor("#10202E")
    )
}

fun generateStandingsPoster(
    tournamentName: String,
    matchCount: Int,
    standings: List<TeamStanding>,
    theme: PosterTheme,
    logoBitmap: Bitmap? = null
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // 1. Background Gradient
    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            theme.bgTop, theme.bgBottom, Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Top Accent Bar
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accent }
    canvas.drawRect(0f, 0f, width.toFloat(), 14f, accentPaint)

    // Custom Logo (Top-Left if selected)
    if (logoBitmap != null) {
        val scaledLogo = Bitmap.createScaledBitmap(logoBitmap, 104, 104, true)
        val logoRect = RectF(56f, 40f, 160f, 144f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawBitmap(scaledLogo, 56f, 40f, null)
        canvas.drawRect(logoRect, borderPaint)
    }

    // 2. Title & Subtitle
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 54f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(tournamentName.uppercase().take(22), width / 2f, 96f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.12f
    }
    canvas.drawText("OVERALL STANDINGS  •  $matchCount MATCHES", width / 2f, 142f, subPaint)

    // 3. MVP Highlight Box
    val mvp = standings.maxByOrNull { it.killPts }
    var tableStartY = 185f
    if (mvp != null && mvp.killPts > 0) {
        val mvpRect = RectF(60f, 170f, width - 60f, 245f)
        val mvpBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardBg }
        val mvpBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(mvpRect, 16f, 16f, mvpBg)
        canvas.drawRoundRect(mvpRect, 16f, 16f, mvpBorder)

        val mvpLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("★ MVP / TOP FRAGGER:", 92f, 217f, mvpLabelPaint)

        val mvpNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(mvp.teamName.take(18), 400f, 218f, mvpNamePaint)

        val mvpKillsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondary
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${mvp.killPts} KILLS", width - 92f, 218f, mvpKillsPaint)
        tableStartY = 270f
    }

    // 4. Table Header
    val headerRect = RectF(50f, tableStartY, width - 50f, tableStartY + 54f)
    val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accent }
    canvas.drawRoundRect(headerRect, 12f, 12f, headerBg)

    val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.BLACK
        textSize = 23f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val hCenterPaint = Paint(hPaint).apply { textAlign = Paint.Align.CENTER }

    val hY = tableStartY + 36f
    canvas.drawText("#", 80f, hY, hPaint)
    canvas.drawText("TEAM NAME", 150f, hY, hPaint)
    canvas.drawText("MP", 575f, hY, hCenterPaint)
    canvas.drawText("WWCD", 665f, hY, hCenterPaint)
    canvas.drawText("PLACE", 765f, hY, hCenterPaint)
    canvas.drawText("KILLS", 865f, hY, hCenterPaint)
    canvas.drawText("TOTAL", 965f, hY, hCenterPaint)

    // 5. Team Rows
    val displayTeams = standings.take(16)
    val rowHeight = 56f
    val rowGap = 7f
    var currentY = tableStartY + 66f

    val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 25f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val teamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#CFD6E6")
        textSize = 23f
        textAlign = Paint.Align.CENTER
    }
    val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    displayTeams.forEachIndexed { index, team ->
        val rect = RectF(50f, currentY, width - 50f, currentY + rowHeight)
        rowBgPaint.color = if (index % 2 == 0) theme.cardBg else AColor.parseColor("#13161F")
        canvas.drawRoundRect(rect, 10f, 10f, rowBgPaint)

        if (index < 3) {
            val stripColor = when (index) {
                0 -> AColor.parseColor("#FFD700")
                1 -> AColor.parseColor("#C0C0C0")
                else -> AColor.parseColor("#CD7F32")
            }
            val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stripColor }
            canvas.drawRoundRect(RectF(50f, currentY, 60f, currentY + rowHeight), 6f, 6f, stripPaint)
            rankPaint.color = stripColor
        } else {
            rankPaint.color = AColor.parseColor("#9EA6B8")
        }

        val textY = currentY + 37f
        canvas.drawText("${index + 1}", 78f, textY, rankPaint)
        canvas.drawText(team.teamName.take(20), 150f, textY, teamPaint)
        canvas.drawText("${team.matchesPlayed}", 575f, textY, statPaint)
        canvas.drawText("${team.wwcd}", 665f, textY, statPaint)
        canvas.drawText("${team.placePts}", 765f, textY, statPaint)
        canvas.drawText("${team.killPts}", 865f, textY, statPaint)
        canvas.drawText("${team.totalPts}", 965f, textY, totalPaint)

        currentY += rowHeight + rowGap
    }

    // 6. Footer Watermark
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#7D8597")
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.15f
    }
    canvas.drawText("POWERED BY BAZ SCRIMS", width / 2f, height - 32f, footerPaint)

    return bitmap
}

fun savePosterToGallery(context: Context, bitmap: Bitmap, title: String): Uri? {
    val filename = "BAZ_Scrims_${System.currentTimeMillis()}.png"
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BAZ Scrims")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return null

    return try {
        resolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        }
        uri
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        null
    }
}

fun sharePosterImage(context: Context, bitmap: Bitmap, title: String) {
    val uri = savePosterToGallery(context, bitmap, title) ?: return
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Points Table Poster"))
}
