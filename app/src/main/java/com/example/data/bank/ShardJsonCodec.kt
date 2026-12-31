package com.example.data.bank

import com.example.data.model.Mood
import com.example.data.model.ReplyLine
import com.example.data.model.TimeOfDay
import com.example.data.model.UnmatchedPhrase
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.security.MessageDigest

data class ParsedShardPayload(
    val shardName: String,
    val lines: List<ReplyLine>,
    val invalidSkipped: Int,
    val brokenSamples: List<String> = emptyList()
)

/**
 * Pure Kotlin backwards-compatible JSON shard codec (v1–v4).
 * Supports string arrays, object arrays, category maps, and shard wrappers,
 * validates malformed/blank/overlong entries, deduplicates, and exports clean bundles.
 */
object ShardJsonCodec {

    private val moshi: Moshi = Moshi.Builder().build()
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    private val listType = Types.newParameterizedType(List::class.java, Any::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)
    private val listAdapter = moshi.adapter<List<Any?>>(listType)

    private val punctRegex = Regex("[^\\p{L}\\p{N}\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalizeForHash(text: String): String {
        val lowered = text.trim().lowercase()
        val stripped = punctRegex.replace(lowered, " ")
        return multiSpaceRegex.replace(stripped, " ").trim()
            .ifBlank { lowered }
    }

    fun computeHash(text: String, category: String): String {
        val canonical = "${category.trim().lowercase()}::${normalizeForHash(text)}"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    fun parse(rawJson: String, fallbackShardName: String): ParsedShardPayload {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            return ParsedShardPayload(fallbackShardName, emptyList(), 0, emptyList())
        }

        val collected = mutableListOf<ReplyLine>()
        val brokenSamples = mutableListOf<String>()
        var invalid = 0
        var resolvedShard = sanitizeShardName(fallbackShardName)

        fun logBroken(reason: String) {
            invalid++
            if (brokenSamples.size < 6) {
                brokenSamples.add(reason.take(80))
            }
        }

        if (trimmed.startsWith("[")) {
            val array = listAdapter.fromJson(trimmed)
                ?: throw IllegalArgumentException("Could not parse JSON array.")
            val parsed = parseAnyList(array, resolvedShard, Mood.NEUTRAL.key, ::logBroken)
            collected.addAll(parsed)
        } else if (trimmed.startsWith("{")) {
            val root = mapAdapter.fromJson(trimmed)
                ?: throw IllegalArgumentException("Could not parse JSON object.")

            val metaShard = listOf("shard", "shardName", "shard_name", "name", "id", "pack")
                .firstNotNullOfOrNull { root[it] as? String }
                ?.takeIf { it.isNotBlank() }
            if (metaShard != null) {
                resolvedShard = sanitizeShardName(metaShard)
            }

            val metaCategory = listOf("category", "mood", "intent", "tag", "cat")
                .firstNotNullOfOrNull { root[it] as? String }
                ?.let { Mood.fromKey(it).key }
                ?: Mood.NEUTRAL.key

            var handledWrapperKey = false
            val listKeys = listOf("lines", "entries", "replies", "items", "messages", "data")
            for (key in listKeys) {
                val candidate = root[key] as? List<*> ?: continue
                handledWrapperKey = true
                collected.addAll(parseAnyList(candidate, resolvedShard, metaCategory, ::logBroken))
            }

            val mapKeys = listOf("bank", "categories", "groups", "shards")
            for (key in mapKeys) {
                val nestedMap = root[key] as? Map<*, *> ?: continue
                handledWrapperKey = true
                collected.addAll(parseCategoryMap(nestedMap, resolvedShard, ::logBroken))
            }

            if (!handledWrapperKey) {
                collected.addAll(parseCategoryMap(root, resolvedShard, ::logBroken))
            }
        } else {
            throw IllegalArgumentException("JSON must start with '{' or '['.")
        }

        val seenHashes = HashSet<String>(collected.size)
        val uniqueLines = mutableListOf<ReplyLine>()
        for (line in collected) {
            if (seenHashes.add(line.normalizedHash)) {
                uniqueLines.add(line)
            }
        }

        return ParsedShardPayload(
            shardName = resolvedShard,
            lines = uniqueLines,
            invalidSkipped = invalid,
            brokenSamples = brokenSamples
        )
    }

    private fun parseCategoryMap(
        map: Map<*, *>,
        shardName: String,
        onBroken: (String) -> Unit
    ): List<ReplyLine> {
        val out = mutableListOf<ReplyLine>()
        val metaKeys = setOf(
            "version", "app", "shard", "shardName", "shard_name",
            "name", "id", "pack", "description", "updatedAt", "createdAt", "count", "summary"
        )

        for ((rawKey, rawValue) in map) {
            val key = rawKey?.toString() ?: continue
            if (key in metaKeys) continue
            val category = Mood.fromKey(key).key
            when (rawValue) {
                is List<*> -> out.addAll(parseAnyList(rawValue, shardName, category, onBroken))
                is String -> buildLine(rawValue, category, "", "any", "mix", "warm", shardName, onBroken)?.let(out::add)
                is Map<*, *> -> parseObject(rawValue, shardName, category, onBroken)?.let(out::add)
                null -> onBroken("Null value under '$key'")
                else -> onBroken("Unsupported type under '$key'")
            }
        }
        return out
    }

    private fun parseAnyList(
        list: List<*>,
        shardName: String,
        defaultCategory: String,
        onBroken: (String) -> Unit
    ): List<ReplyLine> {
        val out = mutableListOf<ReplyLine>()
        for ((index, item) in list.withIndex()) {
            when (item) {
                is String -> buildLine(item, defaultCategory, "", "any", "mix", "warm", shardName, onBroken)?.let(out::add)
                is Map<*, *> -> parseObject(item, shardName, defaultCategory, onBroken)?.let(out::add)
                null -> onBroken("Null entry at index $index")
                else -> onBroken("Non-text entry at index $index")
            }
        }
        return out
    }

    private fun parseObject(
        obj: Map<*, *>,
        fallbackShard: String,
        defaultCategory: String,
        onBroken: (String) -> Unit
    ): ReplyLine? {
        val text = listOf("text", "reply", "response", "line", "msg", "message", "content", "value")
            .firstNotNullOfOrNull { obj[it]?.toString() }
            ?.trim()
        if (text.isNullOrEmpty()) {
            onBroken("Missing text/reply field in object")
            return null
        }

        val rawCategory = listOf("category", "mood", "intent", "tag", "cat", "type")
            .firstNotNullOfOrNull { obj[it]?.toString() }
        val category = if (!rawCategory.isNullOrBlank()) Mood.fromKey(rawCategory).key else defaultCategory

        val rawKeywords = listOf("keywords", "triggers", "patterns", "match", "tags")
            .firstNotNullOfOrNull { obj[it] }
        val keywords = when (rawKeywords) {
            is List<*> -> rawKeywords.mapNotNull { it?.toString()?.trim()?.lowercase() }.filter { it.isNotEmpty() }.joinToString(",")
            is String -> rawKeywords.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.joinToString(",")
            else -> ""
        }

        val rawTime = listOf("timeOfDay", "time_of_day", "time", "period")
            .firstNotNullOfOrNull { obj[it]?.toString() }
        val timeOfDay = if (!rawTime.isNullOrBlank() && rawTime.lowercase() != "any") {
            val parsed = TimeOfDay.fromKey(rawTime)
            if (parsed == TimeOfDay.AUTO) "any" else parsed.key
        } else {
            "any"
        }

        val lang = listOf("language", "lang")
            .firstNotNullOfOrNull { obj[it]?.toString()?.trim()?.lowercase() }
            ?.takeIf { it.isNotEmpty() }
            ?: "mix"

        val tone = listOf("tone", "vibe")
            .firstNotNullOfOrNull { obj[it]?.toString()?.trim()?.lowercase() }
            ?.takeIf { it.isNotEmpty() }
            ?: "warm"

        val lineShard = listOf("shard", "shardName", "shard_name")
            .firstNotNullOfOrNull { obj[it]?.toString()?.trim() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sanitizeShardName(it) }
            ?: fallbackShard

        return buildLine(text, category, keywords, timeOfDay, lang, tone, lineShard, onBroken)
    }

    private fun buildLine(
        rawText: String,
        category: String,
        keywords: String,
        timeOfDay: String,
        language: String,
        tone: String,
        shardName: String,
        onBroken: (String) -> Unit
    ): ReplyLine? {
        val text = rawText.trim()
        if (text.isEmpty()) {
            onBroken("Empty/whitespace line")
            return null
        }
        if (text.length > 600) {
            onBroken("Line > 600 chars: '${text.take(24)}...'")
            return null
        }
        val hash = computeHash(text, category)
        return ReplyLine(
            text = text,
            category = category,
            keywords = keywords,
            timeOfDay = timeOfDay,
            language = language,
            tone = tone,
            shardName = shardName,
            isBuiltin = false,
            normalizedHash = hash
        )
    }

    fun sanitizeShardName(raw: String): String {
        val clean = raw.trim()
            .removeSuffix(".json")
            .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .take(40)
            .lowercase()
        return clean.ifBlank { "imported_shard" }
    }

    fun exportToJson(lines: List<ReplyLine>, exportLabel: String): String {
        val deduped = lines.distinctBy { it.normalizedHash.ifBlank { computeHash(it.text, it.category) } }
        val shardStats = deduped.groupingBy { it.shardName }.eachCount()
        val categoryStats = deduped.groupingBy { it.category }.eachCount()

        val payload = mapOf(
            "version" to 5,
            "app" to "Hoor",
            "shard" to exportLabel,
            "count" to deduped.size,
            "summary" to mapOf(
                "shards" to shardStats,
                "categories" to categoryStats
            ),
            "lines" to deduped.map { line ->
                buildMap<String, Any> {
                    put("text", line.text)
                    put("category", line.category)
                    if (line.keywords.isNotBlank()) {
                        put("keywords", line.keywords.split(",").map { it.trim() }.filter { it.isNotEmpty() })
                    }
                    if (line.timeOfDay != "any") {
                        put("timeOfDay", line.timeOfDay)
                    }
                    put("lang", line.language)
                    put("tone", line.tone)
                    put("shard", line.shardName)
                }
            }
        )
        return mapAdapter.indent("  ").toJson(payload)
    }

    fun exportUnmatchedVaultToJson(phrases: List<UnmatchedPhrase>): String {
        val payload = mapOf(
            "version" to 8,
            "app" to "Hoor Unmatched Vault",
            "shard" to "targeted_batch_todo",
            "count" to phrases.size,
            "unmatched" to phrases.map { p ->
                mapOf(
                    "raw" to p.phrase,
                    "phrase" to p.phrase,
                    "cleaned" to p.cleaned.ifBlank { p.normalized },
                    "phonetic" to p.phonetic,
                    "topCandidates" to p.topCandidates,
                    "normalized" to p.normalized,
                    "hitCount" to p.hitCount,
                    "timeOfDay" to p.timeOfDay,
                    "suggestedReplyTemplate" to mapOf(
                        "text" to "",
                        "category" to "neutral",
                        "keywords" to p.cleaned.ifBlank { p.normalized }.split(" ").filter { it.length >= 2 }.take(4)
                    )
                )
            }
        )
        return mapAdapter.indent("  ").toJson(payload)
    }
}
