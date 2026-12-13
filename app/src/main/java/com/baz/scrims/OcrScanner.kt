package com.baz.scrims

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

data class MatchResultRow(
    val id: Int,
    var rank: Int,
    var teamName: String,
    var kills: Int
)

fun calculatePlacementPoints(rank: Int, isOfficial: Boolean): Int {
    return if (isOfficial) {
        when (rank) {
            1 -> 10
            2 -> 6
            3 -> 5
            4 -> 4
            5 -> 3
            6 -> 2
            7, 8 -> 1
            else -> 0
        }
    } else {
        when (rank) {
            1 -> 15
            2 -> 12
            3 -> 10
            4 -> 8
            5 -> 6
            6 -> 4
            7 -> 2
            8, 9, 10, 11, 12 -> 1
            else -> 0
        }
    }
}

fun parseOcrTextToResults(rawText: String): List<MatchResultRow> {
    val lines = rawText.lines().map { it.trim() }.filter { it.length >= 2 }
    val parsed = mutableListOf<MatchResultRow>()
    var autoRank = 1

    val ignoreWords = listOf("match", "result", "classic", "erangel", "miramar", "sanhok", "livik", "rank", "kills", "finishes", "damage", "survival", "continue", "report", "share")

    for (line in lines) {
        val lower = line.lowercase()
        if (ignoreWords.any { lower == it || lower.startsWith("total ") }) continue

        val numbers = Regex("\\d+").findAll(line).map { it.value.toIntOrNull() ?: 0 }.toList()
        val textOnly = line.replace(Regex("[#\\d:|\\-/]"), " ").replace(Regex("\\s+"), " ").trim()

        if (textOnly.length >= 2) {
            val detectedRank = if (numbers.isNotEmpty() && numbers.first() in 1..25) numbers.first() else autoRank
            val detectedKills = if (numbers.size >= 2 && numbers.last() in 0..40) numbers.last()
            else if (numbers.size == 1 && numbers.first() != detectedRank && numbers.first() in 0..40) numbers.first()
            else 0

            parsed.add(
                MatchResultRow(
                    id = autoRank,
                    rank = detectedRank,
                    teamName = textOnly.take(18),
                    kills = detectedKills
                )
            )
            autoRank++
            if (parsed.size >= 25) break
        }
    }
    return parsed
}

@Composable
fun OcrScannerScreen(
    pointSystem: String,
    onSaveMatch: (List<MatchResultRow>) -> Unit
) {
    val context = LocalContext.current
    val isOfficial = pointSystem.startsWith("Official")

    var isScanning by remember { mutableStateOf(false) }
    var rawOcrText by remember { mutableStateOf("") }
    var showRawText by remember { mutableStateOf(false) }
    val results = remember { mutableStateListOf<MatchResultRow>() }
    var nextId by remember { mutableIntStateOf(100) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isScanning = true
            try {
                val image = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        rawOcrText = visionText.text
                        val extracted = parseOcrTextToResults(visionText.text)
                        results.clear()
                        results.addAll(extracted)
                        isScanning = false
                        Toast.makeText(context, "Scanned ${extracted.size} rows! Verify & Save.", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        isScanning = false
                        Toast.makeText(context, "Scan failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            } catch (e: Exception) {
                isScanning = false
                Toast.makeText(context, "Error loading image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF262B36), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("AUTO OCR SCANNER", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isOfficial) "Mode: 10-6-5" else "Mode: 15-12-10",
                    color = NeonYellow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = { imagePicker.launch("image/*") },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isScanning
            ) {
                if (isScanning) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("SCANNING SCREENSHOT...", color = Color.Black, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.DocumentScanner, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("UPLOAD RESULT SCREENSHOT", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (rawOcrText.isNotEmpty()) {
                    TextButton(onClick = { showRawText = !showRawText }) {
                        Text(if (showRawText) "Hide Raw Text" else "View Raw Text", color = NeonCyan, fontSize = 12.sp)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                TextButton(onClick = {
                    results.add(MatchResultRow(nextId++, results.size + 1, "New Team", 0))
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(16.dp))
                    Text(" Add Row", color = NeonYellow, fontSize = 12.sp)
                }
            }

            if (showRawText && rawOcrText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 100.dp)
                        .background(BgDark, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(rawOcrText, color = TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("RANK", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp))
            Text("TEAM / PLAYER", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("KILLS", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(58.dp))
            Text("PTS", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
            Spacer(Modifier.width(28.dp))
        }

        if (results.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No match results scanned yet.", color = TextSecondary, fontSize = 14.sp)
                    TextButton(onClick = {
                        results.add(MatchResultRow(nextId++, 1, "Team BAZ", 8))
                    }) {
                        Text("+ Add Manual Entry", color = NeonCyan)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(results, key = { _, item -> item.id }) { index, row ->
                    val totalPts = calculatePlacementPoints(row.rank, isOfficial) + row.kills

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardDark, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = if (row.rank == 0) "" else row.rank.toString(),
                            onValueChange = { v ->
                                results[index] = row.copy(rank = v.filter { it.isDigit() }.toIntOrNull() ?: 0)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(52.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = NeonYellow, fontWeight = FontWeight.Bold)
                        )

                        OutlinedTextField(
                            value = row.teamName,
                            onValueChange = { v ->
                                results[index] = row.copy(teamName = v)
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = TextPrimary)
                        )

                        OutlinedTextField(
                            value = row.kills.toString(),
                            onValueChange = { v ->
                                results[index] = row.copy(kills = v.filter { it.isDigit() }.toIntOrNull() ?: 0)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(56.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                        )

                        Text(
                            text = "$totalPts",
                            color = NeonYellow,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            modifier = Modifier.width(38.dp)
                        )

                        IconButton(
                            onClick = { results.removeAt(index) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Save Match Button
            Button(
                onClick = {
                    onSaveMatch(results.map { it.copy() })
                    results.clear()
                    rawOcrText = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text("SAVE MATCH TO STANDINGS", color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
