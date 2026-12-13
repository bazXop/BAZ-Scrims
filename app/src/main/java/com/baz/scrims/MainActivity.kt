package com.baz.scrims

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BazScrimsTheme {
                BazScrimsApp()
            }
        }
    }
}

val BgDark = Color(0xFF0D0F14)
val CardDark = Color(0xFF171A21)
val NeonYellow = Color(0xFFFFD600)
val NeonCyan = Color(0xFF00E5FF)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF9EA6B8)

@Composable
fun BazScrimsTheme(content: @Composable () -> Unit) {
    val darkColors = darkColorScheme(
        primary = NeonYellow,
        secondary = NeonCyan,
        background = BgDark,
        surface = CardDark,
        onPrimary = Color.Black,
        onBackground = TextPrimary,
        onSurface = TextPrimary
    )
    MaterialTheme(colorScheme = darkColors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazScrimsApp() {
    val context = LocalContext.current
    val initialData = remember { StorageHelper.load(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var tournamentName by remember { mutableStateOf(initialData.tournamentName) }
    var roomId by remember { mutableStateOf(initialData.roomId) }
    var roomPass by remember { mutableStateOf(initialData.roomPass) }
    var mapAndTime by remember { mutableStateOf(initialData.mapAndTime) }
    var pointSystem by remember { mutableStateOf(initialData.pointSystem) }

    val teams = remember { mutableStateListOf<String>().apply { addAll(initialData.teams) } }
    val savedMatches = remember { mutableStateListOf<SavedMatch>().apply { addAll(initialData.savedMatches) } }

    // Auto-save whenever any data changes
    LaunchedEffect(
        tournamentName, roomId, roomPass, mapAndTime, pointSystem,
        teams.toList(), savedMatches.toList()
    ) {
        StorageHelper.save(
            context,
            SavedAppData(
                tournamentName = tournamentName,
                roomId = roomId,
                roomPass = roomPass,
                mapAndTime = mapAndTime,
                pointSystem = pointSystem,
                teams = teams.toList(),
                savedMatches = savedMatches.toList()
            )
        )
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BAZ ", color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        Text("SCRIMS", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardDark)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.FormatListNumbered, contentDescription = "Slot List") },
                    label = { Text("Slot List") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = NeonYellow,
                        indicatorColor = NeonYellow,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DocumentScanner, contentDescription = "OCR Scan") },
                    label = { Text("OCR Scan") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = NeonYellow,
                        indicatorColor = NeonYellow,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Standings") },
                    label = { Text("Standings") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = NeonYellow,
                        indicatorColor = NeonYellow,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> SlotListScreen(
                    tournamentName = tournamentName,
                    onTournamentNameChange = { tournamentName = it },
                    roomId = roomId,
                    onRoomIdChange = { roomId = it },
                    roomPass = roomPass,
                    onRoomPassChange = { roomPass = it },
                    mapAndTime = mapAndTime,
                    onMapAndTimeChange = { mapAndTime = it },
                    pointSystem = pointSystem,
                    onTogglePointSystem = {
                        pointSystem = if (pointSystem.startsWith("Official")) "Classic (15-12-10)" else "Official (10-6-5)"
                    },
                    teams = teams
                )
                1 -> OcrScannerScreen(
                    pointSystem = pointSystem,
                    onSaveMatch = { matchRows ->
                        val nextNum = (savedMatches.maxOfOrNull { it.matchNumber } ?: 0) + 1
                        savedMatches.add(SavedMatch(nextNum, matchRows))
                        Toast.makeText(context, "Match $nextNum saved to Standings!", Toast.LENGTH_SHORT).show()
                        selectedTab = 2
                    }
                )
                2 -> StandingsScreen(
                    tournamentName = tournamentName,
                    pointSystem = pointSystem,
                    savedMatches = savedMatches
                )
            }
        }
    }
}

@Composable
fun SlotListScreen(
    tournamentName: String,
    onTournamentNameChange: (String) -> Unit,
    roomId: String,
    onRoomIdChange: (String) -> Unit,
    roomPass: String,
    onRoomPassChange: (String) -> Unit,
    mapAndTime: String,
    onMapAndTimeChange: (String) -> Unit,
    pointSystem: String,
    onTogglePointSystem: () -> Unit,
    teams: MutableList<String>
) {
    val context = LocalContext.current
    var newTeamName by remember { mutableStateOf("") }

    fun buildFormattedSlotList(): String {
        val sb = StringBuilder()
        sb.append("🏆 *$tournamentName* 🏆\n")
        sb.append("🗺️ $mapAndTime\n")
        sb.append("📊 Points: $pointSystem\n")
        if (roomId.isNotBlank() || roomPass.isNotBlank()) {
            sb.append("🔑 *ID:* ${roomId.ifBlank { "TBA" }}  |  *PASS:* ${roomPass.ifBlank { "TBA" }}\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━\n")
        sb.append("📋 *SLOT LIST*\n")
        if (teams.isEmpty()) {
            sb.append("(No teams added yet)\n")
        } else {
            teams.forEachIndexed { index, team ->
                val slotNum = (index + 1).toString().padStart(2, '0')
                sb.append("Slot $slotNum : $team\n")
            }
        }
        sb.append("━━━━━━━━━━━━━━━━━━\n")
        sb.append("⚡ Powered by BAZ Scrims")
        return sb.toString()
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
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("MATCH & ROOM SETUP", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = tournamentName,
                onValueChange = onTournamentNameChange,
                label = { Text("Tournament / Scrim Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = roomId,
                    onValueChange = onRoomIdChange,
                    label = { Text("Room ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = roomPass,
                    onValueChange = onRoomPassChange,
                    label = { Text("Password") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mapAndTime,
                    onValueChange = onMapAndTimeChange,
                    label = { Text("Map & Time") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onTogglePointSystem,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                    modifier = Modifier.align(Alignment.CenterVertically).height(54.dp)
                ) {
                    Text(if (pointSystem.startsWith("Official")) "10-6-5" else "15-12-10", color = NeonYellow, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newTeamName,
                onValueChange = { newTeamName = it },
                label = { Text("Add Team (Slot ${teams.size + 1})") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val trimmed = newTeamName.trim()
                    if (trimmed.isNotEmpty() && teams.size < 25) {
                        teams.add(trimmed)
                        newTeamName = ""
                    } else if (teams.size >= 25) {
                        Toast.makeText(context, "Max 25 slots full!", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.height(54.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Black)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SLOT LIST (${teams.size}/25)", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            if (teams.isNotEmpty()) {
                TextButton(onClick = { teams.clear() }) {
                    Text("Clear All", color = Color(0xFFFF5252), fontSize = 12.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(teams) { index, team ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardDark, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .background(NeonYellow.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "#${(index + 1).toString().padStart(2, '0')}",
                                color = NeonYellow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Text(team, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    IconButton(onClick = { teams.removeAt(index) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = TextSecondary)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Slot List", buildFormattedSlotList()))
                    Toast.makeText(context, "Slot List Copied!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("COPY", color = TextPrimary, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, buildFormattedSlotList())
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Slot List"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SHARE", color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
