package com.baz.scrims

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun UniversalPosterDialog(
    title: String,
    watermark: String,
    onWatermarkChange: (String) -> Unit,
    onDismiss: () -> Unit,
    bitmapBuilder: (PosterTheme, Bitmap?, Bitmap?, String) -> Bitmap
) {
    val context = LocalContext.current
    var selectedTheme by remember { mutableStateOf(PosterTheme.CYBER_GOLD) }
    var logoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bgBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { logoBitmap = BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {}
        }
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { bgBitmap = BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {}
        }
    }

    val previewBitmap = remember(selectedTheme, logoBitmap, bgBitmap, watermark) {
        bitmapBuilder(selectedTheme, logoBitmap, bgBitmap, watermark)
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(16.dp))
                .border(1.dp, NeonYellow.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { logoPicker.launch("image/*") },
                    modifier = Modifier.weight(1f).height(36.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (logoBitmap == null) "LOGO" else "CHG LOGO", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { bgPicker.launch("image/*") },
                    modifier = Modifier.weight(1f).height(36.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.Wallpaper, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (bgBitmap == null) "CUSTOM BG" else "CHG BG", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = watermark,
                onValueChange = onWatermarkChange,
                label = { Text("Footer Watermark / Handle", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PosterTheme.entries.forEach { theme ->
                    val isSelected = theme == selectedTheme
                    Button(
                        onClick = { selectedTheme = theme },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) NeonYellow else Color(0xFF232836)
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(34.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            theme.label,
                            color = if (isSelected) Color.Black else TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Poster Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgDark)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val saved = savePosterToGallery(context, previewBitmap)
                        Toast.makeText(context, if (saved != null) "Saved to Pictures/BAZ Scrims!" else "Save failed", Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SAVE", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }

                Button(
                    onClick = { sharePosterImage(context, previewBitmap) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SHARE", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun StandingsScreen(
    tournament: TournamentData,
    onUpdateTournament: (TournamentData) -> Unit
) {
    val context = LocalContext.current
    val standings = computeOverallStandings(tournament.savedMatches, tournament.pointConfig)
    val mvpTeam = standings.maxByOrNull { it.killPts }

    var posterMode by remember { mutableStateOf<String?>(null) } // "STANDINGS" or "CHAMPION"

    fun buildFormattedStandings(): String {
        val sb = StringBuilder()
        sb.append("🏆 *${tournament.name} - OVERALL STANDINGS* 🏆\n")
        sb.append("📊 Matches: ${tournament.savedMatches.size}  |  ${tournament.pointConfig.label}\n")
        if (mvpTeam != null && mvpTeam.killPts > 0) {
            sb.append("🔥 *MVP / TOP FRAGGER:* ${mvpTeam.teamName} (${mvpTeam.killPts} Kills)\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━\n")
        sb.append("`#  TEAM            WWCD  KILLS  PTS`\n")
        standings.forEachIndexed { index, team ->
            val rankStr = (index + 1).toString().padStart(2, '0')
            val nameStr = team.teamName.take(14).padEnd(14, ' ')
            sb.append("`$rankStr $nameStr  ${team.wwcd}     ${team.killPts.toString().padStart(2, ' ')}    ${team.totalPts.toString().padStart(3, ' ')}`\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━\n")
        sb.append("⚡ ${tournament.watermark}")
        return sb.toString()
    }

    if (posterMode == "STANDINGS" && standings.isNotEmpty()) {
        UniversalPosterDialog(
            title = "HD STANDINGS POSTER",
            watermark = tournament.watermark,
            onWatermarkChange = { onUpdateTournament(tournament.copy(watermark = it)) },
            onDismiss = { posterMode = null }
        ) { theme, logo, bg, wm ->
            generateStandingsPoster(tournament.name, tournament.savedMatches.size, standings, theme, logo, bg, wm)
        }
    }

    if (posterMode == "CHAMPION" && standings.isNotEmpty()) {
        UniversalPosterDialog(
            title = "WINNER & MVP POSTER",
            watermark = tournament.watermark,
            onWatermarkChange = { onUpdateTournament(tournament.copy(watermark = it)) },
            onDismiss = { posterMode = null }
        ) { theme, logo, bg, wm ->
            generateChampionMvpPoster(tournament.name, standings.first(), mvpTeam, theme, logo, bg, wm)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (mvpTeam != null && mvpTeam.killPts > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark, RoundedCornerShape(14.dp))
                    .border(1.dp, NeonYellow.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(28.dp))
                    Column {
                        Text("TOP FRAGGER / MVP", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        Text(mvpTeam.teamName, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("${mvpTeam.killPts} KILLS", color = NeonCyan, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SAVED MATCHES (${tournament.savedMatches.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (tournament.savedMatches.isNotEmpty()) {
                TextButton(onClick = { onUpdateTournament(tournament.copy(savedMatches = emptyList())) }) {
                    Text("Reset All", color = Color(0xFFFF5252), fontSize = 12.sp)
                }
            }
        }

        if (tournament.savedMatches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tournament.savedMatches.forEachIndexed { idx, match ->
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF232836), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Match ${match.matchNumber}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = {
                                val updated = tournament.savedMatches.toMutableList().apply { removeAt(idx) }
                                onUpdateTournament(tournament.copy(savedMatches = updated))
                            },
                            modifier = Modifier.size(18.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Match", tint = Color(0xFFFF5252), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1F2430), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
            Text("TEAM", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("MP", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
            Text("WWCD", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
            Text("PLC", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
            Text("KILLS", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
            Text("PTS", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(36.dp))
        }

        if (standings.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No matches saved yet.\nScan a match in OCR tab & tap 'Save to Standings'.", color = TextSecondary, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(standings) { index, team ->
                    val rankColor = when (index) {
                        0 -> Color(0xFFFFD700)
                        1 -> Color(0xFFC0C0C0)
                        2 -> Color(0xFFCD7F32)
                        else -> TextSecondary
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardDark, RoundedCornerShape(10.dp))
                            .border(
                                width = if (index < 3) 1.dp else 0.dp,
                                color = if (index < 3) rankColor.copy(alpha = 0.4f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", color = rankColor, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.width(26.dp))
                        Text(team.teamName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${team.matchesPlayed}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(28.dp))
                        Text("${team.wwcd}", color = NeonYellow, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(42.dp))
                        Text("${team.placePts}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(34.dp))
                        Text("${team.killPts}", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(40.dp))
                        Text("${team.totalPts}", color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.width(36.dp))
                    }
                }
            }
        }

        // 2 Poster Buttons Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (standings.isEmpty()) Toast.makeText(context, "Save at least 1 match first!", Toast.LENGTH_SHORT).show()
                    else posterMode = "STANDINGS"
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("TABLE POSTER", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    if (standings.isEmpty()) Toast.makeText(context, "Save at least 1 match first!", Toast.LENGTH_SHORT).show()
                    else posterMode = "CHAMPION"
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("WWCD & MVP", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }

        // Text Copy & Share Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (standings.isEmpty()) return@Button
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Overall Standings", buildFormattedStandings()))
                    Toast.makeText(context, "Standings Copied!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("COPY TEXT", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    if (standings.isEmpty()) return@Button
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, buildFormattedStandings())
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Overall Standings"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("SHARE TEXT", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
