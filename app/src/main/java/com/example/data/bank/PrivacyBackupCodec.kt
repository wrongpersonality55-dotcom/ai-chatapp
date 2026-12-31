package com.example.data.bank

import com.example.data.model.AvatarPreset
import com.example.data.model.ChatAppearance
import com.example.data.model.ChatBubbleTheme
import com.example.data.model.CoachLevel
import com.example.data.model.DelaySpeed
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.TimeOfDay
import com.example.data.model.UnmatchedPhrase
import com.example.data.model.WallpaperPreset
import com.example.data.repository.PersistedChatSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

data class ParsedPrivacyBackup(
    val settingsPatch: PersistedChatSettings?,
    val memorySlots: MemorySlots?,
    val unmatchedPhrases: List<UnmatchedPhrase>,
    val warnings: List<String>
)

/**
 * Pure Kotlin privacy-safe backup codec (v6).
 * Exports/imports ONLY user preferences, memory slots, and Unmatched Vault as JSON.
 * Strictly ignores any fields attempting to override locked app identity or launcher icon.
 */
object PrivacyBackupCodec {

    private val moshi: Moshi = Moshi.Builder().build()
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)

    fun exportToJson(
        settings: PersistedChatSettings,
        memory: MemorySlots,
        unmatched: List<UnmatchedPhrase>
    ): String {
        val payload = mapOf(
            "version" to 8,
            "app" to "Hoor",
            "type" to "hoor_privacy_backup",
            "exportedAtMs" to System.currentTimeMillis(),
            "preferences" to mapOf(
                "timeOverride" to settings.timeOverride.key,
                "delaySpeed" to settings.delaySpeed.name,
                "darkTheme" to settings.darkTheme,
                "bondPoints" to settings.bondPoints,
                "showBondMeter" to settings.showBondMeter,
                "dailyStreak" to settings.dailyStreak,
                "lastMood" to settings.lastMood.key,
                "coachModeEnabled" to settings.coachModeEnabled,
                "coachLevelKey" to settings.coachLevel.name,
                "coachLessonIndex" to settings.coachLessonIndex,
                "termsAccepted" to settings.termsAccepted,
                "appearance" to mapOf(
                    "bubbleTheme" to settings.appearance.bubbleTheme.name,
                    "wallpaperPreset" to settings.appearance.wallpaperPreset.name,
                    "wallpaperDim" to settings.appearance.wallpaperDim,
                    "wallpaperBlurDp" to settings.appearance.wallpaperBlurDp,
                    "avatarPreset" to settings.appearance.avatarPreset.name
                )
            ),
            "memory" to mapOf(
                "name" to memory.name,
                "nickname" to memory.nickname,
                "favoriteDrink" to memory.favoriteDrink,
                "currentVibe" to memory.currentVibe,
                "age" to memory.age,
                "qualification" to memory.qualification,
                "work" to memory.work,
                "city" to memory.city,
                "likes" to memory.likes
            ),
            "unmatchedVault" to unmatched.map { p ->
                mapOf(
                    "phrase" to p.phrase,
                    "normalized" to p.normalized,
                    "cleaned" to p.cleaned,
                    "phonetic" to p.phonetic,
                    "topCandidates" to p.topCandidates,
                    "hitCount" to p.hitCount,
                    "lastSeenMs" to p.lastSeenMs,
                    "timeOfDay" to p.timeOfDay
                )
            }
        )
        return mapAdapter.indent("  ").toJson(payload)
    }

    fun parse(rawJson: String, currentSettings: PersistedChatSettings): ParsedPrivacyBackup {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        if (!trimmed.startsWith("{")) {
            throw IllegalArgumentException("Backup JSON must be an object starting with '{'.")
        }
        val root = mapAdapter.fromJson(trimmed)
            ?: throw IllegalArgumentException("Could not parse backup JSON.")

        val warnings = mutableListOf<String>()

        // Strictly ignore any attempt to alter locked app name / icon
        if (root.containsKey("appName") || root.containsKey("launcherIcon") || root.containsKey("installIcon")) {
            warnings.add("Ignored locked identity/icon fields — Hoor identity cannot be changed.")
        }

        val prefsMap = root["preferences"] as? Map<*, *>
        val restoredSettings = if (prefsMap != null) {
            val appMap = prefsMap["appearance"] as? Map<*, *>
            val bubbleTheme = ChatBubbleTheme.fromKey(appMap?.get("bubbleTheme")?.toString())
            val rawPreset = WallpaperPreset.fromKey(appMap?.get("wallpaperPreset")?.toString())
            // Custom file paths are device-local; fall back safely if missing
            val safePreset = if (rawPreset == WallpaperPreset.CUSTOM_IMAGE && currentSettings.appearance.customWallpaperPath.isBlank()) {
                warnings.add("Custom wallpaper photo is device-local; fell back to preset.")
                WallpaperPreset.FOREST_NOIR
            } else rawPreset

            val rawAvatar = AvatarPreset.fromKey(appMap?.get("avatarPreset")?.toString())
            val safeAvatar = if (rawAvatar == AvatarPreset.CUSTOM_PHOTO && currentSettings.appearance.customAvatarPath.isBlank()) {
                warnings.add("Custom DP photo is device-local; kept Hoor portrait.")
                AvatarPreset.HOOR_PORTRAIT
            } else rawAvatar

            val dim = (appMap?.get("wallpaperDim") as? Number)?.toFloat()?.coerceIn(0f, 0.85f)
                ?: currentSettings.appearance.wallpaperDim
            val blur = (appMap?.get("wallpaperBlurDp") as? Number)?.toFloat()?.coerceIn(0f, 20f)
                ?: currentSettings.appearance.wallpaperBlurDp

            currentSettings.copy(
                timeOverride = TimeOfDay.fromKey(prefsMap["timeOverride"]?.toString()),
                delaySpeed = DelaySpeed.fromStorage(prefsMap["delaySpeed"]?.toString()),
                darkTheme = (prefsMap["darkTheme"] as? Boolean) ?: currentSettings.darkTheme,
                bondPoints = ((prefsMap["bondPoints"] as? Number)?.toInt() ?: currentSettings.bondPoints).coerceIn(0, 100_000),
                showBondMeter = (prefsMap["showBondMeter"] as? Boolean) ?: currentSettings.showBondMeter,
                dailyStreak = ((prefsMap["dailyStreak"] as? Number)?.toInt() ?: currentSettings.dailyStreak).coerceIn(0, 10_000),
                lastMood = Mood.fromKey(prefsMap["lastMood"]?.toString()),
                coachModeEnabled = (prefsMap["coachModeEnabled"] as? Boolean) ?: false,
                coachLevel = CoachLevel.fromKey(prefsMap["coachLevelKey"]?.toString()),
                coachLessonIndex = ((prefsMap["coachLessonIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 100),
                termsAccepted = (prefsMap["termsAccepted"] as? Boolean) ?: currentSettings.termsAccepted,
                appearance = currentSettings.appearance.copy(
                    bubbleTheme = bubbleTheme,
                    wallpaperPreset = safePreset,
                    wallpaperDim = dim,
                    wallpaperBlurDp = blur,
                    avatarPreset = safeAvatar
                )
            )
        } else null

        val memMap = root["memory"] as? Map<*, *>
        val restoredMemory = if (memMap != null) {
            MemorySlots(
                name = memMap["name"]?.toString()?.trim()?.take(28).orEmpty(),
                nickname = memMap["nickname"]?.toString()?.trim()?.take(24).orEmpty(),
                favoriteDrink = memMap["favoriteDrink"]?.toString()?.trim()?.take(32).orEmpty(),
                currentVibe = memMap["currentVibe"]?.toString()?.trim()?.take(32).orEmpty(),
                age = memMap["age"]?.toString()?.trim()?.take(6).orEmpty(),
                qualification = memMap["qualification"]?.toString()?.trim()?.take(48).orEmpty(),
                work = memMap["work"]?.toString()?.trim()?.take(48).orEmpty(),
                city = memMap["city"]?.toString()?.trim()?.take(32).orEmpty(),
                likes = memMap["likes"]?.toString()?.trim()?.take(64).orEmpty()
            )
        } else null

        val unmatchedRaw = root["unmatchedVault"] as? List<*>
        val unmatchedList = mutableListOf<UnmatchedPhrase>()
        if (unmatchedRaw != null) {
            for (item in unmatchedRaw) {
                val obj = item as? Map<*, *> ?: continue
                val phrase = obj["phrase"]?.toString()?.trim()?.take(160).orEmpty()
                val normalized = obj["normalized"]?.toString()?.trim()?.take(160).orEmpty()
                if (phrase.isEmpty() || normalized.length < 2) continue
                val hits = ((obj["hitCount"] as? Number)?.toInt() ?: 1).coerceIn(1, 10_000)
                val seenMs = (obj["lastSeenMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                val tod = obj["timeOfDay"]?.toString()?.trim()?.take(24).orEmpty().ifBlank { "any" }
                val cleaned = obj["cleaned"]?.toString()?.trim()?.take(160).orEmpty()
                val phonetic = obj["phonetic"]?.toString()?.trim()?.take(160).orEmpty()
                val topCandidates = obj["topCandidates"]?.toString()?.trim()?.take(180).orEmpty()
                unmatchedList.add(
                    UnmatchedPhrase(
                        phrase = phrase,
                        normalized = normalized,
                        hitCount = hits,
                        lastSeenMs = seenMs,
                        timeOfDay = tod,
                        cleaned = cleaned,
                        phonetic = phonetic,
                        topCandidates = topCandidates
                    )
                )
            }
        }

        return ParsedPrivacyBackup(
            settingsPatch = restoredSettings,
            memorySlots = restoredMemory,
            unmatchedPhrases = unmatchedList,
            warnings = warnings
        )
    }
}
