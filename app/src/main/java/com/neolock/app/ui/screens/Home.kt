package com.neolock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.Strength
import com.neolock.app.data.Vault
import com.neolock.app.ui.Chip
import com.neolock.app.ui.EmojiBadge
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.theme.BrandBrush
import com.neolock.app.ui.theme.NeoColors

private data class Health(val weak: Int, val reused: Int, val checked: Int)

private fun computeHealth(v: Vault): Health {
    val pws = v.entries.flatMap { e ->
        e.fields.filter { it.hidden && it.value.isNotEmpty() && it.title.contains("pass", ignoreCase = true) }
            .map { e.id to it.value }
    }
    val weak = pws.count { Strength.bits(it.second) < 45 }
    val reused = pws.groupBy { it.second }.values.filter { grp -> grp.map { it.first }.toSet().size > 1 }.sumOf { it.size }
    return Health(weak, reused, pws.size)
}

@Composable
fun HomeScreen(vm: AppViewModel) {
    val vault = vm.vault
    val groups = remember(vault.groups, vm.settings.alphaGroups) {
        if (vm.settings.alphaGroups) vault.groups.sortedBy { it.title.lowercase() } else vault.groups
    }
    val counts = remember(vault.entries) { vault.entries.groupingBy { it.groupId }.eachCount() }
    val health = remember(vault.entries) { computeHealth(vault) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Neolock",
                        style = MaterialTheme.typography.headlineMedium.copy(brush = BrandBrush),
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "${vault.entries.size} items · ${vault.groups.size} groups",
                        color = NeoColors.TextSecondary, fontSize = 13.sp,
                    )
                }
                GlassIconButton(Icons.Rounded.Search, "Search", { vm.navigate(Route.Search) })
                GlassIconButton(Icons.Rounded.Autorenew, "Password generator", { vm.navigate(Route.Generator) })
                GlassIconButton(Icons.Rounded.Settings, "Settings", { vm.navigate(Route.Settings) })
                GlassIconButton(Icons.Rounded.Lock, "Lock now", { vm.lock() }, tint = NeoColors.Cyan)
            }

            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (health.checked > 0) {
                    item(key = "health") { HealthCard(health) }
                }
                if (groups.isEmpty()) {
                    item(key = "empty") {
                        GlassCard(Modifier.fillMaxWidth()) {
                            Text("No groups yet", color = NeoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(
                                "Groups are categories with their own field templates — like Logins, Cards or Wi‑Fi. Tap “New group” to create one.",
                                color = NeoColors.TextSecondary, modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
                items(groups, key = { it.id }) { g ->
                    GlassCard(
                        Modifier.fillMaxWidth(),
                        onClick = { vm.navigate(Route.GroupView(g.id)) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            EmojiBadge(g.icon)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    g.title, color = NeoColors.TextPrimary, fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                val n = counts[g.id] ?: 0
                                Text(if (n == 1) "1 item" else "$n items", color = NeoColors.TextSecondary, fontSize = 13.sp)
                            }
                            GlassIconButton(Icons.Rounded.Edit, "Edit group", { vm.navigate(Route.GroupEdit(g.id)) }, size = 36.dp)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = NeoColors.TextTertiary)
                        }
                    }
                }
            }
        }

        // Floating "New group" action
        val shape = RoundedCornerShape(50)
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .clip(shape)
                .background(BrandBrush)
                .clickable { vm.navigate(Route.GroupEdit(null)) }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Add, null, tint = NeoColors.OnBrand)
            Text("New group", color = NeoColors.OnBrand, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HealthCard(h: Health) {
    val good = h.weak == 0 && h.reused == 0
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                if (good) Icons.Rounded.VerifiedUser else Icons.Rounded.Warning, null,
                tint = if (good) NeoColors.Mint else NeoColors.Amber, modifier = Modifier.size(28.dp),
            )
            Column(Modifier.weight(1f)) {
                Text("Vault health", color = NeoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                    if (good) "All ${h.checked} passwords look strong and unique." else "Review the passwords below.",
                    color = NeoColors.TextSecondary, fontSize = 13.sp,
                )
            }
        }
        if (!good) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (h.weak > 0) Chip("${h.weak} weak", NeoColors.Amber)
                if (h.reused > 0) Chip("${h.reused} reused", NeoColors.Pink)
            }
        }
    }
}
