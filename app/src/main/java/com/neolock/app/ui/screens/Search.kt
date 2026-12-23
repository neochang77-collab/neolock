package com.neolock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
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
import com.neolock.app.ui.EmojiBadge
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.theme.NeoColors

@Composable
fun SearchScreen(vm: AppViewModel) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val groups = remember(vm.vault.groups) { vm.vault.groups.associateBy { it.id } }
    val results = remember(query, vm.vault.entries) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList() else vm.vault.entries.filter { e ->
            e.title.lowercase().contains(q) ||
                e.notes.lowercase().contains(q) ||
                groups[e.groupId]?.title?.lowercase()?.contains(q) == true ||
                // Hidden values (passwords, PINs) are deliberately never searched.
                e.fields.any { f -> f.title.lowercase().contains(q) || (!f.hidden && f.value.lowercase().contains(q)) }
        }.sortedBy { it.title.lowercase() }
    }

    ScreenFrame("Search", { vm.back() }) {
        Column(Modifier.fillMaxSize().imePadding()) {
            GlassTextField(
                query, { query = it }, "Search titles, notes, usernames…",
                Modifier.padding(horizontal = 16.dp).focusRequester(focus),
                imeAction = ImeAction.Search,
                trailing = { Icon(Icons.Rounded.Search, null, tint = NeoColors.TextSecondary, modifier = Modifier.padding(end = 8.dp)) },
            )
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (query.isNotBlank() && results.isEmpty()) item {
                    Text("No matches", color = NeoColors.TextSecondary, modifier = Modifier.padding(8.dp))
                }
                items(results, key = { it.id }) { e ->
                    val g = groups[e.groupId]
                    GlassCard(
                        Modifier.fillMaxWidth(),
                        onClick = { vm.navigate(Route.EntryView(e.id)) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            EmojiBadge(g?.icon ?: "🔑", 40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(e.title, color = NeoColors.TextPrimary, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(g?.title ?: "", color = NeoColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
