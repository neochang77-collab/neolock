package com.neolock.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.neolock.app.data.AutofillCandidate
import com.neolock.app.data.AutofillParser
import com.neolock.app.data.AutofillSessionCache
import com.neolock.app.data.BiometricHelper
import com.neolock.app.data.FuzzySearch
import com.neolock.app.data.ParsedAutofillFields
import com.neolock.app.data.SettingsStore
import com.neolock.app.data.Vault
import com.neolock.app.data.VaultStore
import com.neolock.app.data.WrongPasswordException
import com.neolock.app.ui.AuroraBackground
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.GroupIconBadge
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.effectiveEntryAppearance
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme
import com.neolock.app.ui.theme.NeolockTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AutofillAuthActivity : FragmentActivity() {
    companion object {
        const val EXTRA_USERNAME_IDS = "extra_username_ids"
        const val EXTRA_PASSWORD_IDS = "extra_password_ids"
        const val EXTRA_WEB_DOMAIN = "extra_web_domain"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }

    private fun readIdList(key: String): List<AutofillId> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(key, AutofillId::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<AutofillId>(key).orEmpty()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val settingsStore = SettingsStore(this)
        val settings = settingsStore.load()
        val store = VaultStore(filesDir)
        val parsed = ParsedAutofillFields(
            usernameIds = readIdList(EXTRA_USERNAME_IDS),
            passwordIds = readIdList(EXTRA_PASSWORD_IDS),
            webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN),
            packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME),
        )

        if (!store.exists() || !settings.autofillEnabled || !parsed.hasAny) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val initialVault = AutofillSessionCache.getUnlocked()

        setContent {
            NeolockTheme(lightMode = settings.lightMode) {
                AuroraBackground {
                    AutofillAuthContent(
                        activity = this@AutofillAuthActivity,
                        store = store,
                        settingsStore = settingsStore,
                        initialVault = initialVault,
                        parsed = parsed,
                        bioEnabled = settings.biometric &&
                            BiometricHelper.isAvailable(this@AutofillAuthActivity) &&
                            settingsStore.daysSincePassword() < 14,
                        onSelect = { candidate ->
                            val ds = AutofillParser.buildDataset(this@AutofillAuthActivity, parsed, candidate)
                            if (ds != null) {
                                val reply = Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, ds)
                                setResult(Activity.RESULT_OK, reply)
                            } else {
                                setResult(Activity.RESULT_CANCELED)
                            }
                            finish()
                        },
                        onCancel = {
                            setResult(Activity.RESULT_CANCELED)
                            finish()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AutofillAuthContent(
    activity: FragmentActivity,
    store: VaultStore,
    settingsStore: SettingsStore,
    initialVault: Vault?,
    parsed: ParsedAutofillFields,
    bioEnabled: Boolean,
    onSelect: (AutofillCandidate) -> Unit,
    onCancel: () -> Unit,
) {
    val c = NeoTheme.colors
    val scope = rememberCoroutineScope()
    var vault by remember { mutableStateOf(initialVault) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    fun unlockWithPassword() {
        if (busy || password.isEmpty()) return
        val pw = password.toCharArray()
        busy = true
        error = null
        scope.launch {
            try {
                val (v, k) = withContext(Dispatchers.Default) { store.open(pw) }
                k.fill(0)
                settingsStore.setPasswordUsedNow()
                AutofillSessionCache.setUnlocked(v)
                vault = v
            } catch (_: WrongPasswordException) {
                error = "Incorrect master password"
            } catch (e: Exception) {
                error = e.message ?: "Could not open vault"
            } finally {
                pw.fill('\u0000')
                busy = false
            }
        }
    }

    fun unlockWithBiometric() {
        val (iv, ct) = settingsStore.loadBio() ?: return
        val cipher = try {
            BiometricHelper.decryptCipher(iv)
        } catch (_: Exception) {
            error = "Biometric unlock unavailable. Use your master password."
            return
        }
        BiometricHelper.prompt(
            activity = activity,
            title = "Unlock Neolock",
            subtitle = "Choose a login to autofill",
            cipher = cipher,
            onSuccess = { unlockedCipher ->
                busy = true
                error = null
                scope.launch {
                    try {
                        val raw = unlockedCipher.doFinal(ct)
                        val v = withContext(Dispatchers.Default) { store.openWithKey(raw) }
                        raw.fill(0)
                        AutofillSessionCache.setUnlocked(v)
                        vault = v
                    } catch (_: Exception) {
                        error = "Biometric unlock failed. Use your master password."
                    } finally {
                        busy = false
                    }
                }
            },
            onError = { error = it },
        )
    }

    val currentVault = vault
    if (currentVault == null) {
        ScreenFrame("Autofill", onCancel) {
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    "Unlock your vault to fill credentials",
                    color = c.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 14.sp,
                )
                GlassTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = "Master password",
                    password = true,
                    imeAction = ImeAction.Done,
                    onDone = { unlockWithPassword() },
                    isError = error != null,
                )
                error?.let {
                    Text(it, color = c.Danger, fontFamily = NeoSans, fontSize = 13.sp)
                }
                PrimaryButton(
                    text = "Unlock",
                    enabled = password.isNotEmpty(),
                    loading = busy,
                    onClick = { unlockWithPassword() },
                )
                if (bioEnabled) {
                    GhostButton(
                        text = "Use biometrics",
                        onClick = { unlockWithBiometric() },
                        icon = Icons.Rounded.Fingerprint,
                    )
                }
            }
        }
    } else {
        val groups = remember(currentVault.groups) { currentVault.groups.associateBy { it.id } }
        val candidates = remember(currentVault, query, parsed) {
            val base = if (query.isBlank()) {
                AutofillParser.buildCandidates(currentVault, parsed)
            } else {
                val hits = FuzzySearch.search(query, currentVault.entries, groups).map { it.entry }
                hits.mapNotNull { entry ->
                    val username = entry.fields.firstOrNull { f ->
                        val t = f.title.lowercase()
                        (t.contains("user") || t.contains("email") || t.contains("address") || t.contains("login")) && f.value.isNotBlank()
                    }?.value.orEmpty()
                    val pw = entry.fields.firstOrNull { f ->
                        val t = f.title.lowercase()
                        (t.contains("pass") || t.contains("pin") || t.contains("secret")) && f.value.isNotBlank()
                    }?.value.orEmpty()
                    val web = entry.fields.firstOrNull { f ->
                        val t = f.title.lowercase()
                        (t.contains("web") || t.contains("url") || t.contains("site")) && f.value.isNotBlank()
                    }?.value.orEmpty()
                    if (username.isBlank() && pw.isBlank()) null else AutofillCandidate(entry, username, pw, web)
                }
            }
            base
        }

        ScreenFrame("Choose login", onCancel) {
            Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
                GlassTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Search logins…",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    imeAction = ImeAction.Search,
                    trailing = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = c.OrangeBright,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                    },
                )
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (candidates.isEmpty()) item {
                        Text(
                            "No logins with username or password found.",
                            color = c.TextSecondary,
                            fontFamily = NeoSans,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    items(candidates, key = { it.entry.id }) { cand ->
                        val e = cand.entry
                        val g = groups[e.groupId]
                        val (entryIcon, entryColor) = effectiveEntryAppearance(
                            entryIcon = e.icon,
                            entryTitle = e.title,
                            entryColor = e.color,
                            groupIcon = g?.icon ?: "",
                            groupTitle = g?.title ?: "",
                            groupColor = g?.color ?: "",
                        )
                        GlassCard(
                            Modifier.fillMaxWidth(),
                            corner = 20.dp,
                            onClick = { onSelect(cand) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                GroupIconBadge(entryIcon, e.title, colorKey = entryColor, size = 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        e.title.ifBlank { "Untitled" },
                                        color = c.TextPrimary,
                                        fontFamily = NeoSans,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sub = cand.username.ifBlank { g?.title.orEmpty() }
                                    if (sub.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            sub,
                                            color = c.TextSecondary,
                                            fontFamily = NeoSans,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
}
