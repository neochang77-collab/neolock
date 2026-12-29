package com.neolock.app.data

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.CancellationSignal
import android.provider.Settings as AndroidSettings
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.neolock.app.AutofillAuthActivity
import com.neolock.app.R

/**
 * In-memory cache of the unlocked vault for the Autofill service.
 * Cleared immediately whenever the vault locks or Autofill is turned off.
 */
object AutofillSessionCache {
    @Volatile
    private var vault: Vault? = null

    fun setUnlocked(v: Vault) {
        vault = v
    }

    fun getUnlocked(): Vault? = vault

    fun clear() {
        vault = null
    }
}

object AutofillHelper {
    fun isSystemServiceEnabled(context: Context): Boolean {
        val afm = context.getSystemService(AutofillManager::class.java) ?: return false
        return try {
            afm.hasEnabledAutofillServices()
        } catch (_: Exception) {
            false
        }
    }

    fun isSupported(context: Context): Boolean {
        val afm = context.getSystemService(AutofillManager::class.java) ?: return false
        return try {
            afm.isAutofillSupported
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemAutofillSettings(context: Context) {
        try {
            val intent = Intent(AndroidSettings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (_: Exception) {
                // ignore if system has no settings screen
            }
        }
    }

    fun disableSystemAutofill(context: Context) {
        try {
            context.getSystemService(AutofillManager::class.java)?.disableAutofillServices()
        } catch (_: Exception) {
            // ignore
        }
    }
}

data class ParsedAutofillFields(
    val usernameIds: List<AutofillId>,
    val passwordIds: List<AutofillId>,
    val webDomain: String?,
    val packageName: String?,
) {
    val hasAny: Boolean get() = usernameIds.isNotEmpty() || passwordIds.isNotEmpty()
    val allIds: List<AutofillId> get() = (usernameIds + passwordIds).distinct()
}

data class AutofillCandidate(
    val entry: Entry,
    val username: String,
    val password: String,
    val website: String,
)

object AutofillParser {
    fun parse(structure: AssistStructure): ParsedAutofillFields {
        val usernameIds = mutableListOf<AutofillId>()
        val passwordIds = mutableListOf<AutofillId>()
        var webDomain: String? = null
        val pkgName = structure.activityComponent?.packageName

        for (i in 0 until structure.windowNodeCount) {
            val root = structure.getWindowNodeAt(i).rootViewNode ?: continue
            traverse(root, usernameIds, passwordIds) { d ->
                if (webDomain.isNullOrBlank() && d.isNotBlank()) webDomain = d
            }
        }
        return ParsedAutofillFields(usernameIds, passwordIds, webDomain, pkgName)
    }

    private fun traverse(
        node: AssistStructure.ViewNode,
        usernameIds: MutableList<AutofillId>,
        passwordIds: MutableList<AutofillId>,
        onDomain: (String) -> Unit,
    ) {
        node.webDomain?.takeIf { it.isNotBlank() }?.let(onDomain)

        val id = node.autofillId
        if (id != null && node.autofillType == View.AUTOFILL_TYPE_TEXT) {
            val hints = node.autofillHints?.map { it.lowercase() }.orEmpty()
            val hintText = node.hint?.lowercase().orEmpty()
            val idEntry = node.idEntry?.lowercase().orEmpty()
            val inputType = node.inputType
            val variation = inputType and InputType.TYPE_MASK_VARIATION

            val isPassword = hints.any { "password" in it } ||
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD ||
                "password" in hintText || "passcode" in hintText ||
                "password" in idEntry || "passwd" in idEntry

            val isUsername = !isPassword && (
                hints.any { "username" in it || "email" in it || "phone" in it } ||
                    variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                    "email" in hintText || "user" in hintText || "login" in hintText ||
                    "email" in idEntry || "user" in idEntry || "login" in idEntry
                )

            when {
                isPassword -> passwordIds.add(id)
                isUsername -> usernameIds.add(id)
            }
        }

        for (i in 0 until node.childCount) {
            node.getChildAt(i)?.let { traverse(it, usernameIds, passwordIds, onDomain) }
        }
    }

    fun buildCandidates(vault: Vault, parsed: ParsedAutofillFields): List<AutofillCandidate> {
        val groups = vault.groups.associateBy { it.id }
        val query = extractQuery(parsed)

        val matchedEntries: List<Entry> = if (query.isNotBlank()) {
            val fuzzy = FuzzySearch.search(query, vault.entries, groups).map { it.entry }
            if (fuzzy.isNotEmpty()) fuzzy else vault.entries
        } else {
            vault.entries
        }

        return matchedEntries.mapNotNull { entry ->
            val username = findFieldValue(entry, listOf("username", "user", "email", "address", "login", "account", "id"))
            val password = findFieldValue(entry, listOf("password", "pass", "pin", "online password", "secret", "passcode"))
            val website = findFieldValue(entry, listOf("website", "url", "web", "domain", "site"))
            if (username.isBlank() && password.isBlank()) null
            else AutofillCandidate(entry, username, password, website)
        }.take(6)
    }

    private fun extractQuery(parsed: ParsedAutofillFields): String {
        val domain = parsed.webDomain?.trim()?.lowercase().orEmpty()
        if (domain.isNotBlank()) {
            val clean = domain.removePrefix("www.").substringBefore(".")
            if (clean.length >= 2) return clean
        }
        val pkg = parsed.packageName?.trim()?.lowercase().orEmpty()
        if (pkg.isNotBlank()) {
            val parts = pkg.split(".").filter { it !in setOf("com", "org", "net", "io", "in", "co", "app", "android", "mobile", "client") }
            val best = parts.lastOrNull { it.length >= 2 }
            if (best != null) return best
        }
        return ""
    }

    private fun findFieldValue(entry: Entry, keywords: List<String>): String {
        for (kw in keywords) {
            val hit = entry.fields.firstOrNull { it.title.lowercase().contains(kw) && it.value.isNotBlank() }
            if (hit != null) return hit.value
        }
        return ""
    }

    fun buildDataset(
        context: Context,
        parsed: ParsedAutofillFields,
        candidate: AutofillCandidate,
    ): Dataset? {
        val presentation = RemoteViews(context.packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, candidate.entry.title.ifBlank { "Neolock login" })
            val sub = candidate.username.ifBlank { candidate.website.ifBlank { "Tap to autofill" } }
            setTextViewText(R.id.autofill_subtitle, sub)
        }
        val builder = Dataset.Builder(presentation)
        var setAny = false
        if (candidate.username.isNotBlank()) {
            for (id in parsed.usernameIds) {
                builder.setValue(id, AutofillValue.forText(candidate.username))
                setAny = true
            }
        }
        if (candidate.password.isNotBlank()) {
            for (id in parsed.passwordIds) {
                builder.setValue(id, AutofillValue.forText(candidate.password))
                setAny = true
            }
        }
        // If only a password field was detected and we have no password, don't emit empty dataset.
        if (!setAny) return null
        return builder.build()
    }
}

class NeolockAutofillService : AutofillService() {
    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback,
    ) {
        val settings = SettingsStore(this).load()
        if (!settings.autofillEnabled || !VaultStore(filesDir).exists()) {
            callback.onSuccess(null)
            return
        }

        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess(null)
            return
        }

        val parsed = AutofillParser.parse(structure)
        if (!parsed.hasAny) {
            callback.onSuccess(null)
            return
        }

        val unlockedVault = AutofillSessionCache.getUnlocked()
        if (unlockedVault != null) {
            val candidates = AutofillParser.buildCandidates(unlockedVault, parsed)
            val responseBuilder = FillResponse.Builder()
            var added = 0
            for (c in candidates) {
                val ds = AutofillParser.buildDataset(this, parsed, c)
                if (ds != null) {
                    responseBuilder.addDataset(ds)
                    added++
                }
            }
            // Always offer an option to open Neolock if no datasets were matched directly.
            if (added > 0) {
                callback.onSuccess(responseBuilder.build())
                return
            }
        }

        // Vault is locked (or no unlocked snapshot): ask user to unlock Neolock via AutofillAuthActivity.
        val authPresentation = RemoteViews(packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, "Unlock Neolock")
            setTextViewText(R.id.autofill_subtitle, "Tap to view saved login suggestions")
        }
        val authIntent = Intent(this, AutofillAuthActivity::class.java).apply {
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_USERNAME_IDS, ArrayList(parsed.usernameIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_PASSWORD_IDS, ArrayList(parsed.passwordIds))
            putExtra(AutofillAuthActivity.EXTRA_WEB_DOMAIN, parsed.webDomain)
            putExtra(AutofillAuthActivity.EXTRA_PACKAGE_NAME, parsed.packageName)
        }
        val pi = PendingIntent.getActivity(
            this,
            request.id,
            authIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val response = FillResponse.Builder()
            .setAuthentication(parsed.allIds.toTypedArray(), pi.intentSender, authPresentation)
            .build()
        callback.onSuccess(response)
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        callback.onSuccess()
    }
}
