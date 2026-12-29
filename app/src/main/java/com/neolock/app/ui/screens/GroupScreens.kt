package com.neolock.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.neolock.app.data.DefaultGroups
import com.neolock.app.data.Entry
import com.neolock.app.data.FieldDef
import com.neolock.app.data.Group
import com.neolock.app.data.newId
import com.neolock.app.ui.FloatingAddPill
import com.neolock.app.ui.GROUP_COLOR_OPTIONS
import com.neolock.app.ui.GROUP_ICON_OPTIONS
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.GroupIconBadge
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.defaultColorKeyForIcon
import com.neolock.app.ui.effectiveEntryAppearance
import com.neolock.app.ui.groupColorLabel
import com.neolock.app.ui.normalizeGroupIconKey
import com.neolock.app.ui.resolveGroupColor
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme

@Composable
fun GroupScreen(vm: AppViewModel, groupId: String) {
    val c = NeoTheme.colors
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
            title = group.title,
            subtitle = if (entries.size == 1) "1 item" else "${entries.size} items",
            leading = { GroupIconBadge(group.icon, group.title, colorKey = group.color, size = 40.dp) },
            onBack = { vm.back() },
            actions = { GlassIconButton(Icons.Rounded.Edit, "Edit group", { vm.navigate(Route.GroupEdit(group.id)) }, size = 40.dp) },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                if (entries.isEmpty()) item {
                    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                        Text(
                            "Nothing here yet",
                            color = c.TextPrimary,
                            fontFamily = NeoSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            "Tap “Add item” to store your first entry in ${group.title}.",
                            color = c.TextSecondary,
                            fontFamily = NeoSans,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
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
                                    .graphicsLayer { translationY = dragDelta; scaleX = 1.025f; scaleY = 1.025f }
                                    .border(1.5.dp, c.Orange, RoundedCornerShape(22.dp))
                                else Modifier
                            ),
                        corner = 22.dp,
                        onClick = {
                            if (draggedId == null && SystemClock.elapsedRealtime() - lastDragEnd > 400) {
                                vm.navigate(Route.EntryView(e.id))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val (entryIcon, entryColor) = effectiveEntryAppearance(
                                entryIcon = e.icon,
                                entryTitle = e.title,
                                entryColor = e.color,
                                groupIcon = group.icon,
                                groupTitle = group.title,
                                groupColor = group.color,
                            )
                            GroupIconBadge(entryIcon, e.title, colorKey = entryColor, size = 40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    e.title.ifBlank { "Untitled" },
                                    color = c.TextPrimary,
                                    fontFamily = NeoSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    letterSpacing = (-0.15).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (sub.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        sub,
                                        color = c.TextSecondary,
                                        fontFamily = NeoSans,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = c.TextTertiary,
                                modifier = Modifier.size(20.dp),
                            )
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
    FloatingAddPill(text = text, icon = Icons.Rounded.Add, modifier = modifier, onClick = onClick)
}

@Composable
fun GroupEditScreen(vm: AppViewModel, groupId: String?) {
    val c = NeoTheme.colors
    val existing = remember(groupId) { vm.vault.groups.firstOrNull { it.id == groupId } }
    val initialIcon = remember(existing) { existing?.icon?.let(::normalizeGroupIconKey) ?: "key" }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var icon by remember { mutableStateOf(initialIcon) }
    var colorKey by remember {
        mutableStateOf(
            existing?.color?.takeIf { it.isNotBlank() } ?: defaultColorKeyForIcon(initialIcon)
        )
    }

    val fields = remember {
        mutableStateListOf<FieldDef>().also { l ->
            if (existing != null) l.addAll(existing.fields) else l.addAll(DefaultGroups.loginTemplate())
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val entryCount = existing?.let { g -> vm.vault.entries.count { it.groupId == g.id } } ?: 0

    ScreenFrame(
        title = if (existing == null) "New group" else "Edit group",
        onBack = { vm.back() },
        actions = {
            if (existing != null) {
                GlassIconButton(
                    Icons.Rounded.Delete,
                    "Delete group",
                    { confirmDelete = true },
                    tint = c.Danger,
                    size = 40.dp,
                )
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassTextField(title, { title = it }, "Group name")

            IconColorPicker(
                selectedIcon = icon,
                onIconSelected = { icon = it },
                selectedColorKey = colorKey,
                onColorSelected = { colorKey = it },
            )

            SectionLabel("Field template")
            Text(
                "New entries in this group start with these fields. Hidden fields are masked until you reveal them.",
                color = c.TextSecondary,
                fontFamily = NeoSans,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            fields.forEachIndexed { i, f ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassTextField(f.title, { fields[i] = f.copy(title = it) }, "Field name", Modifier.weight(1f))
                    GlassIconButton(
                        if (f.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        if (f.hidden) "Hidden" else "Visible",
                        { fields[i] = f.copy(hidden = !f.hidden) },
                        tint = if (f.hidden) c.OrangeBright else c.TextSecondary,
                        size = 40.dp,
                    )
                    GlassIconButton(
                        Icons.Rounded.Close,
                        "Remove field",
                        { fields.removeAt(i) },
                        tint = c.Danger,
                        size = 40.dp,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            GhostButton("Add field", { fields.add(FieldDef("", false)) }, icon = Icons.Rounded.Add)
            Spacer(Modifier.height(6.dp))
            PrimaryButton("Save group", enabled = title.isNotBlank(), onClick = {
                val g = Group(
                    id = existing?.id ?: newId(),
                    title = title.trim(),
                    icon = icon,
                    fields = fields.filter { it.title.isNotBlank() }.map { it.copy(title = it.title.trim()) },
                    color = colorKey,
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
            containerColor = c.SurfaceDialog,
            title = { Text("Delete “${existing.title}”?", color = c.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (entryCount == 0) "This group is empty." else "This also permanently deletes its $entryCount item${if (entryCount == 1) "" else "s"}.",
                    color = c.TextSecondary,
                    fontFamily = NeoSans,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteGroup(existing.id)
                    vm.popToHome()
                }) { Text("Delete", color = c.Danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = c.TextSecondary) }
            },
        )
    }
}

@Composable
fun IconColorPicker(
    selectedIcon: String,
    onIconSelected: (String) -> Unit,
    selectedColorKey: String,
    onColorSelected: (String) -> Unit,
    iconLabelSuffix: String? = null,
) {
    val c = NeoTheme.colors
    val selectedColor = resolveGroupColor(selectedColorKey, c.isDark) ?: c.OrangeBright

    SectionLabel(if (iconLabelSuffix.isNullOrBlank()) "Icon" else "Icon · $iconLabelSuffix")
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GROUP_ICON_OPTIONS.chunked(6).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    rowItems.forEach { opt ->
                        val sel = opt.key == selectedIcon
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (sel) Brush.radialGradient(
                                        listOf(
                                            selectedColor.copy(alpha = if (c.isDark) 0.28f else 0.18f),
                                            c.WellActiveBase,
                                        )
                                    ) else Brush.verticalGradient(
                                        listOf(c.WellInactiveTop, c.WellInactiveBottom)
                                    )
                                )
                                .border(
                                    if (sel) 1.4.dp else 1.dp,
                                    if (sel) selectedColor else c.PickerUnselectedBorder,
                                    CircleShape,
                                )
                                .clickable { onIconSelected(opt.key) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = if (sel) selectedColor else c.TextSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    SectionLabel("Color · ${groupColorLabel(selectedColorKey)}")
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GROUP_COLOR_OPTIONS.chunked(6).forEach { rowColors ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    rowColors.forEach { opt ->
                        val swatch = opt.colorFor(c.isDark)
                        val sel = opt.key == selectedColorKey
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (sel) swatch.copy(alpha = if (c.isDark) 0.22f else 0.16f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (sel) 1.6.dp else 1.dp,
                                    color = if (sel) swatch else c.PickerUnselectedBorder,
                                    shape = CircleShape,
                                )
                                .clickable { onColorSelected(opt.key) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(if (sel) 28.dp else 26.dp)
                                    .shadow(
                                        elevation = if (sel) 6.dp else 2.dp,
                                        shape = CircleShape,
                                        clip = false,
                                        ambientColor = swatch.copy(alpha = if (c.isDark) 0.50f else 0.28f),
                                        spotColor = c.ShadowSpot,
                                    )
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        0.8.dp,
                                        Color.White.copy(alpha = if (c.isDark) 0.35f else 0.55f),
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (sel) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = opt.label,
                                        tint = if (c.isDark) Color(0xFF14151C) else Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
