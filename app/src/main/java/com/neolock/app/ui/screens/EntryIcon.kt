package com.neolock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.neolock.app.data.Entry
import com.neolock.app.data.Group
import com.neolock.app.ui.*
import com.neolock.app.ui.theme.NeoTheme

@Composable
fun EntryBadge(e: Entry, g: Group?, size: Int = 42) {
    val (icon, color) = entryIconKeys(e.title, e.icon, e.color, g?.icon ?: "key", g?.color ?: "")
    GroupIconBadge(icon, g?.title ?: "", colorKey = color, size = size.dp)
}

/** Same icon and colour choices as the group editor. An empty icon key means automatic. */
@Composable
fun EntryIconPicker(icon: String, color: String, onIcon: (String) -> Unit, onColor: (String) -> Unit) {
    val c = NeoTheme.colors
    GhostButton(if (icon.isEmpty()) "Automatic icon (selected)" else "Use automatic icon", { onIcon("") })
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GROUP_ICON_OPTIONS.chunked(3).forEach { col ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        col.forEach { o ->
                            Box(Modifier.clip(CircleShape).clickable { onIcon(o.key) }
                                .border(2.dp, if (o.key == icon) c.OrangeBright else c.PickerUnselectedBorder, CircleShape).padding(3.dp)) {
                                GroupIconBadge(o.key, colorKey = color, size = 40.dp)
                            }
                        }
                    }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GROUP_COLOR_OPTIONS.forEach { o ->
                    Box(Modifier.size(34.dp).clip(CircleShape).background(o.colorFor(c.isDark)).clickable { onColor(o.key) }
                        .border(if (o.key == color) 3.dp else 0.dp, c.TextPrimary, CircleShape))
                }
            }
        }
    }
}
