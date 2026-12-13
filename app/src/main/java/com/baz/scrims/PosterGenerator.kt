package com.baz.scrims

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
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
        cardBg = AColor.parseColor("#D91C202B")
    ),
    CRIMSON_FIRE(
        label = "Crimson Fire",
        bgTop = AColor.parseColor("#240B10"),
        bgBottom = AColor.parseColor("#0B0709"),
        accent = AColor.parseColor("#FF2E4C"),
        secondary = AColor.parseColor("#FF9100"),
        cardBg = AColor.parseColor("#D9211216")
    ),
    ICE_CYAN(
        label = "Ice Cyan",
        bgTop = AColor.parseColor("#0B1A26"),
        bgBottom = AColor.parseColor("#060C12"),
        accent = AColor.parseColor("#00E5FF"),
        secondary = AColor.parseColor("#7C4DFF"),
        cardBg = AColor.parseColor("#D910202E")
    )
}

private fun drawPosterBackground(canvas: Canvas, width: Int, height: Int, theme: PosterTheme, bgBitmap: Bitmap?) {
    if (bgBitmap != null) {
        val dst = Rect(0, 0, width, height)
        canvas.drawBitmap(bgBitmap, null, dst, null)
        val overlay = Paint().apply { color = AColor.parseColor("#B8090B10") }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlay)
    } else {
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                theme.bgTop, theme.bgBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accent }
    canvas.drawRect(0f, 0f, width.toFloat(), 14f, accentPaint)
}

private fun drawPosterLogoAndFooter(
    canvas: Canvas,
    width: Int,
    height: Int,
    theme: PosterTheme,
    logoBitmap: Bitmap?,
    watermark: String
) {
    if (logoBitmap != null) {
        val scaledLogo = Bitmap.createScaledBitmap(logoBitmap, 100, 100, true)
        val logoRect = RectF(54f, 38f, 154f, 138f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawBitmap(scaledLogo, 54f, 38f, null)
        canvas.drawRect(logoRect, borderPaint)
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#B0B8C8")
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.14f
    }
    canvas.drawText(watermark.ifBlank { "POWERED BY BAZ SCRIMS" }.uppercase(), width / 2f, height - 30f, footerPaint)
}

fun generateStandingsPoster(
    tournamentName: String,
    matchCount: Int,
    standings: List<TeamStanding>,
    theme: PosterTheme,
    logoBitmap: Bitmap? = null,
    bgBitmap: Bitmap? = null,
    watermark: String = "POWERED BY BAZ SCRIMS"
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    drawPosterBackground(canvas, width, height, theme, bgBitmap)
    drawPosterLogoAndFooter(canvas, width, height, theme, logoBitmap, watermark)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 52f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(tournamentName.uppercase().take(22), width / 2f, 94f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.12f
    }
    canvas.drawText("OVERALL STANDINGS  •  $matchCount MATCHES", width / 2f, 140f, subPaint)

    val mvp = standings.maxByOrNull { it.killPts }
    var tableStartY = 185f
    if (mvp != null && mvp.killPts > 0) {
        val mvpRect = RectF(60f, 168f, width - 60f, 242f)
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
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("★ MVP / TOP FRAGGER:", 92f, 214f, mvpLabelPaint)

        val mvpNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.WHITE
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(mvp.teamName.take(18), 395f, 215f, mvpNamePaint)

        val mvpKillsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondary
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${mvp.killPts} KILLS", width - 92f, 215f, mvpKillsPaint)
        tableStartY = 266f
    }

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
        rowBgPaint.color = if (index % 2 == 0) theme.cardBg else AColor.parseColor("#CC13161F")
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

    return bitmap
}

fun generateSlotListPoster(
    tournamentName: String,
    mapAndTime: String,
    roomId: String,
    roomPass: String,
    slots: List<SlotEntry>,
    theme: PosterTheme,
    logoBitmap: Bitmap? = null,
    bgBitmap: Bitmap? = null,
    watermark: String = "POWERED BY BAZ SCRIMS"
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    drawPosterBackground(canvas, width, height, theme, bgBitmap)
    drawPosterLogoAndFooter(canvas, width, height, theme, logoBitmap, watermark)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 52f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(tournamentName.uppercase().take(22), width / 2f, 92f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.12f
    }
    canvas.drawText("OFFICIAL SLOT LIST  •  $mapAndTime", width / 2f, 138f, subPaint)

    if (roomId.isNotBlank() || roomPass.isNotBlank()) {
        val roomRect = RectF(160f, 160f, width - 160f, 214f)
        val roomBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardBg }
        val roomBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondary
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(roomRect, 12f, 12f, roomBg)
        canvas.drawRoundRect(roomRect, 12f, 12f, roomBorder)

        val roomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ROOM ID: ${roomId.ifBlank { "TBA" }}    |    PASS: ${roomPass.ifBlank { "TBA" }}", width / 2f, 196f, roomPaint)
    }

    // 2-Column Grid for up to 25 Slots
    val startY = 240f
    val colWidth = 475f
    val rowHeight = 68f
    val rowGap = 11f
    val leftX = 50f
    val rightX = 555f

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardBg }
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accent }
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.BLACK
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val totalSlots = maxOf(slots.size, 16).coerceAtMost(25)
    for (i in 0 until totalSlots) {
        val isLeft = i < 13
        val colX = if (isLeft) leftX else rightX
        val rowIdx = if (isLeft) i else i - 13
        val y = startY + rowIdx * (rowHeight + rowGap)

        val rect = RectF(colX, y, colX + colWidth, y + rowHeight)
        canvas.drawRoundRect(rect, 12f, 12f, cardPaint)

        val badgeRect = RectF(colX + 10f, y + 10f, colX + 82f, y + rowHeight - 10f)
        canvas.drawRoundRect(badgeRect, 8f, 8f, badgePaint)

        val slotStr = (i + 1).toString().padStart(2, '0')
        canvas.drawText("#$slotStr", colX + 46f, y + 43f, numPaint)

        val teamLabel = if (i < slots.size) slots[i].name.take(18) else "OPEN SLOT"
        namePaint.color = if (i < slots.size) AColor.WHITE else AColor.parseColor("#667085")
        canvas.drawText(teamLabel, colX + 98f, y + 43f, namePaint)
    }

    return bitmap
}

fun generateChampionMvpPoster(
    tournamentName: String,
    champion: TeamStanding,
    mvp: TeamStanding?,
    theme: PosterTheme,
    logoBitmap: Bitmap? = null,
    bgBitmap: Bitmap? = null,
    watermark: String = "POWERED BY BAZ SCRIMS"
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    drawPosterBackground(canvas, width, height, theme, bgBitmap)
    drawPosterLogoAndFooter(canvas, width, height, theme, logoBitmap, watermark)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 54f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(tournamentName.uppercase().take(22), width / 2f, 110f, titlePaint)

    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.2f
    }
    canvas.drawText("🏆  TOURNAMENT CHAMPIONS  🏆", width / 2f, 220f, badgePaint)

    // Champion Hero Card
    val champRect = RectF(80f, 260f, width - 80f, 690f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardBg }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    canvas.drawRoundRect(champRect, 28f, 28f, cardPaint)
    canvas.drawRoundRect(champRect, 28f, 28f, borderPaint)

    val rank1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("#1 WINNER WINNER CHICKEN DINNER", width / 2f, 345f, rank1Paint)

    val champNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 78f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(champion.teamName.uppercase().take(16), width / 2f, 475f, champNamePaint)

    val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.secondary
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(
        "TOTAL: ${champion.totalPts} PTS   •   KILLS: ${champion.killPts}   •   WWCD: ${champion.wwcd}",
        width / 2f,
        610f,
        statPaint
    )

    // MVP Hero Card
    val topFragger = mvp ?: champion
    val mvpRect = RectF(80f, 760f, width - 80f, 1140f)
    val mvpBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.secondary
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    canvas.drawRoundRect(mvpRect, 28f, 28f, cardPaint)
    canvas.drawRoundRect(mvpRect, 28f, 28f, mvpBorder)

    val mvpTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.secondary
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.15f
    }
    canvas.drawText("🔥  MVP / TOP FRAGGER  🔥", width / 2f, 845f, mvpTitlePaint)

    val mvpNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 66f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(topFragger.teamName.uppercase().take(16), width / 2f, 965f, mvpNamePaint)

    val mvpKillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 44f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("${topFragger.killPts} TOTAL FINISHES", width / 2f, 1070f, mvpKillPaint)

    return bitmap
}

fun savePosterToGallery(context: Context, bitmap: Bitmap): Uri? {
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

fun sharePosterImage(context: Context, bitmap: Bitmap) {
    val uri = savePosterToGallery(context, bitmap) ?: return
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Poster"))
}
