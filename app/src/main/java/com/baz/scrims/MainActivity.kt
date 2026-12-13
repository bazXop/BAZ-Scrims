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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.window.Dialog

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
val GreenPaid = Color(0xFF00E676)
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
    val initialState = remember { StorageHelper.load(context) }

    var activeId by remember { mutableStateOf(initialState.activeTournamentId) }
    val tournaments = remember { mutableStateListOf<TournamentData>().apply { addAll(initialState.tournaments) } }
    var selectedTab by remember { mutableIntStateOf(0) }

    var showTournamentDialog by remember { mutableStateOf(false) }
    var showPointEditorDialog by remember { mutableStateOf(false) }

    val activeIndex = tournaments.indexOfFirst { it.id == activeId }.let { if (it >= 0) it else 0 }
    val activeTournament = tournaments[activeIndex]

    fun updateActive(updated: TournamentData) {
        tournaments[activeIndex] = updated
    }

    LaunchedEffect(activeId, tournaments.toList()) {
        StorageHelper.save(context, AppState(activeId, tournaments.toList()))
    }

    if (showTournamentDialog) {
        MultiTournamentDialog(
            tournaments = tournaments,
            activeId = activeId,
            onSelect = { activeId = it; showTournamentDialog = false },
            onCreate = { newName ->
                val newT = TournamentData(id = "t_${System.currentTimeMillis()}", name = newName)
                tournaments.add(newT)
                activeId = newT.id
                showTournamentDialog = false
            },
            onDelete = { idToDelete ->
                if (tournaments.size > 1) {
                    tournaments.removeAll { it.id == idToDelete }
                    if (activeId == idToDelete) activeId = tournaments.first().id
                } else {
                    Toast.makeText(context, "At least 1 tournament required", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showTournamentDialog = false }
        )
    }

    if (showPointEditorDialog) {
        PointSystemEditorDialog(
            currentConfig = activeTournament.pointConfig,
            onSave = { newConfig ->
                updateActive(activeTournament.copy(pointConfig = newConfig))
                showPointEditorDialog = false
                Toast.makeText(context, "Point System Updated!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPointEditorDialog = false }
        )
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("BAZ ", color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                            Text("SCRIMS", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                        Text(activeTournament.name, color = NeonCyan, fontSize = 11.sp, maxLines = 1)
                    }
                },
                actions = {
                    IconButton(onClick = { showPointEditorDialog = true }) {
                        Icon(Icons.Default.Tune, contentDescription = "Point System", tint = NeonCyan)
                    }
                    IconButton(onClick = { showTournamentDialog = true }) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Switch Tournament", tint = NeonYellow)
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
                    tournament = activeTournament,
                    onUpdateTournament = { updateActive(it) }
                )
                1 -> OcrScannerScreen(
                    pointConfig = activeTournament.pointConfig,
                    onSaveMatch = { matchRows ->
                        val nextNum = (activeTournament.savedMatches.maxOfOrNull { it.matchNumber } ?: 0) + 1
                        val updatedMatches = activeTournament.savedMatches + SavedMatch(nextNum, matchRows)
                        updateActive(activeTournament.copy(savedMatches = updatedMatches))
                        Toast.makeText(context, "Match $nextNum saved!", Toast.LENGTH_SHORT).show()
                        selectedTab = 2
                    }
                )
                2 -> StandingsScreen(
                    tournament = activeTournament,
                    onUpdateTournament = { updateActive(it) }
                )
            }
        }
    }
}

@Composable
fun MultiTournamentDialog(
    tournaments: List<TournamentData>,
    activeId: String,
    onSelect: (String) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(16.dp))
                .border(1.dp, NeonYellow.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("TOURNAMENTS (${tournaments.size})", color = NeonYellow, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New Scrim / Tournament") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreate(newName.trim())
                            newName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                tournaments.forEach { t ->
                    val isActive = t.id == activeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isActive) NeonYellow.copy(alpha = 0.15f) else BgDark, RoundedCornerShape(10.dp))
                            .border(1.dp, if (isActive) NeonYellow else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { onSelect(t.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, color = if (isActive) NeonYellow else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${t.slots.size} Slots  •  ${t.savedMatches.size} Matches", color = TextSecondary, fontSize = 11.sp)
                        }
                        if (tournaments.size > 1) {
                            IconButton(onClick = { onDelete(t.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PointSystemEditorDialog(
    currentConfig: PointConfig,
    onSave: (PointConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var perKill by remember { mutableStateOf(currentConfig.perKill.toString()) }
    val pts = remember { mutableStateListOf<String>().apply { addAll(currentConfig.placementPoints.map { it.toString() }) } }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(16.dp))
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("CUSTOM POINT SYSTEM", color = NeonCyan, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val off = PointConfig.official()
                        perKill = off.perKill.toString()
                        pts.clear(); pts.addAll(off.placementPoints.map { it.toString() })
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("10-6-5", color = NeonYellow, fontSize = 12.sp) }

                OutlinedButton(
                    onClick = {
                        val cls = PointConfig.classic()
                        perKill = cls.perKill.toString()
                        pts.clear(); pts.addAll(cls.placementPoints.map { it.toString() })
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("15-12-10", color = NeonCyan, fontSize = 12.sp) }
            }

            OutlinedTextField(
                value = perKill,
                onValueChange = { perKill = it.filter { c -> c.isDigit() } },
                label = { Text("Points Per Kill") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("PLACEMENT POINTS (RANK #1 - #12)", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(210.dp).verticalScroll(rememberScrollState())) {
                for (row in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 3) {
                            val idx = row * 3 + col
                            OutlinedTextField(
                                value = pts[idx],
                                onValueChange = { pts[idx] = it.filter { c -> c.isDigit() } },
                                label = { Text("#${idx + 1}", fontSize = 10.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val killVal = perKill.toIntOrNull() ?: 1
                    val parsedPts = pts.map { it.toIntOrNull() ?: 0 }
                    val label = "Custom (${parsedPts.take(3).joinToString("-")})"
                    onSave(PointConfig(label, killVal, parsedPts))
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("SAVE POINT SYSTEM", color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun PrizePoolDialog(
    paidCount: Int,
    entryFee: Int,
    onDismiss: () -> Unit
) {
    val totalPool = paidCount * entryFee
    var firstPct by remember { mutableStateOf("50") }
    var secondPct by remember { mutableStateOf("25") }
    var thirdPct by remember { mutableStateOf("15") }
    var mvpPct by remember { mutableStateOf("10") }

    val p1 = (totalPool * (firstPct.toIntOrNull() ?: 0)) / 100
    val p2 = (totalPool * (secondPct.toIntOrNull() ?: 0)) / 100
    val p3 = (totalPool * (thirdPct.toIntOrNull() ?: 0)) / 100
    val pMvp = (totalPool * (mvpPct.toIntOrNull() ?: 0)) / 100

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(16.dp))
                .border(1.dp, GreenPaid.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("PRIZE POOL CALCULATOR", color = GreenPaid, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text("Paid Slots: $paidCount  ×  ₹$entryFee  =  ₹$totalPool", color = NeonYellow, fontWeight = FontWeight.Bold, fontSize = 15.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = firstPct, onValueChange = { firstPct = it.filter { c -> c.isDigit() } }, label = { Text("1st %") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = secondPct, onValueChange = { secondPct = it.filter { c -> c.isDigit() } }, label = { Text("2nd %") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = thirdPct, onValueChange = { thirdPct = it.filter { c -> c.isDigit() } }, label = { Text("3rd %") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = mvpPct, onValueChange = { mvpPct = it.filter { c -> c.isDigit() } }, label = { Text("MVP %") }, modifier = Modifier.weight(1f), singleLine = true)
            }

            Column(
                modifier = Modifier.fillMaxWidth().background(BgDark, RoundedCornerShape(10.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("🥇 1st Prize: ₹$p1", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("🥈 2nd Prize: ₹$p2", color = Color(0xFFC0C0C0), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("🥉 3rd Prize: ₹$p3", color = Color(0xFFCD7F32), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("🔥 MVP Prize: ₹$pMvp", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.fillMaxWidth()
            ) { Text("CLOSE", color = Color.Black, fontWeight = FontWeight.ExtraBold) }
        }
    }
}

@Composable
fun BulkPasteDialog(
    onImport: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var bulkText by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(16.dp))
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("BULK PASTE TEAMS", color = NeonCyan, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text("Paste WhatsApp slot list (1 team per line):", color = TextSecondary, fontSize = 12.sp)

            OutlinedTextField(
                value = bulkText,
                onValueChange = { bulkText = it },
                placeholder = { Text("1. Team BAZ\n2. Team Soul\n3. GodLike...") },
                modifier = Modifier.fillMaxWidth().height(180.dp)
            )

            Button(
                onClick = {
                    val cleaned = bulkText.lines()
                        .map { line ->
                            line.replace(Regex("^(slot\\s*\\d+\\s*[:\\-.]?|\\d+\\s*[.\\-):]|[-•*])\\s*", RegexOption.IGNORE_CASE), "")
                                .trim()
                        }
                        .filter { it.isNotEmpty() }
                    onImport(cleaned)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("IMPORT TEAMS", color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun SlotListScreen(
    tournament: TournamentData,
    onUpdateTournament: (TournamentData) -> Unit
) {
    val context = LocalContext.current
    var newTeamName by remember { mutableStateOf("") }
    var showBulkDialog by remember { mutableStateOf(false) }
    var showPrizeDialog by remember { mutableStateOf(false) }
    var showSlotPosterDialog by remember { mutableStateOf(false) }

    val paidCount = tournament.slots.count { it.isPaid }
    val totalCollected = paidCount * tournament.entryFee

    if (showBulkDialog) {
        BulkPasteDialog(
            onImport = { imported ->
                val remaining = (25 - tournament.slots.size).coerceAtLeast(0)
                val toAdd = imported.take(remaining).map { SlotEntry(it, false) }
                onUpdateTournament(tournament.copy(slots = tournament.slots + toAdd))
                Toast.makeText(context, "Imported ${toAdd.size} teams!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showBulkDialog = false }
        )
    }

    if (showPrizeDialog) {
        PrizePoolDialog(paidCount = paidCount, entryFee = tournament.entryFee, onDismiss = { showPrizeDialog = false })
    }

    if (showSlotPosterDialog) {
        UniversalPosterDialog(
            title = "HD SLOT LIST POSTER",
            watermark = tournament.watermark,
            onWatermarkChange = { onUpdateTournament(tournament.copy(watermark = it)) },
            onDismiss = { showSlotPosterDialog = false }
        ) { theme, logo, bg, wm ->
            generateSlotListPoster(
                tournament.name, tournament.mapAndTime, tournament.roomId, tournament.roomPass,
                tournament.slots, theme, logo, bg, wm
            )
        }
    }

    fun buildFormattedSlotList(): String {
        val sb = StringBuilder()
        sb.append("🏆 *${tournament.name}* 🏆\n")
        sb.append("🗺️ ${tournament.mapAndTime}\n")
        sb.append("📊 Points: ${tournament.pointConfig.label}\n")
        if (tournament.roomId.isNotBlank() || tournament.roomPass.isNotBlank()) {
            sb.append("🔑 *ID:* ${tournament.roomId.ifBlank { "TBA" }}  |  *PASS:* ${tournament.roomPass.ifBlank { "TBA" }}\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━\n")
        sb.append("📋 *SLOT LIST*\n")
        if (tournament.slots.isEmpty()) {
            sb.append("(No teams added yet)\n")
        } else {
            tournament.slots.forEachIndexed { index, slot ->
                val slotNum = (index + 1).toString().padStart(2, '0')
                val status = if (slot.isPaid) " ✅" else ""
                sb.append("Slot $slotNum : ${slot.name}$status\n")
            }
        }
        sb.append("━━━━━━━━━━━━━━━━━━\n")
        sb.append("⚡ ${tournament.watermark}")
        return sb.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Match & Room Details Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF262B36), RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tournament.name,
                    onValueChange = { onUpdateTournament(tournament.copy(name = it)) },
                    label = { Text("Tournament Name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f)
                )
                OutlinedTextField(
                    value = if (tournament.entryFee == 0) "" else tournament.entryFee.toString(),
                    onValueChange = { v -> onUpdateTournament(tournament.copy(entryFee = v.filter { it.isDigit() }.toIntOrNull() ?: 0)) },
                    label = { Text("Fee ₹", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tournament.roomId,
                    onValueChange = { onUpdateTournament(tournament.copy(roomId = it)) },
                    label = { Text("Room ID", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tournament.roomPass,
                    onValueChange = { onUpdateTournament(tournament.copy(roomPass = it)) },
                    label = { Text("Pass", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = tournament.mapAndTime,
                    onValueChange = { onUpdateTournament(tournament.copy(mapAndTime = it)) },
                    label = { Text("Map/Time", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }
        }

        // Paid Customs & Prize Pool Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A2226), RoundedCornerShape(10.dp))
                .border(1.dp, GreenPaid.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PAID: $paidCount/${tournament.slots.size}   •   COLLECTED: ₹$totalCollected", color = GreenPaid, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = { showPrizeDialog = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("PRIZE POOL", color = NeonYellow, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Add Team + Bulk Paste Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newTeamName,
                onValueChange = { newTeamName = it },
                label = { Text("Add Team (Slot ${tournament.slots.size + 1})", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val trimmed = newTeamName.trim()
                    if (trimmed.isNotEmpty() && tournament.slots.size < 25) {
                        onUpdateTournament(tournament.copy(slots = tournament.slots + SlotEntry(trimmed, false)))
                        newTeamName = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                modifier = Modifier.height(52.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Black)
            }
            Button(
                onClick = { showBulkDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.height(52.dp),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = "Bulk Paste", tint = NeonCyan)
            }
        }

        // Slot List Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SLOTS (${tournament.slots.size}/25) • Tap PAID badge to toggle", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (tournament.slots.isNotEmpty()) {
                TextButton(onClick = { onUpdateTournament(tournament.copy(slots = emptyList())) }, contentPadding = PaddingValues(0.dp)) {
                    Text("Clear All", color = Color(0xFFFF5252), fontSize = 11.sp)
                }
            }
        }

        // Teams List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(tournament.slots) { index, slot ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardDark, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .background(NeonYellow.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text("#${(index + 1).toString().padStart(2, '0')}", color = NeonYellow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Text(slot.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .background(if (slot.isPaid) GreenPaid.copy(alpha = 0.2f) else Color(0xFF2A2E39), RoundedCornerShape(6.dp))
                                .border(1.dp, if (slot.isPaid) GreenPaid else Color.Transparent, RoundedCornerShape(6.dp))
                                .clickable {
                                    val updated = tournament.slots.toMutableList().apply {
                                        this[index] = slot.copy(isPaid = !slot.isPaid)
                                    }
                                    onUpdateTournament(tournament.copy(slots = updated))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (slot.isPaid) "PAID" else "UNPAID",
                                color = if (slot.isPaid) GreenPaid else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        IconButton(
                            onClick = {
                                val updated = tournament.slots.toMutableList().apply { removeAt(index) }
                                onUpdateTournament(tournament.copy(slots = updated))
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = TextSecondary, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }

        // Bottom Actions: Slot Poster + Copy + Share
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showSlotPosterDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                modifier = Modifier.weight(1.2f).height(46.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("POSTER", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Slot List", buildFormattedSlotList()))
                    Toast.makeText(context, "Slot List Copied!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232836)),
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("COPY", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("SHARE", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }
}
