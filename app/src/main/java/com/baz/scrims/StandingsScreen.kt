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

data class SavedMatch(
    val matchNumber: Int,
    val rows: List<MatchResultRow>
)

data class TeamStanding(
    val teamName: String,
    val matchesPlayed: Int,
    val wwcd: Int,
    val placePts: Int,
    val killPts: Int,
    val totalPts: Int
)

fun computeOverallStandings(
    matches: List<SavedMatch>,
    isOfficial: Boolean
): List<TeamStanding> {
    val map = linkedMapOf<String, MutableList<Pair<String, MatchResultRow>>>()

    for (match in matches) {
        for (row in match.rows) {
            val cleanName = row.teamName.trim()
            if (cleanName.isEmpty()) continue
            val key = cleanName.lowercase()
            map.getOrPut(key) { mutableListOf() }.add(cleanName to row)
        }
    }

    return map.values.map { entries ->
        val displayName = entries.first().first
        var wwcd = 0
        var placePts = 0
        var killPts = 0

        for ((_, row) in entries) {
            if (row.rank == 1) wwcd++
            placePts += calculatePlacementPoints(row.rank, isOfficial)
            killPts += row.kills
        }

        TeamStanding(
            teamName = displayName,
            matchesPlayed = entries.size,
            wwcd = wwcd,
            placePts = placePts,
            killPts = killPts,
            totalPts = placePts + killPts
        )
    }.sortedWith(
        compareByDescending<TeamStanding> { it.totalPts }
            .thenByDescending { it.wwcd }
            .thenByDescending { it.killPts }
            .thenByDescending { it.placePts }
    )
}

@Composable
fun StandingsScreen(
    tournamentName: String,
    pointSystem: String,
    savedMatches: MutableList<SavedMatch>
) {
    val context = LocalContext.current
    val isOfficial = pointSystem.startsWith("Official")
    val standings = computeOverallStandings(savedMatches, isOfficial)
    val mvpTeam = standings.maxByOrNull { it.killPts }

    var showPosterDialog by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableStateOf(PosterTheme.CYBER_GOLD) }
    var customLogoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    customLogoBitmap = BitmapFactory.decodeStream(stream)
                }
                Toast.makeText(context, "Custom Logo Added!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load logo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun buildFormattedStandings(): String {
        val sb = StringBuilder()
        sb.append("🏆 *$tournamentName - OVERALL STANDINGS* 🏆\n")
        sb.append("📊 Matches: ${savedMatches.size}  |  System: ${if (isOfficial) "10-6-5" else "15-12-10"}\n")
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
        sb.append("⚡ Powered by BAZ Scrims")
        return sb.toString()
    }

    if (showPosterDialog && standings.isNotEmpty()) {
        val previewBitmap = remember(selectedTheme, standings, tournamentName, customLogoBitmap) {
            generateStandingsPoster(tournamentName, savedMatches.size, standings, selectedTheme, customLogoBitmap)
        }

        Dialog(onDismissRequest = { showPosterDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark, RoundedCornerShape(16.dp))
                    .border(1.dp, NeonYellow.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("HD ESPORTS POSTER", color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    TextButton(
                        onClick = { logoPicker.launch("image/*") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (customLogoBitmap == null) "ADD LOGO" else "CHANGE LOGO", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Theme Selector Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PosterTheme.entries.forEach { theme ->
                        val isSelected = theme == selectedTheme
                        Button(
                            onClick = { selectedTheme = theme },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) NeonYellow else Color(0xFF232836)
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                theme.label,
                                color = if (isSelected) Color.Black else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Poster Preview
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Points Table Poster",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgDark)
                )

                // Save & Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val savedUri = savePosterToGallery(context, previewBitmap, tournamentName)
                            if (savedUri != null) {
                                Toast.makeText(context, "Saved to Pictures/BAZ Scrims!", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Failed to save poster", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SAVE", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }

                    Button(
                        onClick = {
                            sharePosterImage(context, previewBitmap, tournamentName)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                        modifier = Modifier.weight(1f).height(46.dp),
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
            Text("SAVED MATCHES (${savedMatches.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (savedMatches.isNotEmpty()) {
                TextButton(onClick = { savedMatches.clear() }) {
                    Text("Reset All", color = Color(0xFFFF5252), fontSize = 12.sp)
                }
            }
        }

        if (savedMatches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                savedMatches.forEachIndexed { idx, match ->
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF232836), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Match ${match.matchNumber}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = { savedMatches.removeAt(idx) },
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
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No matches saved yet.\nScan a match in OCR tab & tap 'Save to Standings'.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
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
                        Text(
                            team.teamName,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${team.matchesPlayed}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(28.dp))
                        Text("${team.wwcd}", color = NeonYellow, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(42.dp))
                        Text("${team.placePts}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(34.dp))
                        Text("${team.killPts}", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(40.dp))
                        Text("${team.totalPts}", color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.width(36.dp))
                    }
                }
            }
        }

        // Export HD Poster Button
        Button(
            onClick = {
                if (standings.isEmpty()) {
                    Toast.makeText(context, "Save at least 1 match first!", Toast.LENGTH_SHORT).show()
                } else {
                    showPosterDialog = true
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Image, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("EXPORT HD POSTER", color = Color.Black, fontWeight = FontWeight.ExtraBold)
        }

        // Text Copy & Share Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (standings.isEmpty()) {
                        Toast.makeText(context, "Standings empty!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Overall Standings", buildFormattedStandings()))
                    Toast.makeText(context, "Standings Copied!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("COPY TEXT", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Button(
                onClick = {
                    if (standings.isEmpty()) {
                        Toast.makeText(context, "Standings empty!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, buildFormattedStandings())
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Overall Standings"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("SHARE TEXT", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
