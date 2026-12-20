package com.aurawave.music.data

import android.content.Context
import android.content.SharedPreferences
import com.aurawave.music.model.AnimationIntensity
import com.aurawave.music.model.ArtworkSizeOption
import com.aurawave.music.model.EqualizerPreset
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.PlayerBackgroundStyle
import com.aurawave.music.model.Playlist
import com.aurawave.music.model.ReverbMode
import com.aurawave.music.model.SortOption
import com.aurawave.music.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

class LocalDataStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("aurawave_prefs", Context.MODE_PRIVATE)

    fun loadFavorites(): Set<Long> {
        val raw = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun saveFavorites(ids: Set<Long>) {
        prefs.edit().putStringSet(KEY_FAVORITES, ids.map { it.toString() }.toSet()).apply()
    }

    fun loadRecentIds(): List<Long> {
        val json = prefs.getString(KEY_RECENT, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getLong(it) }
        }.getOrDefault(emptyList())
    }

    fun saveRecentIds(ids: List<Long>) {
        val arr = JSONArray()
        ids.take(40).forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT, arr.toString()).apply()
    }

    fun loadPlayCounts(): Map<Long, Int> {
        val json = prefs.getString(KEY_PLAY_COUNTS, "{}") ?: "{}"
        return runCatching {
            val obj = JSONObject(json)
            val map = mutableMapOf<Long, Int>()
            obj.keys().forEach { k ->
                k.toLongOrNull()?.let { id -> map[id] = obj.optInt(k, 0) }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun savePlayCounts(counts: Map<Long, Int>) {
        val obj = JSONObject()
        counts.forEach { (id, cnt) -> obj.put(id.toString(), cnt) }
        prefs.edit().putString(KEY_PLAY_COUNTS, obj.toString()).apply()
    }

    fun loadPlaylists(): List<Playlist> {
        val json = prefs.getString(KEY_PLAYLISTS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).map { idx -> idsArr.getLong(idx) }
                Playlist(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    songIds = ids,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("name", pl.name)
            obj.put("createdAt", pl.createdAt)
            val idsArr = JSONArray()
            pl.songIds.forEach { idsArr.put(it) }
            obj.put("songIds", idsArr)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun loadHiddenFolders(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN_FOLDERS, emptySet())?.toSet() ?: emptySet()

    fun saveHiddenFolders(folders: Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN_FOLDERS, folders).apply()
    }

    fun loadMinDurationSec(): Int = prefs.getInt(KEY_MIN_DURATION_SEC, 15)
    fun saveMinDurationSec(sec: Int) {
        prefs.edit().putInt(KEY_MIN_DURATION_SEC, sec).apply()
    }

    fun loadSortOption(): SortOption {
        val name = prefs.getString(KEY_SORT_OPTION, SortOption.TITLE.name)
        return runCatching { SortOption.valueOf(name ?: SortOption.TITLE.name) }
            .getOrDefault(SortOption.TITLE)
    }

    fun saveSortOption(opt: SortOption) {
        prefs.edit().putString(KEY_SORT_OPTION, opt.name).apply()
    }

    fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.DARK.name)
        return when (raw) {
            ThemeMode.LIGHT.name, "LIGHT_CLEAN" -> ThemeMode.LIGHT
            else -> ThemeMode.DARK
        }
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun loadLiquidGlassEnabled(): Boolean = prefs.getBoolean(KEY_LIQUID_GLASS, true)
    fun saveLiquidGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_GLASS, enabled).apply()
    }

    fun loadAmbientLightingEnabled(): Boolean = prefs.getBoolean(KEY_AMBIENT_LIGHTING, true)
    fun saveAmbientLightingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMBIENT_LIGHTING, enabled).apply()
    }

    fun loadArtworkEdgeFade(): Boolean = prefs.getBoolean(KEY_ART_EDGE_FADE, true)
    fun saveArtworkEdgeFade(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ART_EDGE_FADE, enabled).apply()
    }

    fun loadPreferEmbeddedArt(): Boolean = prefs.getBoolean(KEY_EMBEDDED_ART, true)
    fun savePreferEmbeddedArt(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EMBEDDED_ART, enabled).apply()
    }

    fun loadPlayerBackgroundStyle(): PlayerBackgroundStyle {
        val name = prefs.getString(KEY_PLAYER_BG_STYLE, PlayerBackgroundStyle.AMBIENT_GRADIENT.name)
        return runCatching { PlayerBackgroundStyle.valueOf(name ?: PlayerBackgroundStyle.AMBIENT_GRADIENT.name) }
            .getOrDefault(PlayerBackgroundStyle.AMBIENT_GRADIENT)
    }

    fun savePlayerBackgroundStyle(style: PlayerBackgroundStyle) {
        prefs.edit().putString(KEY_PLAYER_BG_STYLE, style.name).apply()
    }

    fun loadArtworkSize(): ArtworkSizeOption {
        val name = prefs.getString(KEY_ARTWORK_SIZE, ArtworkSizeOption.LARGE.name)
        return runCatching { ArtworkSizeOption.valueOf(name ?: ArtworkSizeOption.LARGE.name) }
            .getOrDefault(ArtworkSizeOption.LARGE)
    }

    fun saveArtworkSize(size: ArtworkSizeOption) {
        prefs.edit().putString(KEY_ARTWORK_SIZE, size.name).apply()
    }

    fun loadAnimationIntensity(): AnimationIntensity {
        val name = prefs.getString(KEY_ANIM_INTENSITY, AnimationIntensity.BALANCED.name)
        return runCatching { AnimationIntensity.valueOf(name ?: AnimationIntensity.BALANCED.name) }
            .getOrDefault(AnimationIntensity.BALANCED)
    }

    fun saveAnimationIntensity(intensity: AnimationIntensity) {
        prefs.edit().putString(KEY_ANIM_INTENSITY, intensity.name).apply()
    }

    fun loadShakeToSkip(): Boolean = prefs.getBoolean(KEY_SHAKE_SKIP, false)
    fun saveShakeToSkip(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHAKE_SKIP, enabled).apply()
    }

    fun loadCustomPresets(): List<EqualizerPreset> {
        val json = prefs.getString(KEY_CUSTOM_PRESETS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val levels = obj.getJSONArray("bands")
                EqualizerPreset(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    bandLevelsMb = (0 until levels.length()).map { levels.getInt(it) },
                    isCustom = true
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomPresets(presets: List<EqualizerPreset>) {
        val arr = JSONArray()
        presets.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            val bands = JSONArray()
            p.bandLevelsMb.forEach { bands.put(it) }
            obj.put("bands", bands)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS, arr.toString()).apply()
    }

    fun loadEqualizerState(): EqualizerState {
        val json = prefs.getString(KEY_EQ_STATE, null) ?: return EqualizerState()
        return runCatching {
            val obj = JSONObject(json)
            val bandsArr = obj.optJSONArray("bandLevelsMb")
            val bandLevels = if (bandsArr != null) {
                (0 until bandsArr.length()).map { bandsArr.getInt(it) }
            } else {
                listOf(0, 0, 0, 0, 0)
            }
            val freqsArr = obj.optJSONArray("centerFreqsHz")
            val freqs = if (freqsArr != null) {
                (0 until freqsArr.length()).map { freqsArr.getInt(it) }
            } else {
                listOf(60, 230, 910, 3600, 14000)
            }
            val reverb = runCatching {
                ReverbMode.valueOf(obj.optString("reverbMode", ReverbMode.NONE.name))
            }.getOrDefault(ReverbMode.NONE)

            EqualizerState(
                enabled = obj.optBoolean("enabled", true),
                bandCount = obj.optInt("bandCount", bandLevels.size),
                minLevelMb = obj.optInt("minLevelMb", -1500),
                maxLevelMb = obj.optInt("maxLevelMb", 1500),
                centerFreqsHz = freqs,
                bandLevelsMb = bandLevels,
                activePresetId = obj.optString("activePresetId", "flat"),
                bassBoostStrength = obj.optInt("bassBoostStrength", 0),
                virtualizerStrength = obj.optInt("virtualizerStrength", 0),
                loudnessGainMb = obj.optInt("loudnessGainMb", 0),
                reverbMode = reverb,
                preAmpDb = obj.optDouble("preAmpDb", 0.0).toFloat(),
                balance = obj.optDouble("balance", 0.0).toFloat(),
                monoAudio = obj.optBoolean("monoAudio", false),
                normalizeVolume = obj.optBoolean("normalizeVolume", false),
                audiophileFloatMode = obj.optBoolean("audiophileFloatMode", true),
                crossfadeEnabled = obj.optBoolean("crossfadeEnabled", false),
                crossfadeSeconds = obj.optInt("crossfadeSeconds", 4).coerceIn(1, 12),
                gaplessPlayback = obj.optBoolean("gaplessPlayback", true)
            )
        }.getOrDefault(EqualizerState())
    }

    fun saveEqualizerState(state: EqualizerState) {
        val obj = JSONObject()
        obj.put("enabled", state.enabled)
        obj.put("bandCount", state.bandCount)
        obj.put("minLevelMb", state.minLevelMb)
        obj.put("maxLevelMb", state.maxLevelMb)
        obj.put("activePresetId", state.activePresetId)
        obj.put("bassBoostStrength", state.bassBoostStrength)
        obj.put("virtualizerStrength", state.virtualizerStrength)
        obj.put("loudnessGainMb", state.loudnessGainMb)
        obj.put("reverbMode", state.reverbMode.name)
        obj.put("preAmpDb", state.preAmpDb.toDouble())
        obj.put("balance", state.balance.toDouble())
        obj.put("monoAudio", state.monoAudio)
        obj.put("normalizeVolume", state.normalizeVolume)
        obj.put("audiophileFloatMode", state.audiophileFloatMode)
        obj.put("crossfadeEnabled", state.crossfadeEnabled)
        obj.put("crossfadeSeconds", state.crossfadeSeconds)
        obj.put("gaplessPlayback", state.gaplessPlayback)

        val bands = JSONArray()
        state.bandLevelsMb.forEach { bands.put(it) }
        obj.put("bandLevelsMb", bands)

        val freqs = JSONArray()
        state.centerFreqsHz.forEach { freqs.put(it) }
        obj.put("centerFreqsHz", freqs)

        prefs.edit().putString(KEY_EQ_STATE, obj.toString()).apply()
    }

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_RECENT = "recent_ids"
        private const val KEY_PLAY_COUNTS = "play_counts"
        private const val KEY_PLAYLISTS = "playlists"
        private const val KEY_HIDDEN_FOLDERS = "hidden_folders"
        private const val KEY_MIN_DURATION_SEC = "min_duration_sec"
        private const val KEY_SORT_OPTION = "sort_option"
        private const val KEY_THEME = "theme_style"
        private const val KEY_LIQUID_GLASS = "liquid_glass"
        private const val KEY_AMBIENT_LIGHTING = "ambient_lighting"
        private const val KEY_ART_EDGE_FADE = "art_edge_fade"
        private const val KEY_EMBEDDED_ART = "prefer_embedded_art"
        private const val KEY_PLAYER_BG_STYLE = "player_bg_style"
        private const val KEY_ARTWORK_SIZE = "artwork_size"
        private const val KEY_ANIM_INTENSITY = "anim_intensity"
        private const val KEY_SHAKE_SKIP = "shake_skip"
        private const val KEY_CUSTOM_PRESETS = "custom_presets"
        private const val KEY_EQ_STATE = "eq_state"
    }
}
