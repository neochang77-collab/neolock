package com.neolock.app.data


/** Typo-tolerant matching: exact, prefix, substring, then edit distance (swapped letters count once). */
object FuzzySearch {
    private fun words(s: String) = s.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.isNotEmpty() }

    /** 0 = no match; higher is better. Every query word must match something. */
    fun score(query: String, text: String): Int {
        val q = words(query)
        val t = words(text)
        if (q.isEmpty() || t.isEmpty()) return 0
        val joined = t.joinToString("")
        var total = 0
        for (w in q) {
            val best = t.maxOf { word(w, it) }.coerceAtLeast(if (w in joined) 60 else 0)
            if (best == 0) return 0
            total += best
        }
        return total / q.size
    }

    private fun word(q: String, t: String): Int {
        if (q == t) return 100
        if (t.startsWith(q)) return 80
        if (q in t) return 60
        val allowed = when { q.length < 3 -> 0; q.length < 6 -> 1; else -> 2 }
        if (allowed == 0) return 0
        // Compare with the whole word, and with its start so half-typed words still match.
        val d = minOf(distance(q, t), distance(q, t.take(q.length)))
        return if (d <= allowed) 50 - d * 10 else 0
    }

    private fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { i -> IntArray(b.length + 1) { j -> if (i == 0) j else if (j == 0) i else 0 } }
        for (i in 1..a.length) for (j in 1..b.length) {
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }
}
