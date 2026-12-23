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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import android.os.SystemClock
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import com.neolock.app.data.Entry
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.FieldDef
import com.neolock.app.data.Group
import com.neolock.app.data.newId
import com.neolock.app.ui.EmojiBadge
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.theme.BrandBrush
import com.neolock.app.ui.theme.NeoColors

@Composable
fun GroupScreen(vm: AppViewModel, groupId: String) {
    val group = vm.vault.groups.firstOrNull { it.id == groupId }
    if (group == null) { LaunchedEffect(Unit) { vm.back() }; return }
    val alpha = vm.settings.alphaEntries
    val shownEntries = remember(vm.vault.entries, groupId, alpha) {
        val list = vm.vault.entries.filter { it.groupId == groupId }
        if (alpha) list.sortedBy { it.title.lowercase() } else list
    }

    // --- long-press + drag to rearrange items (same behaviour as groups on the home screen) ---
    var dragOrder by remember { mutableStateOf<List<Entry>?>(null) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableFloatStateOf(0f) }
    var lastDragEnd by remember { mutableLongStateOf(0L) }
    var swapFromOffset by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val entries = dragOrder ?: shownEntries

    fun checkSwap() {
        val id = draggedId ?: return
        val cur = dragOrder ?: return
        val info = listState.layoutInfo.visibleItemsInfo
        val me = info.firstOrNull { it.key == id } ?: return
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
        if (draggedId != null && o != null) vm.setEntryOrder(groupId, o.map { it.id })
        draggedId = null
        dragOrder = null
        dragDelta = 0f
        swapFromOffset = null
        lastDragEnd = SystemClock.elapsedRealtime()
    }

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

    Box(Modifier.fillMaxSize()) {
        ScreenFrame(
            title = "${group.icon}  ${group.title}",
            onBack = { vm.back() },
            actions = { GlassIconButton(Icons.Rounded.Edit, "Edit group", { vm.navigate(Route.GroupEdit(group.id)) }) },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (entries.isEmpty()) item {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("Nothing here yet", color = NeoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Tap “Add item” to store your first entry in ${group.title}.", color = NeoColors.TextSecondary,
                            modifier = Modifier.padding(top = 6.dp))
                    }
                }
                items(entries, key = { it.id }) { e ->
                    val sub = e.fields.firstOrNull { !it.hidden && it.value.isNotBlank() }?.value ?: ""
                    val dragging = e.id == draggedId
                    GlassCard(
                        Modifier
                            .fillMaxWidth()
                            .then(if (dragging) Modifier else Modifier.animateItem())
                            .pointerInput(e.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        if (vm.settings.alphaEntries) {
                                            vm.showToast("Turn off “Sort items A–Z” in Settings to rearrange")
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOrder = shownEntries
                                            dragDelta = 0f
                                            swapFromOffset = null
                                            draggedId = e.id
                                        }
                                    },
                                    onDrag = { change, amount ->
                                        if (draggedId == e.id) {
                                            change.consume()
                                            dragDelta += amount.y
                                            checkSwap()
                                        }
                                    },
                                    onDragEnd = { if (draggedId == e.id) finishDrag() },
                                    onDragCancel = { if (draggedId == e.id) finishDrag() },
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
                                vm.navigate(Route.EntryView(e.id))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.title.ifBlank { "Untitled" }, color = NeoColors.TextPrimary, fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (sub.isNotEmpty()) Text(sub, color = NeoColors.TextSecondary, fontSize = 13.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = NeoColors.TextTertiary)
                        }
                    }
                }
            }
        }
        AddFab("Add item", Modifier.align(Alignment.BottomEnd)) { vm.navigate(Route.EntryEdit(null, group.id)) }
    }
}

@Composable
fun AddFab(text: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(20.dp)
            .clip(RoundedCornerShape(50))
            .background(BrandBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.Add, null, tint = NeoColors.OnBrand)
        Text(text, color = NeoColors.OnBrand, fontWeight = FontWeight.Bold)
    }
}

private val EMOJIS = listOf(
    "🔑", "🔐", "🗝️", "💳", "🏦", "💰", "🧾", "📶", "🌐", "📧", "👤", "🪪",
    "🏠", "🚗", "✈️", "🏥", "🎓", "💼", "🛒", "🎮", "📱", "💻", "🖥️", "🎵",
    "📷", "📚", "🔒", "🛡️", "⭐", "❤️", "📝", "📁", "🎁", "⚙️", "🔔", "💎",
)

@Composable
fun GroupEditScreen(vm: AppViewModel, groupId: String?) {
    val existing = remember(groupId) { vm.vault.groups.firstOrNull { it.id == groupId } }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "🔑") }
    val fields = remember {
        mutableStateListOf<FieldDef>().also { l ->
            if (existing != null) l.addAll(existing.fields) else l.addAll(com.neolock.app.data.DefaultGroups.loginTemplate())
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val entryCount = existing?.let { g -> vm.vault.entries.count { it.groupId == g.id } } ?: 0

    ScreenFrame(
        title = if (existing == null) "New group" else "Edit group",
        onBack = { vm.back() },
        actions = {
            if (existing != null) GlassIconButton(Icons.Rounded.Delete, "Delete group", { confirmDelete = true }, tint = NeoColors.Danger)
        },
    ) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassTextField(title, { title = it }, "Group name")
            SectionLabel("Icon")
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                EMOJIS.chunked(6).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        rowItems.forEach { e ->
                            val sel = e == icon
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                                    .border(1.dp, if (sel) NeoColors.Cyan else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { icon = e },
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = 24.sp) }
                        }
                    }
                }
            }
            SectionLabel("Field template")
            Text(
                "New entries in this group start with these fields. Hidden fields are masked until you reveal them.",
                color = NeoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp),
            )
            fields.forEachIndexed { i, f ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(f.title, { fields[i] = f.copy(title = it) }, "Field name", Modifier.weight(1f))
                    GlassIconButton(
                        if (f.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        if (f.hidden) "Hidden" else "Visible",
                        { fields[i] = f.copy(hidden = !f.hidden) },
                        tint = if (f.hidden) NeoColors.Cyan else NeoColors.TextSecondary,
                    )
                    GlassIconButton(Icons.Rounded.Close, "Remove field", { fields.removeAt(i) }, tint = NeoColors.Danger)
                }
            }
            GhostButton("Add field", { fields.add(FieldDef("", false)) }, icon = Icons.Rounded.Add)
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Save group", enabled = title.isNotBlank(), onClick = {
                val g = Group(
                    id = existing?.id ?: newId(),
                    title = title.trim(),
                    icon = icon,
                    fields = fields.filter { it.title.isNotBlank() }.map { it.copy(title = it.title.trim()) },
                )
                vm.saveGroup(g)
                vm.back()
            })
            Spacer(Modifier.height(32.dp).navigationBarsPadding())
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = NeoColors.Surface,
            title = { Text("Delete “${existing.title}”?", color = NeoColors.TextPrimary) },
            text = {
                Text(
                    if (entryCount == 0) "This group is empty." else "This also permanently deletes its $entryCount item${if (entryCount == 1) "" else "s"}.",
                    color = NeoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteGroup(existing.id)
                    vm.popToHome()
                }) { Text("Delete", color = NeoColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = NeoColors.TextSecondary) } },
        )
    }
}
