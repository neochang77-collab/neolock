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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.Clip
import com.neolock.app.data.Entry
import com.neolock.app.data.Field
import com.neolock.app.data.newId
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.GlassSwitch
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.GroupIconBadge
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.defaultColorKeyForIcon
import com.neolock.app.ui.effectiveEntryAppearance
import com.neolock.app.ui.inferEntryIconKey
import com.neolock.app.ui.normalizeGroupIconKey
import com.neolock.app.ui.theme.NeoMono
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun EntryScreen(vm: AppViewModel, entryId: String) {
    val c = NeoTheme.colors
    val entry = vm.vault.entries.firstOrNull { it.id == entryId }
    if (entry == null) { LaunchedEffect(Unit) { vm.back() }; return }
    val group = vm.vault.groups.firstOrNull { it.id == entry.groupId }
    val context = LocalContext.current
    val revealed = remember(entryId) { mutableStateMapOf<Int, Boolean>() }
    var confirmDelete by remember { mutableStateOf(false) }

    val fields = remember(entry, vm.settings.alphaFields) {
        val indexed = entry.fields.withIndex().toList()
        if (vm.settings.alphaFields) indexed.sortedBy { it.value.title.lowercase() } else indexed
    }

    val (entryIcon, entryColor) = effectiveEntryAppearance(
        entryIcon = entry.icon,
        entryTitle = entry.title,
        entryColor = entry.color,
        groupIcon = group?.icon ?: "",
        groupTitle = group?.title ?: "",
        groupColor = group?.color ?: "",
    )

    ScreenFrame(
        title = entry.title.ifBlank { "Untitled" },
        subtitle = group?.title,
        leading = { GroupIconBadge(entryIcon, entry.title, colorKey = entryColor, size = 38.dp) },
        onBack = { vm.back() },
        actions = {
            GlassIconButton(Icons.Rounded.Edit, "Edit", { vm.navigate(Route.EntryEdit(entry.id, entry.groupId)) }, size = 40.dp)
            GlassIconButton(Icons.Rounded.Delete, "Delete", { confirmDelete = true }, tint = c.Danger, size = 40.dp)
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            fields.forEach { (idx, f) ->
                val show = !f.hidden || revealed[idx] == true
                GlassCard(
                    Modifier.fillMaxWidth(),
                    corner = 22.dp,
                    onClick = {
                        if (f.value.isNotEmpty()) {
                            Clip.copy(context, f.title, f.value, if (f.hidden) vm.settings.clipSec else 0)
                            vm.showToast(
                                if (f.hidden && vm.settings.clipSec > 0) "${f.title} copied · clears in ${vm.settings.clipSec}s"
                                else "${f.title} copied"
                            )
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                f.title.uppercase(),
                                color = c.TextTertiary,
                                fontFamily = NeoSans,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp,
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                when {
                                    f.value.isEmpty() -> "—"
                                    show -> f.value
                                    else -> "••••••••••"
                                },
                                color = if (f.value.isEmpty()) c.TextTertiary else c.TextPrimary,
                                fontSize = if (f.hidden && show) 16.sp else 17.sp,
                                fontFamily = if (f.hidden) NeoMono else NeoSans,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        if (f.hidden && f.value.isNotEmpty()) {
                            GlassIconButton(
                                if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                if (show) "Hide" else "Reveal",
                                { revealed[idx] = !show },
                                tint = if (show) c.OrangeBright else c.TextSecondary,
                                size = 38.dp,
                            )
                        }
                        if (f.value.isNotEmpty()) {
                            GlassIconButton(
                                Icons.Rounded.ContentCopy,
                                "Copy ${f.title}",
                                {
                                    Clip.copy(context, f.title, f.value, if (f.hidden) vm.settings.clipSec else 0)
                                    vm.showToast("${f.title} copied")
                                },
                                size = 38.dp,
                                tint = c.OrangeBright,
                            )
                        }
                    }
                }
            }
            if (entry.notes.isNotBlank()) {
                SectionLabel("Notes")
                GlassCard(Modifier.fillMaxWidth(), corner = 22.dp) {
                    Text(
                        entry.notes,
                        color = c.TextPrimary,
                        fontFamily = NeoSans,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                    )
                }
            }
            Text(
                "Updated " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.updatedAt)),
                color = c.TextTertiary,
                fontFamily = NeoSans,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 28.dp),
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = c.SurfaceDialog,
            title = { Text("Delete this item?", color = c.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
            text = { Text("“${entry.title}” will be permanently removed from your vault.", color = c.TextSecondary, fontFamily = NeoSans) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteEntry(entry.id)
                    vm.back()
                }) { Text("Delete", color = c.Danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = c.TextSecondary) }
            },
        )
    }
}

private data class EditField(val key: String = newId(), val title: String, val value: String, val hidden: Boolean)

@Composable
fun EntryEditScreen(vm: AppViewModel, entryId: String?, groupId: String) {
    val c = NeoTheme.colors
    val existing = remember(entryId) { vm.vault.entries.firstOrNull { it.id == entryId } }
    val group = vm.vault.groups.firstOrNull { it.id == groupId }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    val hasExistingIcon = existing?.icon?.isNotBlank() == true
    val hasExistingColor = existing?.color?.isNotBlank() == true
    var manualIcon by remember { mutableStateOf(hasExistingIcon) }
    var manualColor by remember { mutableStateOf(hasExistingColor) }
    var pickedIcon by remember {
        mutableStateOf(
            if (hasExistingIcon) normalizeGroupIconKey(existing!!.icon)
            else inferEntryIconKey(existing?.title ?: "", group?.title ?: "", group?.icon ?: "")
        )
    }
    var pickedColor by remember {
        mutableStateOf(
            if (hasExistingColor) existing!!.color
            else defaultColorKeyForIcon(pickedIcon)
        )
    }
    val autoIcon = remember(title, group?.title, group?.icon) {
        inferEntryIconKey(title, group?.title ?: "", group?.icon ?: "")
    }
    val displayIcon = if (manualIcon) pickedIcon else autoIcon
    val displayColor = if (manualColor) pickedColor else {
        if (!manualIcon && group != null && autoIcon == normalizeGroupIconKey(group.icon) && group.color.isNotBlank()) {
            group.color
        } else {
            defaultColorKeyForIcon(displayIcon)
        }
    }
    val fields = remember {
        mutableStateListOf<EditField>().also { l ->
            if (existing != null) existing.fields.forEach { l.add(EditField(title = it.title, value = it.value, hidden = it.hidden)) }
            else group?.fields?.forEach { l.add(EditField(title = it.title, value = "", hidden = it.hidden)) }
        }
    }
    var generatorFor by remember { mutableStateOf<String?>(null) }
    val shown = remember { mutableStateMapOf<String, Boolean>() }

    ScreenFrame(
        title = if (existing == null) "New item" else "Edit item",
        subtitle = group?.title,
        leading = { GroupIconBadge(displayIcon, title, colorKey = displayColor, size = 36.dp) },
        onBack = { vm.back() },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            GlassTextField(title, { title = it }, "Title")
            IconColorPicker(
                selectedIcon = displayIcon,
                onIconSelected = {
                    pickedIcon = it
                    manualIcon = true
                    if (!manualColor) pickedColor = defaultColorKeyForIcon(it)
                },
                selectedColorKey = displayColor,
                onColorSelected = {
                    pickedColor = it
                    manualColor = true
                },
                iconLabelSuffix = if (!manualIcon) "Auto" else null,
            )
            SectionLabel("Fields")
            fields.forEachIndexed { i, f ->
                GlassCard(
                    Modifier.fillMaxWidth(),
                    corner = 22.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTextField(f.title, { fields[i] = f.copy(title = it) }, "Label", Modifier.weight(1f))
                        GlassIconButton(
                            Icons.Rounded.Close,
                            "Remove field",
                            { fields.removeAt(i) },
                            tint = c.Danger,
                            size = 38.dp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val masked = f.hidden && shown[f.key] != true
                    GlassTextField(
                        value = f.value,
                        onValueChange = { fields[i] = f.copy(value = it) },
                        label = "Value",
                        password = false,
                        mono = f.hidden,
                        trailing = {
                            if (f.hidden) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(end = 6.dp),
                                ) {
                                    GlassIconButton(
                                        if (masked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        "Toggle visibility",
                                        { shown[f.key] = masked },
                                        tint = if (masked) c.TextSecondary else c.OrangeBright,
                                        size = 32.dp,
                                    )
                                    GlassIconButton(
                                        Icons.Rounded.Autorenew,
                                        "Generate",
                                        { generatorFor = f.key },
                                        size = 32.dp,
                                        tint = c.OrangeBright,
                                    )
                                }
                            }
                        },
                        maskInput = masked,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Hide this value",
                            color = c.TextSecondary,
                            fontFamily = NeoSans,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        GlassSwitch(f.hidden) { fields[i] = f.copy(hidden = it) }
                    }
                }
            }
            GhostButton("Add field", { fields.add(EditField(title = "", value = "", hidden = false)) }, icon = Icons.Rounded.Add)
            SectionLabel("Notes")
            GlassTextField(notes, { notes = it }, "Notes", singleLine = false, minLines = 3)
            Spacer(Modifier.height(6.dp))
            PrimaryButton("Save item", enabled = title.isNotBlank(), onClick = {
                val trimmedTitle = title.trim()
                val finalIcon = if (manualIcon) pickedIcon
                else inferEntryIconKey(trimmedTitle, group?.title ?: "", group?.icon ?: "")
                val finalColor = if (manualColor) pickedColor
                else if (group != null && finalIcon == normalizeGroupIconKey(group.icon) && group.color.isNotBlank()) group.color
                else defaultColorKeyForIcon(finalIcon)
                val e = Entry(
                    id = existing?.id ?: newId(),
                    groupId = existing?.groupId ?: groupId,
                    title = trimmedTitle,
                    notes = notes.trim(),
                    fields = fields.filter { it.title.isNotBlank() || it.value.isNotBlank() }
                        .map { Field(it.title.trim().ifEmpty { "Field" }, it.value, it.hidden) },
                    icon = finalIcon,
                    color = finalColor,
                )
                vm.saveEntry(e)
                vm.back()
            })
            Spacer(Modifier.height(32.dp).navigationBarsPadding())
        }
    }

    generatorFor?.let { key ->
        GeneratorDialog(vm, onDismiss = { generatorFor = null }, onUse = { pw ->
            val idx = fields.indexOfFirst { it.key == key }
            if (idx >= 0) fields[idx] = fields[idx].copy(value = pw)
            shown[key] = true
            generatorFor = null
        })
    }
}
