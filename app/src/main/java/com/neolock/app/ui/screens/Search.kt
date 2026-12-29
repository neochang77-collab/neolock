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
import com.neolock.app.data.FuzzySearch
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.GroupIconBadge
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.effectiveEntryAppearance
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme

@Composable
fun SearchScreen(vm: AppViewModel) {
    val c = NeoTheme.colors
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val groups = remember(vm.vault.groups) { vm.vault.groups.associateBy { it.id } }
    val results = remember(query, vm.vault.entries, groups) {
        FuzzySearch.search(query, vm.vault.entries, groups)
    }
    val hasFuzzyOnly = results.isNotEmpty() && results.none { it.isExact }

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
                if (query.isBlank()) item {
                    Text(
                        "Elastic search finds items even with minor typos.",
                        color = c.TextTertiary,
                        fontFamily = NeoSans,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (query.isNotBlank() && results.isEmpty()) item {
                    Text(
                        "No matches found",
                        color = c.TextSecondary,
                        fontFamily = NeoSans,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                if (hasFuzzyOnly) item {
                    SectionLabel("Closest matches")
                }
                items(results, key = { it.entry.id }) { match ->
                    val e = match.entry
                    val g = groups[e.groupId]
                    val (entryIcon, entryColor) = effectiveEntryAppearance(
                        entryIcon = e.icon,
                        entryTitle = e.title,
                        entryColor = e.color,
                        groupIcon = g?.icon ?: "",
                        groupTitle = g?.title ?: "",
                        groupColor = g?.color ?: "",
                    )
                    GlassCard(
                        Modifier.fillMaxWidth(),
                        corner = 22.dp,
                        onClick = { vm.navigate(Route.EntryView(e.id)) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            GroupIconBadge(entryIcon, e.title, colorKey = entryColor, size = 42.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    e.title,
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
                            }
                        }
                    }
                }
            }
        }
    }
}
