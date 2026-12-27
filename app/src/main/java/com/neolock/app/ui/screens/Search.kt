package com.neolock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.Entry
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.GroupIconBadge
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme
import kotlin.math.roundToInt

/**
 * Fuzzy search scoring:
 * - Exact case-insensitive substring match = highest score
 * - Levenshtein-like distance scoring for typo tolerance
 * - Prefix matches weighted higher than middle matches
 */
fun fuzzyScore(haystack: String, needle: String): Double {
    val h = haystack.lowercase()
    val n = needle.lowercase()
    if (n.isEmpty()) return 0.0

    // Exact match gets top score
    if (h.contains(n)) return h.indexOf(n).let { if (it == 0) 100.0 else 50.0 }

    // Calculate simple edit distance
    val len1 = h.length
    val len2 = n.length
    val dp = Array(len1 + 1) { IntArray(len2 + 1) }

    for (i in 0..len1) dp[i][0] = i
    for (j in 0..len2) dp[0][j] = j

    for (i in 1..len1) {
        for (j in 1..len2) {
            val cost = if (h[i - 1] == n[j - 1]) 0 else 1
            dp[i][j] = minOf(
                dp[i - 1][j] + 1,
                dp[i][j - 1] + 1,
                dp[i - 1][j - 1] + cost
            )
        }
    }

    val distance = dp[len1][len2]
    if (distance > n.length / 2) return 0.0 // Too many typos

    // Score based on edit distance and position
    val normalizedDist = distance.toDouble() / maxOf(1.0, n.length.toDouble())
    val score = 30.0 - (normalizedDist * 20.0) - (distance.toDouble() * 2.0)
    return if (score > 0) score else 0.0
}

fun fuzzySearch(query: String, entries: List<Entry>, groups: Map<String, String>): List<Pair<Entry, Double>> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()

    return entries.mapNotNull { entry ->
        val gTitle = groups[entry.groupId] ?: ""
        var score = 0.0

        // Title match (highest weight)
        score = maxOf(score, fuzzyScore(entry.title, q))

        // Notes match
        score = maxOf(score, fuzzyScore(entry.notes, q))

        // Group title match
        score = maxOf(score, fuzzyScore(gTitle, q) * 0.8)

        // Fields match (non-hidden only)
        entry.fields.filter { !it.hidden }.forEach { field ->
            score = maxOf(score, fuzzyScore(field.title, q) * 0.6)
            score = maxOf(score, fuzzyScore(field.value, q) * 0.4)
        }

        if (score > 0) Pair(entry, score) else null
    }.sortedByDescending { it.second }
}

@Composable
fun SearchScreen(vm: AppViewModel) {
    val c = NeoTheme.colors
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val groups = remember(vm.vault.groups) { vm.vault.groups.associateBy { it.id } }
    val groupTitles = groups.mapValues { it.value.title }

    val results = remember(query, vm.vault.entries) {
        val q = query.trim()
        if (q.isEmpty()) emptyList() else fuzzySearch(q, vm.vault.entries, groupTitles)
    }

    ScreenFrame("Search", { vm.back() }) {
        Column(Modifier.fillMaxSize().imePadding()) {
            GlassTextField(
                query, { query = it }, "Search titles, notes, usernames…",
                Modifier.padding(horizontal = 16.dp).focusRequester(focus),
                imeAction = ImeAction.Search,
                trailing = {
                    Icon(
                        Icons.Rounded.Search,
                        null,
                        tint = c.OrangeBright,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                },
            )
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                if (query.isNotBlank() && results.isEmpty()) item {
                    Text(
                        "No matches found",
                        color = c.TextSecondary,
                        fontFamily = NeoSans,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                items(results, key = { it.first.id }) { (entry, score) ->
                    val g = groups[entry.groupId]
                    GlassCard(
                        Modifier.fillMaxWidth(),
                        corner = 22.dp,
                        onClick = { vm.navigate(Route.EntryView(entry.id)) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            GroupIconBadge(g?.icon ?: "key", g?.title ?: "", colorKey = g?.color ?: "", size = 42.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title,
                                    color = c.TextPrimary,
                                    fontFamily = NeoSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    g?.title ?: "",
                                    color = c.TextSecondary,
                                    fontFamily = NeoSans,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    if (query.isNotBlank()) "Match confidence: ${(score * 100).roundToInt()}%" else "",
                                    color = c.TextTertiary,
                                    fontFamily = NeoSans,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}