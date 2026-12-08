package com.neolock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.Clip
import com.neolock.app.data.Entry
import com.neolock.app.data.Field
import com.neolock.app.data.newId
import com.neolock.app.ui.EmojiBadge
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.theme.NeoColors
import java.text.DateFormat
import java.util.Date

@Composable
fun EntryScreen(vm: AppViewModel, entryId: String) {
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

    ScreenFrame(
        title = entry.title.ifBlank { "Untitled" },
        onBack = { vm.back() },
        actions = {
            GlassIconButton(Icons.Rounded.Edit, "Edit", { vm.navigate(Route.EntryEdit(entry.id, entry.groupId)) })
            GlassIconButton(Icons.Rounded.Delete, "Delete", { confirmDelete = true }, tint = NeoColors.Danger)
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (group != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                    EmojiBadge(group.icon, 32.dp)
                    Text(group.title, color = NeoColors.TextSecondary)
                }
            }
            fields.forEach { (idx, f) ->
                val show = !f.hidden || revealed[idx] == true
                GlassCard(
                    Modifier.fillMaxWidth(),
                    onClick = {
                        if (f.value.isNotEmpty()) {
                            Clip.copy(context, f.title, f.value, if (f.hidden) vm.settings.clipSec else 0)
                            vm.showToast(
                                if (f.hidden && vm.settings.clipSec > 0) "${f.title} copied · clears in ${vm.settings.clipSec}s"
                                else "${f.title} copied"
                            )
                        }
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(f.title.uppercase(), color = NeoColors.TextTertiary, fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                when {
                                    f.value.isEmpty() -> "—"
                                    show -> f.value
                                    else -> "••••••••••"
                                },
                                color = if (f.value.isEmpty()) NeoColors.TextTertiary else NeoColors.TextPrimary,
                                fontSize = 17.sp,
                                fontFamily = if (f.hidden) FontFamily.Monospace else FontFamily.Default,
                            )
                        }
                        if (f.hidden && f.value.isNotEmpty()) {
                            GlassIconButton(
                                if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                if (show) "Hide" else "Reveal",
                                { revealed[idx] = !show },
                                size = 38.dp,
                            )
                        }
                        if (f.value.isNotEmpty()) {
                            GlassIconButton(Icons.Rounded.ContentCopy, "Copy ${f.title}", {
                                Clip.copy(context, f.title, f.value, if (f.hidden) vm.settings.clipSec else 0)
                                vm.showToast("${f.title} copied")
                            }, size = 38.dp, tint = NeoColors.Cyan)
                        }
                    }
                }
            }
            if (entry.notes.isNotBlank()) {
                SectionLabel("Notes")
                GlassCard(Modifier.fillMaxWidth()) { Text(entry.notes, color = NeoColors.TextPrimary) }
            }
            Text(
                "Updated " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.updatedAt)),
                color = NeoColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 24.dp),
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = NeoColors.Surface,
            title = { Text("Delete this item?", color = NeoColors.TextPrimary) },
            text = { Text("“${entry.title}” will be permanently removed from your vault.", color = NeoColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteEntry(entry.id)
                    vm.back()
                }) { Text("Delete", color = NeoColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = NeoColors.TextSecondary) } },
        )
    }
}

private data class EditField(val key: String = newId(), val title: String, val value: String, val hidden: Boolean)

@Composable
fun EntryEditScreen(vm: AppViewModel, entryId: String?, groupId: String) {
    val existing = remember(entryId) { vm.vault.entries.firstOrNull { it.id == entryId } }
    val group = vm.vault.groups.firstOrNull { it.id == groupId }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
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
        onBack = { vm.back() },
    ) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (group != null) Text("in ${group.icon} ${group.title}", color = NeoColors.TextSecondary,
                modifier = Modifier.padding(start = 4.dp))
            GlassTextField(title, { title = it }, "Title")
            SectionLabel("Fields")
            fields.forEachIndexed { i, f ->
                GlassCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTextField(f.title, { fields[i] = f.copy(title = it) }, "Label", Modifier.weight(1f))
                        GlassIconButton(Icons.Rounded.Close, "Remove field", { fields.removeAt(i) },
                            tint = NeoColors.Danger, size = 38.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    val masked = f.hidden && shown[f.key] != true
                    GlassTextField(
                        value = f.value,
                        onValueChange = { fields[i] = f.copy(value = it) },
                        label = "Value",
                        password = false,
                        mono = f.hidden,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (f.hidden) {
                                    GlassIconButton(
                                        if (masked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        "Toggle visibility", { shown[f.key] = masked }, size = 34.dp,
                                    )
                                    Spacer(Modifier.padding(end = 4.dp))
                                    GlassIconButton(Icons.Rounded.Autorenew, "Generate", { generatorFor = f.key },
                                        size = 34.dp, tint = NeoColors.Cyan)
                                    Spacer(Modifier.padding(end = 6.dp))
                                }
                            }
                        },
                        maskInput = masked,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Hide this value", color = NeoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        com.neolock.app.ui.GlassSwitch(f.hidden) { fields[i] = f.copy(hidden = it) }
                    }
                }
            }
            GhostButton("Add field", { fields.add(EditField(title = "", value = "", hidden = false)) }, icon = Icons.Rounded.Add)
            SectionLabel("Notes")
            GlassTextField(notes, { notes = it }, "Notes", singleLine = false, minLines = 3)
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Save item", enabled = title.isNotBlank(), onClick = {
                val e = Entry(
                    id = existing?.id ?: newId(),
                    groupId = existing?.groupId ?: groupId,
                    title = title.trim(),
                    notes = notes.trim(),
                    fields = fields.filter { it.title.isNotBlank() || it.value.isNotBlank() }
                        .map { Field(it.title.trim().ifEmpty { "Field" }, it.value, it.hidden) },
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
