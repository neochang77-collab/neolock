package com.neolock.app.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight, offline elastic/fuzzy search engine for vault entries.
 *
 * Ranks matches using:
 * 1. Exact, prefix, and substring hits (weighted highest for entry titles).
 * 2. Word-token matching (supports out-of-order multi-word queries).
 * 3. Damerau-Levenshtein distance (tolerates typos, missing/extra letters, and adjacent swaps
 *    such as "gmial" -> "gmail", "bnak" -> "bank", "netflx" -> "netflix").
 * 4. Ordered subsequence matching for shorthand queries.
 *
 * Security: Hidden field values (passwords, PINs, CVVs) are deliberately never searched.
 */
object FuzzySearch {
    data class Match(val entry: Entry, val score: Double, val isExact: Boolean)

    private val SPLIT_REGEX = Regex("[^\\p{L}\\p{N}]+")

    fun search(
        query: String,
        entries: List<Entry>,
        groups: Map<String, Group>,
    ): List<Match> {
        val raw = query.trim().lowercase()
        if (raw.isEmpty()) return emptyList()
        val queryTokens = raw.split(SPLIT_REGEX).filter { it.isNotEmpty() }
        if (queryTokens.isEmpty()) return emptyList()

        val matches = ArrayList<Match>()
        for (entry in entries) {
            val groupTitle = groups[entry.groupId]?.title.orEmpty()
            val titleScore = scoreField(raw, queryTokens, entry.title, weight = 3.0)
            val groupScore = scoreField(raw, queryTokens, groupTitle, weight = 1.4)
            var bestFieldScore = 0.0
            var fieldExact = false
            for (f in entry.fields) {
                val labelScore = scoreField(raw, queryTokens, f.title, weight = 1.0)
                if (labelScore.score > bestFieldScore) {
                    bestFieldScore = labelScore.score
                    fieldExact = labelScore.exact
                }
                // Hidden values (passwords, PINs) are deliberately never searched.
                if (!f.hidden && f.value.isNotBlank()) {
                    val valueScore = scoreField(raw, queryTokens, f.value, weight = 2.0)
                    if (valueScore.score > bestFieldScore) {
                        bestFieldScore = valueScore.score
                        fieldExact = valueScore.exact
                    }
                }
            }
            val notesScore = scoreField(raw, queryTokens, entry.notes, weight = 1.2)

            val top = max(max(titleScore.score, groupScore.score), max(bestFieldScore, notesScore.score))
            if (top > 0.0) {
                val isExact = titleScore.exact || groupScore.exact || fieldExact || notesScore.exact
                // Combine primary hit with small boost for corroborating fields.
                val bonus = listOf(titleScore.score, groupScore.score, bestFieldScore, notesScore.score)
                    .sortedDescending()
                    .drop(1)
                    .sum() * 0.08
                matches += Match(entry = entry, score = top + bonus, isExact = isExact)
            }
        }
        return matches.sortedWith(compareByDescending<Match> { it.score }.thenBy { it.entry.title.lowercase() })
    }

    private data class FieldScore(val score: Double, val exact: Boolean)

    private fun scoreField(rawQuery: String, queryTokens: List<String>, rawText: String, weight: Double): FieldScore {
        val text = rawText.trim().lowercase()
        if (text.isEmpty()) return FieldScore(0.0, false)

        // Direct strong matches on the full string.
        if (text == rawQuery) return FieldScore(140.0 * weight, true)
        if (text.startsWith(rawQuery)) return FieldScore(120.0 * weight, true)
        val idx = text.indexOf(rawQuery)
        if (idx >= 0) {
            val wordBoundary = idx == 0 || !text[idx - 1].isLetterOrDigit()
            val base = if (wordBoundary) 105.0 else 92.0
            return FieldScore(base * weight, true)
        }

        // Token-by-token fuzzy matching.
        val textTokens = text.split(SPLIT_REGEX).filter { it.isNotEmpty() }
        if (textTokens.isEmpty()) return FieldScore(0.0, false)

        var total = 0.0
        var matchedCount = 0
        for (qt in queryTokens) {
            var bestToken = 0.0
            for (tt in textTokens) {
                val s = scoreToken(qt, tt)
                if (s > bestToken) bestToken = s
                if (bestToken >= 1.0) break
            }
            if (bestToken >= 0.45) {
                total += bestToken
                matchedCount++
            }
        }

        if (matchedCount > 0) {
            val coverage = matchedCount.toDouble() / queryTokens.size
            val avg = total / queryTokens.size
            // Multi-word queries require either all tokens matched or strong partial match.
            if (queryTokens.size == 1 || coverage >= 0.5) {
                val score = (45.0 + 45.0 * avg) * coverage * weight
                return FieldScore(score, false)
            }
        }

        // Whole-string fuzzy check for single-word queries against concatenated/compact names.
        if (queryTokens.size == 1 && rawQuery.length >= 3) {
            val dist = damerauLevenshtein(rawQuery, text)
            val maxLen = max(rawQuery.length, text.length)
            val maxAllowed = allowedEdits(min(rawQuery.length, text.length))
            if (dist <= maxAllowed && abs(rawQuery.length - text.length) <= maxAllowed + 2) {
                val sim = 1.0 - dist.toDouble() / maxLen
                return FieldScore((38.0 + 40.0 * sim) * weight, false)
            }
            // Ordered subsequence fallback (e.g. "ntflx" -> "netflix").
            if (rawQuery.length >= 3 && isSubsequence(rawQuery, text)) {
                val compactness = rawQuery.length.toDouble() / text.length.coerceAtLeast(1)
                if (compactness >= 0.35) {
                    return FieldScore((28.0 + 30.0 * compactness) * weight, false)
                }
            }
        }

        return FieldScore(0.0, false)
    }

    private fun scoreToken(qt: String, tt: String): Double {
        if (qt == tt) return 1.0
        if (tt.startsWith(qt)) return 0.92
        if (qt.length >= 3 && tt.contains(qt)) return 0.82

        val minLen = min(qt.length, tt.length)
        val maxLen = max(qt.length, tt.length)
        if (minLen < 2) return 0.0

        val allowed = allowedEdits(minLen)
        // Quick length-bound pruning
        if (abs(qt.length - tt.length) <= allowed + 1) {
            val dist = damerauLevenshtein(qt, tt)
            if (dist <= allowed) {
                return (1.0 - dist.toDouble() / maxLen).coerceIn(0.45, 0.90)
            }
        }

        // Prefix edit-distance check (handles typing a misspelled prefix like "netfx" vs "netflix.com").
        if (qt.length >= 3 && tt.length > qt.length) {
            val prefix = tt.substring(0, min(tt.length, qt.length + 1))
            val dist = damerauLevenshtein(qt, prefix)
            if (dist <= allowed) {
                return (0.85 - dist.toDouble() / prefix.length * 0.6).coerceIn(0.45, 0.82)
            }
        }

        if (qt.length >= 3 && isSubsequence(qt, tt)) {
            val ratio = qt.length.toDouble() / tt.length
            if (ratio >= 0.5) return 0.48 + 0.25 * ratio
        }
        return 0.0
    }

    private fun allowedEdits(len: Int): Int = when {
        len <= 2 -> 0
        len <= 4 -> 1
        len <= 8 -> 2
        else -> 3
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var i = 0
        var j = 0
        while (i < needle.length && j < haystack.length) {
            if (needle[i] == haystack[j]) i++
            j++
        }
        return i == needle.length
    }

    /** Optimal String Alignment (restricted Damerau-Levenshtein) distance handling transpositions. */
    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m

        val d = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) d[i][0] = i
        for (j in 0..n) d[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(d[i - 1][j] + 1, d[i][j - 1] + 1),
                    d[i - 1][j - 1] + cost,
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, d[i - 2][j - 2] + 1)
                }
                d[i][j] = best
            }
        }
        return d[m][n]
    }
}
