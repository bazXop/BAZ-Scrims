package com.baz.scrims

data class SlotEntry(
    val name: String,
    val isPaid: Boolean = false
)

data class MatchResultRow(
    val id: Int,
    var rank: Int,
    var teamName: String,
    var kills: Int
)

data class SavedMatch(
    val matchNumber: Int,
    val rows: List<MatchResultRow>
)

data class PointConfig(
    val label: String = "Official (10-6-5)",
    val perKill: Int = 1,
    val placementPoints: List<Int> = listOf(10, 6, 5, 4, 3, 2, 1, 1, 0, 0, 0, 0)
) {
    fun getPlacementPts(rank: Int): Int {
        return if (rank in 1..placementPoints.size) placementPoints[rank - 1] else 0
    }

    fun getTotalPts(rank: Int, kills: Int): Int {
        return getPlacementPts(rank) + (kills * perKill)
    }

    companion object {
        fun official() = PointConfig("Official (10-6-5)", 1, listOf(10, 6, 5, 4, 3, 2, 1, 1, 0, 0, 0, 0))
        fun classic() = PointConfig("Classic (15-12-10)", 1, listOf(15, 12, 10, 8, 6, 4, 2, 1, 1, 1, 1, 1))
    }
}

data class TournamentData(
    val id: String,
    val name: String = "BAZ T3 SCRIMS",
    val roomId: String = "",
    val roomPass: String = "",
    val mapAndTime: String = "Erangel | 9:00 PM",
    val entryFee: Int = 50,
    val watermark: String = "POWERED BY BAZ SCRIMS",
    val pointConfig: PointConfig = PointConfig.official(),
    val slots: List<SlotEntry> = emptyList(),
    val savedMatches: List<SavedMatch> = emptyList()
)

data class AppState(
    val activeTournamentId: String,
    val tournaments: List<TournamentData>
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
    pointConfig: PointConfig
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
            placePts += pointConfig.getPlacementPts(row.rank)
            killPts += row.kills
        }

        TeamStanding(
            teamName = displayName,
            matchesPlayed = entries.size,
            wwcd = wwcd,
            placePts = placePts,
            killPts = killPts,
            totalPts = placePts + (killPts * pointConfig.perKill)
        )
    }.sortedWith(
        compareByDescending<TeamStanding> { it.totalPts }
            .thenByDescending { it.wwcd }
            .thenByDescending { it.killPts }
            .thenByDescending { it.placePts }
    )
}
