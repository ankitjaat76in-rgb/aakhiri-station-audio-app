package com.aakhiristation.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class PreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("aakhiri_station_prefs", Context.MODE_PRIVATE)

    private val _progressMap = MutableStateFlow(loadProgressMap())
    val progressMap: StateFlow<Map<String, EpisodeProgress>> = _progressMap.asStateFlow()

    private val _savedEpisodeIds = MutableStateFlow(loadSavedIds())
    val savedEpisodeIds: StateFlow<Set<String>> = _savedEpisodeIds.asStateFlow()

    private val _autoAdvance = MutableStateFlow(prefs.getBoolean(KEY_AUTO_ADVANCE, true))
    val autoAdvance: StateFlow<Boolean> = _autoAdvance.asStateFlow()

    private val _showAdSlots = MutableStateFlow(prefs.getBoolean(KEY_SHOW_AD_SLOTS, true))
    val showAdSlots: StateFlow<Boolean> = _showAdSlots.asStateFlow()

    private val _lastEpisodeId = MutableStateFlow(prefs.getString(KEY_LAST_EPISODE_ID, "part_01") ?: "part_01")
    val lastEpisodeId: StateFlow<String> = _lastEpisodeId.asStateFlow()

    fun saveProgress(episodeId: String, positionMs: Long, durationMs: Long, completed: Boolean = false) {
        val current = _progressMap.value.toMutableMap()
        val isDone = completed || (durationMs > 0L && positionMs >= durationMs - 1500L)
        val entry = EpisodeProgress(
            episodeId = episodeId,
            positionMs = if (isDone) 0L else positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            completed = isDone || (current[episodeId]?.completed == true && positionMs < 3000L),
            lastPlayedAt = System.currentTimeMillis(),
        )
        current[episodeId] = entry
        _progressMap.value = current
        _lastEpisodeId.value = episodeId

        val root = JSONObject()
        current.forEach { (id, ep) ->
            root.put(
                id,
                JSONObject().apply {
                    put("position_ms", ep.positionMs)
                    put("duration_ms", ep.durationMs)
                    put("completed", ep.completed)
                    put("last_played_at", ep.lastPlayedAt)
                }
            )
        }
        prefs.edit()
            .putString(KEY_PROGRESS_JSON, root.toString())
            .putString(KEY_LAST_EPISODE_ID, episodeId)
            .apply()
    }

    fun getResumePosition(episodeId: String): Long {
        val ep = _progressMap.value[episodeId] ?: return 0L
        return if (ep.completed) 0L else ep.positionMs
    }

    fun toggleSaved(episodeId: String) {
        val updated = _savedEpisodeIds.value.toMutableSet()
        if (!updated.add(episodeId)) {
            updated.remove(episodeId)
        }
        _savedEpisodeIds.value = updated
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs.edit().putString(KEY_SAVED_IDS, arr.toString()).apply()
    }

    fun setAutoAdvance(enabled: Boolean) {
        _autoAdvance.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_ADVANCE, enabled).apply()
    }

    fun setShowAdSlots(enabled: Boolean) {
        _showAdSlots.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_AD_SLOTS, enabled).apply()
    }

    fun clearAllHistory() {
        _progressMap.value = emptyMap()
        _lastEpisodeId.value = "part_01"
        prefs.edit()
            .remove(KEY_PROGRESS_JSON)
            .remove(KEY_LAST_EPISODE_ID)
            .apply()
    }

    private fun loadProgressMap(): Map<String, EpisodeProgress> {
        val raw = prefs.getString(KEY_PROGRESS_JSON, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { id ->
                    val o = root.getJSONObject(id)
                    put(
                        id,
                        EpisodeProgress(
                            episodeId = id,
                            positionMs = o.optLong("position_ms", 0L),
                            durationMs = o.optLong("duration_ms", 0L),
                            completed = o.optBoolean("completed", false),
                            lastPlayedAt = o.optLong("last_played_at", 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun loadSavedIds(): Set<String> {
        val raw = prefs.getString(KEY_SAVED_IDS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptySet())
    }

    companion object {
        private const val KEY_PROGRESS_JSON = "episode_progress_json"
        private const val KEY_SAVED_IDS = "saved_episode_ids"
        private const val KEY_AUTO_ADVANCE = "auto_advance_enabled"
        private const val KEY_SHOW_AD_SLOTS = "show_ad_slots"
        private const val KEY_LAST_EPISODE_ID = "last_episode_id"
    }
}
