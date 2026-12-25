package com.neolock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.neolock.app.AppViewModel
import com.neolock.app.data.Clip
import com.neolock.app.data.GenOptions
import com.neolock.app.data.PasswordGenerator
import com.neolock.app.data.Strength
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassSwitch
import com.neolock.app.ui.ObsidianSlider
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.StrengthMeter
import com.neolock.app.ui.theme.CardBevelStroke
import com.neolock.app.ui.theme.NeoColors
import com.neolock.app.ui.theme.NeoMono
import com.neolock.app.ui.theme.NeoSans
import kotlin.math.roundToInt

@Composable
fun GeneratorPanel(vm: AppViewModel, useLabel: String?, onUse: ((String) -> Unit)?) {
    val context = LocalContext.current
    var length by remember { mutableIntStateOf(20) }
    var lower by remember { mutableStateOf(true) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var avoid by remember { mutableStateOf(true) }
    var nonce by remember { mutableIntStateOf(0) }
    var pw by remember { mutableStateOf("") }

    LaunchedEffect(length, lower, upper, digits, symbols, avoid, nonce) {
        pw = PasswordGenerator.generate(GenOptions(length, lower, upper, digits, symbols, avoid))
    }

    val colored = buildAnnotatedString {
        pw.forEach { c ->
            val col = when {
                c.isDigit() -> NeoColors.OrangeBright
                c.isLetter() -> NeoColors.TextPrimary
                else -> NeoColors.Mint
            }
            withStyle(SpanStyle(color = col)) { append(c) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Text(
                colored,
                fontFamily = NeoMono,
                fontSize = 21.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 30.sp,
                letterSpacing = 0.4.sp,
            )
            Spacer(Modifier.height(16.dp))
            StrengthMeter(Strength.level(pw), Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("New", { nonce++ }, Modifier.weight(1f), icon = Icons.Rounded.Autorenew)
            GhostButton(
                "Copy",
                {
                    Clip.copy(context, "Neolock password", pw, vm.settings.clipSec)
                    vm.showToast("Copied")
                },
                Modifier.weight(1f),
                icon = Icons.Rounded.ContentCopy,
                color = NeoColors.OrangeBright,
            )
        }
        GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Length",
                    color = NeoColors.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NeoColors.OrangeSoft)
                        .border(1.dp, NeoColors.Orange.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        "$length",
                        color = NeoColors.OrangeBright,
                        fontFamily = NeoSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            ObsidianSlider(
                value = length.toFloat(),
                onValueChange = { length = it.roundToInt() },
                valueRange = 6f..64f,
            )
            Spacer(Modifier.height(8.dp))
            ToggleLine("Lowercase  a–z", lower) { lower = it }
            ToggleLine("Uppercase  A–Z", upper) { upper = it }
            ToggleLine("Digits  0–9", digits) { digits = it }
            ToggleLine("Symbols  !@#$", symbols) { symbols = it }
            ToggleLine("Avoid look‑alikes  O 0 l 1", avoid) { avoid = it }
        }
        if (onUse != null && useLabel != null) {
            PrimaryButton(useLabel, { onUse(pw) }, icon = Icons.Rounded.Check)
        }
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = NeoColors.TextPrimary,
            fontFamily = NeoSans,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        GlassSwitch(checked, onChange)
    }
}

@Composable
fun GeneratorScreen(vm: AppViewModel) {
    ScreenFrame("Password generator", { vm.back() }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
        ) {
            GeneratorPanel(vm, null, null)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun GeneratorDialog(vm: AppViewModel, onDismiss: () -> Unit, onUse: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(26.dp)
        Column(
            Modifier
                .clip(shape)
                .background(NeoColors.SurfaceDialog)
                .border(1.dp, CardBevelStroke, shape)
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                "Generate password",
                color = NeoColors.TextPrimary,
                fontFamily = NeoSans,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.padding(bottom = 14.dp),
            )
            GeneratorPanel(vm, "Use this password", onUse)
        }
    }
}
