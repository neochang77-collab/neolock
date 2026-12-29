package com.neolock.app.data

import kotlin.math.ln

data class GenOptions(
    val length: Int = 20,
    val lower: Boolean = true,
    val upper: Boolean = true,
    val digits: Boolean = true,
    val symbols: Boolean = true,
    val avoidAmbiguous: Boolean = true,
)

object PasswordGenerator {
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{};:,.?/~"
    private const val AMBIGUOUS = "O0oIl1|"

    fun generate(o: GenOptions): String {
        fun clean(s: String) = if (o.avoidAmbiguous) s.filter { it !in AMBIGUOUS } else s
        val sets = mutableListOf<String>()
        if (o.lower) sets += clean(LOWER)
        if (o.upper) sets += clean(UPPER)
        if (o.digits) sets += clean(DIGITS)
        if (o.symbols) sets += SYMBOLS
        if (sets.isEmpty()) sets += clean(LOWER)

        val length = o.length.coerceAtLeast(sets.size)
        val all = sets.joinToString("")
        val chars = ArrayList<Char>(length)
        // Guarantee at least one character from each selected class.
        sets.forEach { chars += it[Crypto.randomInt(it.length)] }
        while (chars.size < length) chars += all[Crypto.randomInt(all.length)]
        // Fisher-Yates shuffle with a CSPRNG.
        for (i in chars.indices.reversed()) {
            val j = Crypto.randomInt(i + 1)
            val t = chars[i]; chars[i] = chars[j]; chars[j] = t
        }
        return chars.joinToString("")
    }
}

object Strength {
    enum class Level(val label: String, val bars: Int) { Weak("Weak", 1), Fair("Fair", 2), Good("Good", 3), Strong("Strong", 4) }

    fun bits(pw: String): Double {
        if (pw.isEmpty()) return 0.0
        var pool = 0
        if (pw.any { it.isLowerCase() }) pool += 26
        if (pw.any { it.isUpperCase() }) pool += 26
        if (pw.any { it.isDigit() }) pool += 10
        if (pw.any { !it.isLetterOrDigit() }) pool += 33
        if (pool == 0) pool = 26
        // Penalise obvious repetition (e.g. "aaaaaaaa").
        val unique = pw.toSet().size
        val effectiveLen = if (unique <= 2) unique.toDouble() else pw.length.toDouble()
        return effectiveLen * ln(pool.toDouble()) / ln(2.0)
    }

    fun level(bits: Double): Level = when {
        bits < 40 -> Level.Weak
        bits < 60 -> Level.Fair
        bits < 80 -> Level.Good
        else -> Level.Strong
    }

    fun level(pw: String): Level = level(bits(pw))
}
