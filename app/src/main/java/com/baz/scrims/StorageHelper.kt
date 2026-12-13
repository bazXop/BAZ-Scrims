package com.baz.scrims

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object StorageHelper {
    private const val PREF_NAME = "baz_scrims_v2_prefs"
    private const val KEY_STATE = "app_state_v2"

    fun save(context: Context, state: AppState) {
        try {
            val root = JSONObject().apply {
                put("activeTournamentId", state.activeTournamentId)
                val tArr = JSONArray()
                state.tournaments.forEach { t ->
                    val tObj = JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("roomId", t.roomId)
                        put("roomPass", t.roomPass)
                        put("mapAndTime", t.mapAndTime)
                        put("entryFee", t.entryFee)
                        put("watermark", t.watermark)

                        val pcObj = JSONObject().apply {
                            put("label", t.pointConfig.label)
                            put("perKill", t.pointConfig.perKill)
                            val pArr = JSONArray()
                            t.pointConfig.placementPoints.forEach { pArr.put(it) }
                            put("placementPoints", pArr)
                        }
                        put("pointConfig", pcObj)

                        val slotsArr = JSONArray()
                        t.slots.forEach { s ->
                            slotsArr.put(JSONObject().apply {
                                put("name", s.name)
                                put("isPaid", s.isPaid)
                            })
                        }
                        put("slots", slotsArr)

                        val matchesArr = JSONArray()
                        t.savedMatches.forEach { m ->
                            val mObj = JSONObject().apply {
                                put("matchNumber", m.matchNumber)
                                val rArr = JSONArray()
                                m.rows.forEach { r ->
                                    rArr.put(JSONObject().apply {
                                        put("id", r.id)
                                        put("rank", r.rank)
                                        put("teamName", r.teamName)
                                        put("kills", r.kills)
                                    })
                                }
                                put("rows", rArr)
                            }
                            matchesArr.put(mObj)
                        }
                        put("savedMatches", matchesArr)
                    }
                    tArr.put(tObj)
                }
                put("tournaments", tArr)
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATE, root.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun load(context: Context): AppState {
        val defaultT = TournamentData(id = "default_1")
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STATE, null) ?: return AppState(defaultT.id, listOf(defaultT))

        return try {
            val root = JSONObject(raw)
            val activeId = root.optString("activeTournamentId", defaultT.id)
            val tArr = root.optJSONArray("tournaments") ?: return AppState(defaultT.id, listOf(defaultT))
            val list = mutableListOf<TournamentData>()

            for (i in 0 until tArr.length()) {
                val tObj = tArr.getJSONObject(i)
                val pcObj = tObj.optJSONObject("pointConfig")
                val pointConfig = if (pcObj != null) {
                    val pArr = pcObj.optJSONArray("placementPoints")
                    val pts = mutableListOf<Int>()
                    if (pArr != null) {
                        for (k in 0 until pArr.length()) pts.add(pArr.optInt(k, 0))
                    }
                    PointConfig(
                        label = pcObj.optString("label", "Custom"),
                        perKill = pcObj.optInt("perKill", 1),
                        placementPoints = if (pts.isNotEmpty()) pts else PointConfig.official().placementPoints
                    )
                } else PointConfig.official()

                val slots = mutableListOf<SlotEntry>()
                val sArr = tObj.optJSONArray("slots")
                if (sArr != null) {
                    for (k in 0 until sArr.length()) {
                        val sObj = sArr.getJSONObject(k)
                        slots.add(SlotEntry(sObj.optString("name", ""), sObj.optBoolean("isPaid", false)))
                    }
                }

                val matches = mutableListOf<SavedMatch>()
                val mArr = tObj.optJSONArray("savedMatches")
                if (mArr != null) {
                    for (k in 0 until mArr.length()) {
                        val mObj = mArr.getJSONObject(k)
                        val rows = mutableListOf<MatchResultRow>()
                        val rArr = mObj.optJSONArray("rows")
                        if (rArr != null) {
                            for (j in 0 until rArr.length()) {
                                val rObj = rArr.getJSONObject(j)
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
                        matches.add(SavedMatch(mObj.optInt("matchNumber", k + 1), rows))
                    }
                }

                list.add(
                    TournamentData(
                        id = tObj.optString("id", "t_$i"),
                        name = tObj.optString("name", "BAZ T3 SCRIMS"),
                        roomId = tObj.optString("roomId", ""),
                        roomPass = tObj.optString("roomPass", ""),
                        mapAndTime = tObj.optString("mapAndTime", "Erangel | 9:00 PM"),
                        entryFee = tObj.optInt("entryFee", 50),
                        watermark = tObj.optString("watermark", "POWERED BY BAZ SCRIMS"),
                        pointConfig = pointConfig,
                        slots = slots,
                        savedMatches = matches
                    )
                )
            }

            if (list.isEmpty()) AppState(defaultT.id, listOf(defaultT))
            else AppState(
                activeTournamentId = if (list.any { it.id == activeId }) activeId else list.first().id,
                tournaments = list
            )
        } catch (_: Exception) {
            AppState(defaultT.id, listOf(defaultT))
        }
    }
}
