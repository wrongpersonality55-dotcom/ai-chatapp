package com.example.engine

import com.example.data.bank.ShardJsonCodec
import com.example.data.model.Mood
import com.example.data.model.NearDuplicatePair
import com.example.data.model.ReplyLine
import com.example.data.model.ShardSplitMode
import com.example.data.model.ShardStudioAuditReport

/**
 * Pure Kotlin Shard Studio engine for v6.
 * Audits exact & near-duplicate lines, flags broken entries, splits banks by mood/language/shard,
 * and merges shards cleanly without blocking the UI thread or mutating chat history.
 */
object ShardStudioEngine {

    private val controlCharRegex = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")

    fun auditBank(
        lines: List<ReplyLine>,
        nearSimilarityThreshold: Double = 0.86,
        maxPairs: Int = 60
    ): ShardStudioAuditReport {
        val broken = mutableListOf<String>()
        val seenHashes = HashSet<String>(lines.size)
        var exactDupes = 0

        val validByCategory = mutableMapOf<String, MutableList<Pair<ReplyLine, Set<String>>>>()

        for (line in lines) {
            val text = line.text.trim()
            when {
                text.isEmpty() -> {
                    if (broken.size < 25) broken.add("Blank line in ${line.shardName}")
                    continue
                }
                text.length > 600 -> {
                    if (broken.size < 25) broken.add("Overlong (${text.length}c): '${text.take(28)}…'")
                    continue
                }
                controlCharRegex.containsMatchIn(text) -> {
                    if (broken.size < 25) broken.add("Control chars in '${text.take(28)}…'")
                    continue
                }
            }

            val hash = line.normalizedHash.ifBlank { ShardJsonCodec.computeHash(text, line.category) }
            if (!seenHashes.add(hash)) {
                exactDupes++
                continue
            }

            val normTokens = tokenizeForSimilarity(text)
            validByCategory.getOrPut(line.category) { mutableListOf() }.add(line to normTokens)
        }

        val nearPairs = mutableListOf<NearDuplicatePair>()
        val droppedIds = HashSet<Long>()

        for ((category, entries) in validByCategory) {
            if (nearPairs.size >= maxPairs) break
            // Prioritize built-in, longer, or keyword-rich entries as keepers
            val ordered = entries.sortedWith(
                compareByDescending<Pair<ReplyLine, Set<String>>> { it.first.isBuiltin }
                    .thenByDescending { it.first.keywords.length }
                    .thenByDescending { it.first.text.length }
            )

            val accepted = mutableListOf<Pair<ReplyLine, Set<String>>>()
            for (candidate in ordered) {
                if (nearPairs.size >= maxPairs) break
                val candLine = candidate.first
                val candTokens = candidate.second
                val candNorm = ShardJsonCodec.normalizeForHash(candLine.text)
                if (candNorm.length < 14) {
                    accepted.add(candidate)
                    continue
                }

                var matchedKeep: ReplyLine? = null
                var bestSim = 0.0
                for ((keepLine, keepTokens) in accepted) {
                    val keepNorm = ShardJsonCodec.normalizeForHash(keepLine.text)
                    val lenRatio = minOf(candNorm.length, keepNorm.length).toDouble() /
                        maxOf(candNorm.length, keepNorm.length).coerceAtLeast(1)
                    if (lenRatio < 0.72) continue

                    val jaccard = jaccardSimilarity(candTokens, keepTokens)
                    if (jaccard < 0.65) continue

                    val sim = if (candNorm.length <= 160 && keepNorm.length <= 160) {
                        FuzzyMatcher.similarity(candNorm, keepNorm)
                    } else {
                        jaccard
                    }

                    if (sim >= nearSimilarityThreshold && sim > bestSim) {
                        bestSim = sim
                        matchedKeep = keepLine
                    }
                }

                if (matchedKeep != null && !candLine.isBuiltin && droppedIds.add(candLine.id)) {
                    nearPairs.add(
                        NearDuplicatePair(
                            keepText = matchedKeep.text,
                            dropText = candLine.text,
                            category = category,
                            similarityPct = (bestSim * 100).toInt().coerceIn(0, 100),
                            dropLineId = candLine.id
                        )
                    )
                } else {
                    accepted.add(candidate)
                }
            }
        }

        return ShardStudioAuditReport(
            totalScanned = lines.size,
            exactDuplicates = exactDupes,
            nearDuplicates = nearPairs,
            brokenEntries = broken
        )
    }

    fun splitLines(lines: List<ReplyLine>, mode: ShardSplitMode): Map<String, List<ReplyLine>> {
        return when (mode) {
            ShardSplitMode.BY_MOOD -> lines.groupBy { Mood.fromKey(it.category).label }
                .toSortedMap()
            ShardSplitMode.BY_LANGUAGE -> lines.groupBy {
                when (it.language.lowercase()) {
                    "en" -> "English"
                    "ur" -> "Roman Urdu"
                    "mix" -> "Bilingual / Mix"
                    else -> it.language.uppercase()
                }
            }.toSortedMap()
            ShardSplitMode.BY_SHARD -> lines.groupBy { it.shardName }.toSortedMap()
        }
    }

    fun mergeAndClean(
        lines: List<ReplyLine>,
        targetShardName: String,
        removeNearDuplicates: Boolean = true
    ): Pair<List<ReplyLine>, Int> {
        val cleanShard = ShardJsonCodec.sanitizeShardName(targetShardName)
        val seen = HashSet<String>(lines.size)
        val unique = mutableListOf<ReplyLine>()
        var dropped = 0

        for (line in lines) {
            val trimmed = line.text.trim()
            if (trimmed.isEmpty() || trimmed.length > 600 || controlCharRegex.containsMatchIn(trimmed)) {
                dropped++
                continue
            }
            val hash = ShardJsonCodec.computeHash(trimmed, line.category)
            if (seen.add(hash)) {
                unique.add(
                    line.copy(
                        id = 0L,
                        text = trimmed,
                        shardName = cleanShard,
                        isBuiltin = false,
                        normalizedHash = hash
                    )
                )
            } else {
                dropped++
            }
        }

        if (!removeNearDuplicates) return unique to dropped

        val audit = auditBank(unique, nearSimilarityThreshold = 0.86, maxPairs = 250)
        if (audit.nearDuplicates.isEmpty()) return unique to dropped

        val dropTexts = audit.nearDuplicates.map { ShardJsonCodec.normalizeForHash(it.dropText) to it.category }.toSet()
        val finalLines = mutableListOf<ReplyLine>()
        for (item in unique) {
            val key = ShardJsonCodec.normalizeForHash(item.text) to item.category
            if (key in dropTexts) {
                dropped++
            } else {
                finalLines.add(item)
            }
        }
        return finalLines to dropped
    }

    private fun tokenizeForSimilarity(text: String): Set<String> {
        return ShardJsonCodec.normalizeForHash(text)
            .split(" ")
            .filter { it.length >= 2 }
            .toSet()
    }

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var intersection = 0
        for (token in a) {
            if (token in b) intersection++
        }
        val union = a.size + b.size - intersection
        return if (union == 0) 0.0 else intersection.toDouble() / union.toDouble()
    }
}
