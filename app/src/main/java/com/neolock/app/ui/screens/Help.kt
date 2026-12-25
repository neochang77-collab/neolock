package com.neolock.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.AppViewModel
import com.neolock.app.ui.BrandWordmark
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.NeoLogo
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.StatusDotLabel
import com.neolock.app.ui.theme.NeoColors
import com.neolock.app.ui.theme.NeoSans

private val FAQ = listOf(
    "How is my data protected?" to
        "Everything lives in one file on this device. Your master password is stretched with PBKDF2‑HMAC‑SHA256 (600,000 rounds) into a 256‑bit key, " +
        "and the vault is sealed with AES‑256‑GCM, which also detects tampering. Neolock uses the internet only for optional Google Drive backup, so nothing leaves the device unless you turn that on or export it.",
    "I forgot my master password" to
        "It cannot be recovered — there is no backdoor and no server. If you have an encrypted backup you can restore it with the password it was made with. " +
        "Otherwise the only option is to reset the vault.",
    "What are groups?" to
        "A group is a category (Logins, Credit Cards, Wi‑Fi…) with a template of fields. New items start with those fields, and you can still add, rename or remove fields per item. " +
        "Fields marked hidden are masked until you tap the eye icon.",
    "How do backups work?" to
        "Settings → Export encrypted backup saves a .nlk file that is protected by the same master password. Keep copies in cloud storage or on a PC — they are useless without your password. " +
        "Restore replaces the current vault.",
    "Moving from another manager or from Wallet" to
        "Export your data as XML from Wallet and use Settings → Import XML. Groups, field templates, hidden flags and items are restored into their matching fields; existing groups are merged and duplicates skipped. Delete the XML afterwards, it is not encrypted.",
    "Copy, clipboard & auto‑lock" to
        "Tap any field to copy it. Hidden values are marked sensitive and wiped from the clipboard after the delay you choose. " +
        "Neolock locks after the idle time set in Settings, and always wipes its in‑memory key when it locks.",
    "Biometric unlock" to
        "When enabled, your vault key is wrapped by a hardware‑backed Android Keystore key that needs a fingerprint/face scan. If you enrol new biometrics Android invalidates it and you simply use the master password again.",
)

@Composable
fun HelpScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val version = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0" } catch (e: Exception) { "1.0" }
    }
    ScreenFrame("Help & about", { vm.back() }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    NeoLogo(96.dp, sweep = 240f)
                    Spacer(Modifier.height(10.dp))
                    BrandWordmark(fontSize = 26.sp)
                    Spacer(Modifier.height(4.dp))
                    StatusDotLabel("Version $version", dotColor = NeoColors.Mint)
                    Text(
                        "An offline-first password vault. No ads or analytics. Network is used only for Google Drive backup.",
                        color = NeoColors.TextSecondary,
                        fontFamily = NeoSans,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        "Created by: Nilesh Chaudhari",
                        color = NeoColors.TextTertiary,
                        fontFamily = NeoSans,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            SectionLabel("Frequently asked")
            FAQ.forEach { (q, a) ->
                var open by remember { mutableStateOf(false) }
                GlassCard(
                    Modifier.fillMaxWidth().animateContentSize(),
                    corner = 22.dp,
                    onClick = { open = !open },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            q,
                            color = NeoColors.TextPrimary,
                            fontFamily = NeoSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (open) Icons.Rounded.Close else Icons.Rounded.Add,
                            null,
                            tint = NeoColors.OrangeBright,
                        )
                    }
                    if (open) {
                        Text(
                            a,
                            color = NeoColors.TextSecondary,
                            fontFamily = NeoSans,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
