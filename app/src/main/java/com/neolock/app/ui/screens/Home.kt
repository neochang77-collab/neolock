package com.neolock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.os.SystemClock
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.Group
import com.neolock.app.ui.EmojiBadge
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.theme.BrandBrush
import com.neolock.app.ui.theme.NeoColors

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
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                    val dragging = g.id == draggedId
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
                                    .graphicsLayer { translationY = dragDelta; scaleX = 1.03f; scaleY = 1.03f }
                                    .border(2.dp, NeoColors.Cyan, RoundedCornerShape(22.dp))
                                else Modifier
                            ),
                        onClick = {
                            if (draggedId == null && SystemClock.elapsedRealtime() - lastDragEnd > 400) {
                                vm.navigate(Route.GroupView(g.id))
                            }
                        },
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
