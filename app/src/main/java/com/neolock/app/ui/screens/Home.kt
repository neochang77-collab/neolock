package com.neolock.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.Group
import com.neolock.app.ui.BrandWordmark
import com.neolock.app.ui.EyebrowLabel
import com.neolock.app.ui.FloatingAddPill
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.GroupIconBadge
import com.neolock.app.ui.IconWell
import com.neolock.app.ui.StatusDotLabel
import com.neolock.app.ui.theme.NeoColors
import com.neolock.app.ui.theme.NeoSans

@Composable
fun HomeScreen(vm: AppViewModel) {
    val vault = vm.vault
    val shownGroups = remember(vault.groups, vm.settings.alphaGroups) {
        if (vm.settings.alphaGroups) vault.groups.sortedBy { it.title.lowercase() } else vault.groups
    }

    // --- long-press + drag to rearrange groups ---
    var dragOrder by remember { mutableStateOf<List<Group>?>(null) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableFloatStateOf(0f) }
    var lastDragEnd by remember { mutableLongStateOf(0L) }
    var swapFromOffset by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val groups = dragOrder ?: shownGroups

    fun checkSwap() {
        val id = draggedId ?: return
        val cur = dragOrder ?: return
        val info = listState.layoutInfo.visibleItemsInfo
        val me = info.firstOrNull { it.key == id } ?: return
        // wait until the previous swap has been laid out
        val pending = swapFromOffset
        if (pending != null) { if (me.offset == pending) return else swapFromOffset = null }
        val center = me.offset + me.size / 2f + dragDelta
        val target = info.firstOrNull { it.key != id && center >= it.offset && center < it.offset + it.size } ?: return
        val from = cur.indexOfFirst { it.id == id }
        val to = cur.indexOfFirst { it.id == target.key }
        if (from < 0 || to < 0 || from == to) return
        val newOffset = if (to > from) target.offset + target.size - me.size else target.offset
        dragDelta += me.offset - newOffset
        swapFromOffset = me.offset
        dragOrder = cur.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun finishDrag() {
        val o = dragOrder
        if (draggedId != null && o != null) vm.setGroupOrder(o.map { it.id })
        draggedId = null
        dragOrder = null
        dragDelta = 0f
        swapFromOffset = null
        lastDragEnd = SystemClock.elapsedRealtime()
    }

    // auto-scroll while dragging near the top/bottom edge
    LaunchedEffect(draggedId) {
        if (draggedId == null) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val id = draggedId ?: break
            val lay = listState.layoutInfo
            val me = lay.visibleItemsInfo.firstOrNull { it.key == id }
            if (me != null) {
                val top = me.offset + dragDelta
                val bottom = top + me.size
                val speed = when {
                    top < lay.viewportStartOffset + 60f -> -14f
                    bottom > lay.viewportEndOffset - 60f -> 14f
                    else -> 0f
                }
                if (speed != 0f) dragDelta += listState.scrollBy(speed)
            }
            checkSwap()
        }
    }
    val counts = remember(vault.entries) { vault.entries.groupingBy { it.groupId }.eachCount() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // Obsidian header matching reference typography, eyebrow & button hierarchy
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            ) {
                EyebrowLabel("Offline vault")
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(Modifier.weight(1f).padding(end = 4.dp)) {
                        BrandWordmark(fontSize = 27.sp)
                        Spacer(Modifier.height(3.dp))
                        StatusDotLabel(
                            text = "${vault.entries.size} items · ${vault.groups.size} groups",
                            dotColor = NeoColors.Mint,
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Search",
                        onClick = { vm.navigate(Route.Search) },
                        size = 38.dp,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Autorenew,
                        contentDescription = "Password generator",
                        onClick = { vm.navigate(Route.Generator) },
                        size = 38.dp,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = { vm.navigate(Route.Settings) },
                        size = 38.dp,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Lock,
                        contentDescription = "Lock now",
                        onClick = { vm.lock() },
                        tint = NeoColors.OrangeBright,
                        size = 38.dp,
                        badgeColor = NeoColors.Orange,
                        glowColor = NeoColors.Orange,
                    )
                }
            }

            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (groups.isEmpty()) {
                    item(key = "empty") {
                        GlassCard(
                            Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(24.dp),
                        ) {
                            IconWell(
                                vector = Icons.Rounded.FolderOpen,
                                tint = NeoColors.OrangeBright,
                                size = 50.dp,
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "No groups yet",
                                color = NeoColors.TextPrimary,
                                fontFamily = NeoSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = (-0.3).sp,
                            )
                            Text(
                                "Groups are categories with their own field templates — like Logins, Cards or Wi‑Fi. Tap “New group” to create one.",
                                color = NeoColors.TextSecondary,
                                fontFamily = NeoSans,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
                items(groups, key = { it.id }) { g ->
                    val dragging = g.id == draggedId
                    val n = counts[g.id] ?: 0
                    GlassCard(
                        Modifier
                            .fillMaxWidth()
                            .then(if (dragging) Modifier else Modifier.animateItem())
                            .pointerInput(g.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        if (vm.settings.alphaGroups) {
                                            vm.showToast("Turn off “Sort groups A–Z” in Settings to rearrange")
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOrder = vm.vault.groups
                                            dragDelta = 0f
                                            swapFromOffset = null
                                            draggedId = g.id
                                        }
                                    },
                                    onDrag = { change, amount ->
                                        if (draggedId == g.id) {
                                            change.consume()
                                            dragDelta += amount.y
                                            checkSwap()
                                        }
                                    },
                                    onDragEnd = { if (draggedId == g.id) finishDrag() },
                                    onDragCancel = { if (draggedId == g.id) finishDrag() },
                                )
                            }
                            .then(
                                if (dragging) Modifier
                                    .zIndex(1f)
                                    .graphicsLayer { translationY = dragDelta; scaleX = 1.025f; scaleY = 1.025f }
                                    .border(1.5.dp, NeoColors.Orange, RoundedCornerShape(24.dp))
                                else Modifier
                            ),
                        onClick = {
                            if (draggedId == null && SystemClock.elapsedRealtime() - lastDragEnd > 400) {
                                vm.navigate(Route.GroupView(g.id))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            GroupIconBadge(
                                iconKey = g.icon,
                                groupTitle = g.title,
                                size = 48.dp,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    g.title,
                                    color = NeoColors.TextPrimary,
                                    fontFamily = NeoSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    letterSpacing = (-0.2).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (n == 1) "1 item" else "$n items",
                                    color = NeoColors.TextSecondary,
                                    fontFamily = NeoSans,
                                    fontSize = 13.sp,
                                )
                            }
                            GlassIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Edit group",
                                onClick = { vm.navigate(Route.GroupEdit(g.id)) },
                                tint = NeoColors.TextSecondary,
                                size = 34.dp,
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = NeoColors.TextTertiary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Floating luminous orange "New group" pill
        FloatingAddPill(
            text = "New group",
            icon = Icons.Rounded.Add,
            modifier = Modifier.align(Alignment.BottomEnd),
            onClick = { vm.navigate(Route.GroupEdit(null)) },
        )
    }
}
