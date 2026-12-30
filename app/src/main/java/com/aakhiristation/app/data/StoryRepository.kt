package com.aakhiristation.app.data

import android.content.Context
import org.json.JSONObject

class StoryRepository(private val context: Context) {

    @Volatile
    private var cachedSeries: StorySeries? = null

    fun loadDemoSeries(): StorySeries {
        cachedSeries?.let { return it }

        val jsonText = context.assets.open("audio/catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(jsonText)

        val charactersObj = root.getJSONObject("characters")
        val characters = mutableMapOf<String, CharacterInfo>()
        charactersObj.keys().forEach { key ->
            val obj = charactersObj.getJSONObject(key)
            characters[key] = CharacterInfo(
                id = key,
                displayName = obj.getString("display_name"),
                label = obj.optString("label", obj.getString("display_name")),
                role = obj.optString("role", ""),
                colorHex = obj.optString("color", "#69C9D0"),
            )
        }

        val episodesArr = root.getJSONArray("episodes")
        val episodes = buildList {
            for (i in 0 until episodesArr.length()) {
                val obj = episodesArr.getJSONObject(i)
                val charsArr = obj.optJSONArray("characters")
                val charIds = buildList {
                    if (charsArr != null) {
                        for (c in 0 until charsArr.length()) add(charsArr.getString(c))
                    }
                }
                val waveArr = obj.optJSONArray("waveform")
                val waveform = buildList {
                    if (waveArr != null) {
                        for (w in 0 until waveArr.length()) add(waveArr.getDouble(w).toFloat())
                    }
                }.ifEmpty { List(44) { 0.35f } }

                val previewArr = obj.optJSONArray("preview_lines")
                val previews = buildList {
                    if (previewArr != null) {
                        for (p in 0 until previewArr.length()) {
                            val po = previewArr.getJSONObject(p)
                            add(DialoguePreview(po.getString("character"), po.getString("text")))
                        }
                    }
                }

                add(
                    Episode(
                        id = obj.getString("id"),
                        partNumber = obj.getInt("part_number"),
                        title = obj.getString("title"),
                        summary = obj.getString("summary"),
                        assetPath = obj.getString("asset_path"),
                        durationMs = obj.getLong("duration_ms"),
                        characterIds = charIds,
                        waveform = waveform,
                        previewLines = previews,
                    )
                )
            }
        }

        val tagsArr = root.optJSONArray("tags")
        val tags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) add(tagsArr.getString(i))
            }
        }

        val series = StorySeries(
            seriesId = root.getString("series_id"),
            title = root.getString("title"),
            hindiTitle = root.optString("hindi_title", ""),
            genre = root.optString("genre", "Mystery & Suspense"),
            language = root.optString("language", "Hindi / Hinglish"),
            rating = root.optDouble("rating", 4.9),
            listeners = root.optString("listeners", "12K"),
            tags = tags,
            description = root.optString("description", ""),
            totalDurationMs = root.optLong("total_duration_ms", episodes.sumOf { it.durationMs }),
            characters = characters,
            episodes = episodes,
        )
        cachedSeries = series
        return series
    }
}
