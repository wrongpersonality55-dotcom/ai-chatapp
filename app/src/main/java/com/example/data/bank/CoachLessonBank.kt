package com.example.data.bank

import android.content.Context
import com.example.data.model.CoachLesson
import com.example.data.model.CoachLevel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * Loads the bundled offline JSON lesson shard (`assets/coach_lessons_v1.json`) safely.
 * Includes a pure-Kotlin fallback so JVM unit tests run identically without Android Context.
 */
object CoachLessonBank {

    const val ASSET_FILE = "coach_lessons_v1.json"

    private val moshi: Moshi = Moshi.Builder().build()
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)

    fun loadFromAssets(context: Context): List<CoachLesson> {
        return runCatching {
            val raw = context.assets.open(ASSET_FILE).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = parseJson(raw)
            if (parsed.isNotEmpty()) parsed else fallbackLessons()
        }.getOrElse { fallbackLessons() }
    }

    fun parseJson(rawJson: String): List<CoachLesson> {
        val clean = rawJson.trim().removePrefix("\uFEFF")
        if (!clean.startsWith("{")) return emptyList()
        val root = mapAdapter.fromJson(clean) ?: return emptyList()
        val levelsRaw = root["levels"] as? List<*> ?: return emptyList()
        val results = mutableListOf<CoachLesson>()
        for (levelObj in levelsRaw) {
            val levelMap = levelObj as? Map<*, *> ?: continue
            val level = CoachLevel.fromKey(levelMap["level"]?.toString())
            val lessonsRaw = levelMap["lessons"] as? List<*> ?: continue
            for (lessonObj in lessonsRaw) {
                val m = lessonObj as? Map<*, *> ?: continue
                val id = m["id"]?.toString()?.trim().orEmpty()
                val prompt = m["promptEn"]?.toString()?.trim().orEmpty()
                val hint = m["romanUrduHint"]?.toString()?.trim().orEmpty()
                val target = m["targetPhrase"]?.toString()?.trim().orEmpty()
                val note = m["frameNote"]?.toString()?.trim().orEmpty()
                if (id.isNotEmpty() && prompt.isNotEmpty() && target.isNotEmpty()) {
                    results.add(CoachLesson(id, level, prompt, hint, target, note))
                }
            }
        }
        return results
    }

    fun lessonsForLevel(all: List<CoachLesson>, level: CoachLevel): List<CoachLesson> {
        val filtered = all.filter { it.level == level }
        return filtered.ifEmpty { fallbackLessons().filter { it.level == level } }
    }

    fun fallbackLessons(): List<CoachLesson> = listOf(
        CoachLesson(
            id = "gs_1",
            level = CoachLevel.GREETINGS_SURVIVAL,
            promptEn = "Try a warm greeting: \"How's your day going so far?\"",
            romanUrduHint = "Aaj ka din kaisa ja raha hai?",
            targetPhrase = "How's your day going so far?",
            frameNote = "Soft check-in — warmer than \"how are you?\"."
        ),
        CoachLesson(
            id = "gs_2",
            level = CoachLevel.GREETINGS_SURVIVAL,
            promptEn = "Ask someone to slow down kindly: \"Could you say that a little slower?\"",
            romanUrduHint = "Thora aahista bol sakte hain?",
            targetPhrase = "Could you say that a little slower?",
            frameNote = "Polite survival phrase — zero awkwardness."
        ),
        CoachLesson(
            id = "dm_1",
            level = CoachLevel.DAILY_MICRO,
            promptEn = "Share low energy softly: \"I'm running on low battery today.\"",
            romanUrduHint = "Aaj bilkul energy nahi hai / thaka hua hoon.",
            targetPhrase = "I'm running on low battery today.",
            frameNote = "Fun, relatable spoken micro-sentence."
        ),
        CoachLesson(
            id = "fs_1",
            level = CoachLevel.FRAME_SWAPS,
            promptEn = "Swap the blank: \"I'm a bit ___ today.\" (tired / quiet / hopeful)",
            romanUrduHint = "Aaj main thora ___ hoon.",
            targetPhrase = "I'm a bit tired today.",
            frameNote = "One frame covers 20+ moods naturally."
        ),
        CoachLesson(
            id = "ub_1",
            level = CoachLevel.ROMAN_URDU_BRIDGES,
            promptEn = "Bridge this phrase into English: \"aj dil bohat bhari hai\"",
            romanUrduHint = "Try saying it gently in English — or type it in Roman Urdu to see the bridge.",
            targetPhrase = "My heart feels really heavy today.",
            frameNote = "Simple, emotional, and faithful to the Urdu feeling."
        ),
        CoachLesson(
            id = "rp_1",
            level = CoachLevel.SHORT_ROLEPLAYS,
            promptEn = "Roleplay (Chai Stall): \"I'll grab two cups of chai — how do you take yours?\"",
            romanUrduHint = "Reply naturally with how you like your chai (less sugar, strong, elaichi).",
            targetPhrase = "Strong with a little less sugar, please.",
            frameNote = "Notice how short real cafe talk is!"
        )
    )
}
