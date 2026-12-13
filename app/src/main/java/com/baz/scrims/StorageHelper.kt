package com.baz.scrims

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedAppData(
    val tournamentName: String = "BAZ T3 SCRIMS",
    val roomId: String = "",
    val roomPass: String = "",
    val mapAndTime: String = "Erangel | 9:00 PM",
    val pointSystem: String = "Official (10-6-5)",
    val teams: List<String> = emptyList(),
    val savedMatches: List<SavedMatch> = emptyList()
)

object StorageHelper {
    private const val PREF_NAME = "baz_scrims_prefs"
    private const val KEY_DATA = "app_data_json"

    fun save(context: Context, data: SavedAppData) {
        try {
            val root = JSONObject().apply {
                put("tournamentName", data.tournamentName)
                put("roomId", data.roomId)
                put("roomPass", data.roomPass)
                put("mapAndTime", data.mapAndTime)
                put("pointSystem", data.pointSystem)

                val teamsArr = JSONArray()
                data.teams.forEach { teamsArr.put(it) }
                put("teams", teamsArr)

                val matchesArr = JSONArray()
                data.savedMatches.forEach { match ->
                    val mObj = JSONObject()
                    mObj.put("matchNumber", match.matchNumber)
                    val rowsArr = JSONArray()
                    match.rows.forEach { row ->
                        val rObj = JSONObject().apply {
                            put("id", row.id)
                            put("rank", row.rank)
                            put("teamName", row.teamName)
                            put("kills", row.kills)
                        }
                        rowsArr.put(rObj)
                    }
                    mObj.put("rows", rowsArr)
                    matchesArr.put(mObj)
                }
                put("savedMatches", matchesArr)
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DATA, root.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun load(context: Context): SavedAppData {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DATA, null) ?: return SavedAppData()

        return try {
            val root = JSONObject(raw)
            val teams = mutableListOf<String>()
            val teamsArr = root.optJSONArray("teams")
            if (teamsArr != null) {
                for (i in 0 until teamsArr.length()) {
                    teams.add(teamsArr.getString(i))
                }
            }

            val matches = mutableListOf<SavedMatch>()
            val matchesArr = root.optJSONArray("savedMatches")
            if (matchesArr != null) {
                for (i in 0 until matchesArr.length()) {
                    val mObj = matchesArr.getJSONObject(i)
                    val matchNum = mObj.optInt("matchNumber", i + 1)
                    val rows = mutableListOf<MatchResultRow>()
                    val rowsArr = mObj.optJSONArray("rows")
                    if (rowsArr != null) {
                        for (j in 0 until rowsArr.length()) {
                            val rObj = rowsArr.getJSONObject(j)
                            rows.add(
                                MatchResultRow(
                                    id = rObj.optInt("id", j),
                                    rank = rObj.optInt("rank", j + 1),
                                    teamName = rObj.optString("teamName", ""),
                                    kills = rObj.optInt("kills", 0)
                                )
                            )
                        }
                    }
                    matches.add(SavedMatch(matchNum, rows))
                }
            }

            SavedAppData(
                tournamentName = root.optString("tournamentName", "BAZ T3 SCRIMS"),
                roomId = root.optString("roomId", ""),
                roomPass = root.optString("roomPass", ""),
                mapAndTime = root.optString("mapAndTime", "Erangel | 9:00 PM"),
                pointSystem = root.optString("pointSystem", "Official (10-6-5)"),
                teams = teams,
                savedMatches = matches
            )
        } catch (_: Exception) {
            SavedAppData()
        }
    }
}
