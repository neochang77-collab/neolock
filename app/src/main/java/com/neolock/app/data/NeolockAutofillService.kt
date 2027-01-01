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

    @Volatile
    private var expiresAt = 0L

    fun setUnlocked(v: Vault) {
        vault = v
        expiresAt = android.os.SystemClock.elapsedRealtime() + 60_000L
    }

    fun getUnlocked(): Vault? {
        if (android.os.SystemClock.elapsedRealtime() > expiresAt) vault = null
        return vault
    }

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

enum class AutofillCategory {
    EMAIL,
    BANK,
    CARD,
    PHONE,
    LOGIN,
    GENERAL;

    fun screenTitle(): String = when (this) {
        EMAIL -> "Choose email"
        BANK -> "Choose bank account"
        CARD -> "Choose card"
        PHONE -> "Choose phone"
        LOGIN -> "Choose login"
        GENERAL -> "Choose item"
    }

    fun unlockSubtitle(): String = when (this) {
        EMAIL -> "Tap to view saved email IDs"
        BANK -> "Tap to view saved bank accounts"
        CARD -> "Tap to view saved cards"
        PHONE -> "Tap to view saved phone numbers"
        LOGIN -> "Tap to view saved login suggestions"
        GENERAL -> "Tap to view saved vault suggestions"
    }

    companion object {
        fun fromName(raw: String?): AutofillCategory =
            entries.firstOrNull { it.name == raw } ?: LOGIN
    }
}

data class ParsedAutofillFields(
    val emailIds: List<AutofillId> = emptyList(),
    val usernameIds: List<AutofillId> = emptyList(),
    val passwordIds: List<AutofillId> = emptyList(),
    val cardIds: List<AutofillId> = emptyList(),
    val bankIds: List<AutofillId> = emptyList(),
    val phoneIds: List<AutofillId> = emptyList(),
    val generalIds: List<AutofillId> = emptyList(),
    val webDomain: String? = null,
    val packageName: String? = null,
    val category: AutofillCategory = AutofillCategory.LOGIN,
    val cvvIds: List<AutofillId> = emptyList(),
    val expiryIds: List<AutofillId> = emptyList(),
    val holderIds: List<AutofillId> = emptyList(),
    val ifscIds: List<AutofillId> = emptyList(),
) {
    val allIds: List<AutofillId>
        get() = (emailIds + usernameIds + passwordIds + cardIds + bankIds + phoneIds + generalIds).distinct()

    val hasAny: Boolean get() = allIds.isNotEmpty()
}

data class AutofillCandidate(
    val entry: Entry,
    val primaryValue: String,
    val password: String,
    val subtitle: String,
    val category: AutofillCategory,
)

object AutofillParser {
    private val BROWSER_KEYWORDS = setOf(
        "chrome", "chromium", "firefox", "mozilla", "brave", "opera", "edge",
        "emmx", "sbrowser", "samsunginternet", "duckduckgo", "vivaldi", "kiwi",
        "yandex", "ucbrowser", "phoenix", "webview", "browser",
    )

    private val BANK_APP_KEYWORDS = listOf(
        "bank", "hdfc", "icici", "sbi", "axis", "kotak", "pnb", "bob", "canara",
        "unionbank", "idfc", "indusind", "yesbank", "federal", "rbl", "citi",
        "hsbc", "chase", "barclays", "wellsfargo", "bofa", "netbanking", "paytm",
        "phonepe", "gpay", "bhim", "upi", "revolut", "wise", "monzo", "n26",
    )

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun parse(structure: AssistStructure): ParsedAutofillFields {
        val emailIds = mutableListOf<AutofillId>()
        val usernameIds = mutableListOf<AutofillId>()
        val passwordIds = mutableListOf<AutofillId>()
        val cardIds = mutableListOf<AutofillId>()
        val bankIds = mutableListOf<AutofillId>()
        val phoneIds = mutableListOf<AutofillId>()
        val fallbackFocusedIds = mutableListOf<AutofillId>()

        val cvvIds = mutableListOf<AutofillId>()
        val expiryIds = mutableListOf<AutofillId>()
        val holderIds = mutableListOf<AutofillId>()
        val ifscIds = mutableListOf<AutofillId>()

        var webDomain: String? = null
        val pkgName = structure.activityComponent?.packageName
        var focusedCategory: AutofillCategory? = null

        for (i in 0 until structure.windowNodeCount) {
            val root = structure.getWindowNodeAt(i).rootViewNode ?: continue
            traverse(
                node = root,
                emailIds = emailIds,
                usernameIds = usernameIds,
                passwordIds = passwordIds,
                cardIds = cardIds,
                bankIds = bankIds,
                phoneIds = phoneIds,
                fallbackFocusedIds = fallbackFocusedIds,
                special = listOf(cvvIds, expiryIds, holderIds, ifscIds),
                onDomain = { d -> if (webDomain.isNullOrBlank() && d.isNotBlank()) webDomain = d },
                onFocusedCategory = { cat -> if (focusedCategory == null) focusedCategory = cat },
            )
        }

        // Email, username or phone boxes count only on a sign-in screen.
        // Sign-in web views (Google "Add account") often expose only the input, with no heading.
        val screen = structure.activityComponent?.flattenToShortString()?.lowercase().orEmpty()
        val host = webDomain.orEmpty().lowercase()
        val signIn = passwordIds.isNotEmpty() ||
            containsAny(screen, "minutemaid", "login", "signin", "addaccount") ||
            listOf("accounts.", "login.", "signin.", "auth.").any { host.startsWith(it) } || (0 until structure.windowNodeCount).any {
            looksLikeSignIn(structure.getWindowNodeAt(it).rootViewNode)
        }
        if (!signIn) {
            emailIds.clear()
            usernameIds.clear()
            phoneIds.clear()
        }

        val siteOrAppText = ((webDomain ?: "") + " " + (pkgName ?: "")).lowercase()
        val words = siteOrAppText.split('.', ' ', '-', '_')
        val isBankContext = BANK_APP_KEYWORDS.any { k ->
            words.any { it == k || (k.length >= 4 && k in it) || (k == "sbi" && it.startsWith(k)) }
        }

        // Determine the best overall category for this fill request.
        val category = when {
            focusedCategory == AutofillCategory.EMAIL && passwordIds.isEmpty() -> AutofillCategory.EMAIL
            focusedCategory == AutofillCategory.CARD -> AutofillCategory.CARD
            focusedCategory == AutofillCategory.BANK -> AutofillCategory.BANK
            focusedCategory == AutofillCategory.PHONE && passwordIds.isEmpty() -> AutofillCategory.PHONE
            focusedCategory != null ->
                if (isBankContext) AutofillCategory.BANK else AutofillCategory.LOGIN
            // When focus wasn't reported explicitly, infer from detected fields.
            cardIds.isNotEmpty() -> AutofillCategory.CARD
            bankIds.isNotEmpty() -> AutofillCategory.BANK
            emailIds.isNotEmpty() && passwordIds.isEmpty() -> AutofillCategory.EMAIL
            phoneIds.isNotEmpty() && passwordIds.isEmpty() -> AutofillCategory.PHONE
            passwordIds.isNotEmpty() ->
                if (isBankContext) AutofillCategory.BANK else AutofillCategory.LOGIN
            emailIds.isNotEmpty() -> AutofillCategory.EMAIL
            usernameIds.isNotEmpty() ->
                if (isBankContext) AutofillCategory.BANK else AutofillCategory.LOGIN
            fallbackFocusedIds.isNotEmpty() ->
                if (isBankContext) AutofillCategory.BANK else AutofillCategory.GENERAL
            else -> AutofillCategory.GENERAL
        }

        val generalIds = if (
            emailIds.isEmpty() && usernameIds.isEmpty() && passwordIds.isEmpty() &&
            cardIds.isEmpty() && bankIds.isEmpty() && phoneIds.isEmpty()
        ) {
            fallbackFocusedIds.distinct()
        } else {
            emptyList()
        }

        return ParsedAutofillFields(
            emailIds = emailIds.distinct(),
            usernameIds = usernameIds.distinct(),
            passwordIds = passwordIds.distinct(),
            cardIds = cardIds.distinct(),
            bankIds = bankIds.distinct(),
            phoneIds = phoneIds.distinct(),
            generalIds = generalIds,
            webDomain = webDomain,
            packageName = pkgName,
            category = category,
            cvvIds = cvvIds.distinct(),
            expiryIds = expiryIds.distinct(),
            holderIds = holderIds.distinct(),
            ifscIds = ifscIds.distinct(),
        )
    }

    private fun looksLikeSignIn(node: AssistStructure.ViewNode): Boolean {
        val text = listOfNotNull(node.text?.toString(), node.hint, node.idEntry,
            node.contentDescription?.toString(), node.autofillHints?.joinToString(" "),
            node.htmlInfo?.attributes?.joinToString(" ") { it.second.orEmpty() })
            .joinToString(" ").lowercase()
        if (containsAny(text, "sign in", "sign-in", "signin", "log in", "log-in", "login", "password", "username", "identifier")) return true
        return (0 until node.childCount).any { looksLikeSignIn(node.getChildAt(it)) }
    }

    private fun traverse(
        node: AssistStructure.ViewNode,
        emailIds: MutableList<AutofillId>,
        usernameIds: MutableList<AutofillId>,
        passwordIds: MutableList<AutofillId>,
        cardIds: MutableList<AutofillId>,
        bankIds: MutableList<AutofillId>,
        phoneIds: MutableList<AutofillId>,
        fallbackFocusedIds: MutableList<AutofillId>,
        special: List<MutableList<AutofillId>>,
        onDomain: (String) -> Unit,
        onFocusedCategory: (AutofillCategory) -> Unit,
    ) {
        node.webDomain?.takeIf { it.isNotBlank() }?.let(onDomain)

        val id = node.autofillId
        val htmlTag = node.htmlInfo?.tag?.lowercase().orEmpty()
        val htmlAttrs = node.htmlInfo?.attributes?.associate {
            (it.first?.lowercase().orEmpty()) to (it.second?.lowercase().orEmpty())
        }.orEmpty()
        val htmlType = htmlAttrs["type"].orEmpty()
        val htmlAutocomplete = htmlAttrs["autocomplete"].orEmpty()
        val isEditableText = node.autofillType == View.AUTOFILL_TYPE_TEXT &&
            (htmlTag.isEmpty() || htmlTag == "input" || htmlTag == "textarea") &&
            htmlType !in setOf("hidden", "submit", "button", "checkbox", "radio", "file", "image", "reset")

        val searchText = listOfNotNull(node.hint, node.idEntry, node.contentDescription?.toString(),
            htmlType, htmlAttrs["name"], htmlAttrs["placeholder"], htmlAttrs["aria-label"])
            .joinToString(" ").lowercase()
        val isSearch = containsAny(searchText, "search", "query", "url_bar", "urlbar")

        if (id != null && isEditableText && !isSearch) {
            val hints = node.autofillHints?.map { it.lowercase() }.orEmpty()
            val signal = buildString {
                hints.forEach { append(it).append(' ') }
                node.hint?.let { append(it.lowercase()).append(' ') }
                node.idEntry?.let { append(it.lowercase()).append(' ') }
                node.contentDescription?.let { append(it.toString().lowercase()).append(' ') }
                htmlAttrs["name"]?.let { append(it).append(' ') }
                htmlAttrs["id"]?.let { append(it).append(' ') }
                htmlAttrs["placeholder"]?.let { append(it).append(' ') }
                htmlAttrs["aria-label"]?.let { append(it).append(' ') }
                htmlAttrs["title"]?.let { append(it).append(' ') }
                append(htmlAutocomplete).append(' ')
                append(htmlType)
            }

            val inputType = node.inputType
            val inputClass = inputType and InputType.TYPE_MASK_CLASS
            val variation = inputType and InputType.TYPE_MASK_VARIATION

            val compact = signal.replace(Regex("[\\s_-]"), "")
            val isCvv = containsAny(compact, "cvv", "cvc", "cccsc", "creditcardsecuritycode", "cardsecuritycode")
            val isExpiry = containsAny(compact, "ccexp", "cardexpir", "expirydate", "expirationdate", "validthru")
            val isHolder = containsAny(compact, "cardholder", "nameoncard", "ccname")
            val isIfsc = "ifsc" in compact
            val isCardPart = isCvv || isExpiry || isHolder || containsAny(compact, "cardnumber", "ccnumber")
            listOf(isCvv, isExpiry, isHolder, isIfsc).forEachIndexed { i, match -> if (match) special[i].add(id) }

            val isPassword = !isCardPart && (hints.any { "password" in it } ||
                htmlType == "password" ||
                "password" in htmlAutocomplete ||
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD ||
                containsAny(signal, "password", "passwd", "passcode", "mpin", "pin code", "security code"))

            val isCard = isCardPart || !isPassword && (
                hints.any { "creditcard" in it || "cardnumber" in it || "cardexpiration" in it } ||
                    htmlAutocomplete.startsWith("cc-") ||
                    containsAny(signal, "credit card", "debit card", "card number", "card no", "cardholder", "cvv", "cvc", "cc-number")
                )

            val isBank = !isPassword && !isCard && (
                containsAny(signal, "account number", "account no", "acct", "ifsc", "routing", "iban", "swift", "bank account", "bank id", "customer id", "crn", "upi")
                )

            val isEmail = !isPassword && !isCard && !isBank && (
                hints.any { "email" in it } ||
                    htmlType == "email" ||
                    "email" in htmlAutocomplete ||
                    variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                    containsAny(signal, "e-mail", "email", "mail id", "email id", "gmail")
                )

            val isPhone = !isPassword && !isCard && !isBank && !isEmail && (
                hints.any { "phone" in it } ||
                    htmlType == "tel" ||
                    "tel" in htmlAutocomplete ||
                    inputClass == InputType.TYPE_CLASS_PHONE ||
                    containsAny(signal, "phone", "mobile", "telephone", "contact no")
                )

            val isUsername = !isPassword && !isCard && !isBank && !isEmail && !isPhone && (
                hints.any { "username" in it } ||
                    "username" in htmlAutocomplete ||
                    containsAny(signal, "username", "user id", "userid", "login", "sign in", "signin", "user name", "identifier")
                )

            when {
                isPassword -> {
                    passwordIds.add(id)
                    if (node.isFocused) onFocusedCategory(AutofillCategory.LOGIN)
                }
                isCard -> {
                    cardIds.add(id)
                    if (node.isFocused) onFocusedCategory(AutofillCategory.CARD)
                }
                isBank -> {
                    bankIds.add(id)
                    if (node.isFocused) onFocusedCategory(AutofillCategory.BANK)
                }
                isEmail -> {
                    emailIds.add(id)
                    if (node.isFocused) onFocusedCategory(AutofillCategory.EMAIL)
                }
                isPhone -> {
                    phoneIds.add(id)
                    if (node.isFocused) onFocusedCategory(AutofillCategory.PHONE)
                }
                isUsername -> {
                    usernameIds.add(id)
                    if (node.isFocused) onFocusedCategory(AutofillCategory.LOGIN)
                }
            }
        }

        for (i in 0 until node.childCount) {
            node.getChildAt(i)?.let {
                traverse(
                    node = it,
                    emailIds = emailIds,
                    usernameIds = usernameIds,
                    passwordIds = passwordIds,
                    cardIds = cardIds,
                    bankIds = bankIds,
                    phoneIds = phoneIds,
                    fallbackFocusedIds = fallbackFocusedIds,
                    special = special,
                    onDomain = onDomain,
                    onFocusedCategory = onFocusedCategory,
                )
            }
        }
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    fun buildCandidates(
        vault: Vault,
        parsed: ParsedAutofillFields,
        manualQuery: String = "",
    ): List<AutofillCandidate> {
        val groups = vault.groups.associateBy { it.id }
        val contextQuery = manualQuery.trim().ifBlank { extractQuery(parsed) }
        val category = parsed.category

        // First: if user typed a manual query, always rank by fuzzy search across the vault.
        if (manualQuery.isNotBlank()) {
            val hits = FuzzySearch.search(manualQuery, vault.entries, groups).map { it.entry }
            return hits.filter { matchesCategory(it, groups[it.groupId], category) }.mapNotNull { buildCandidate(it, groups[it.groupId], category) }.take(12)
        }

        // Second: if we have a specific site/app query (e.g. "hdfc", "github", "gmail"), find direct matches first.
        val directMatches: List<Entry> = if (contextQuery.isNotBlank()) {
            FuzzySearch.search(contextQuery, vault.entries, groups)
                .filter { it.score >= 90.0 }
                .map { it.entry }
        } else {
            emptyList()
        }

        // Third: filter entries matching the requested category (EMAIL -> Email group/items, BANK -> Bank group/items, etc.)
        val categoryMatches: List<Entry> = vault.entries.filter { entry ->
            matchesCategory(entry, groups[entry.groupId], category)
        }

        // Combine strictly in priority order:
        // 1) Direct site/app matches that ALSO match the category
        // 2) Remaining category matches (so email fields show saved emails, banking shows banks, etc.)
        // 3) Direct site/app matches from other categories (e.g. HDFC Bank entry when inside the HDFC app)
        // 4) Only for GENERAL (unknown field type) do we fall back to remaining vault entries.
        val directInCategory = directMatches.filter { matchesCategory(it, groups[it.groupId], category) }
        val directOther = directMatches.filterNot { matchesCategory(it, groups[it.groupId], category) }

        val ordered: List<Entry> = buildList {
            addAll(directInCategory)
            addAll(categoryMatches)
            if (isEmpty() && category == AutofillCategory.GENERAL) {
                addAll(vault.entries)
            }
            // For LOGIN with no login/email entries matching yet, allow entries that have an explicit password field.
            if (isEmpty() && category == AutofillCategory.LOGIN) {
                addAll(vault.entries.filter {
                    val kind = entryKind(it, groups[it.groupId])
                    hasPasswordField(it) && kind != AutofillCategory.BANK && kind != AutofillCategory.CARD
                })
            }
        }.distinctBy { it.id }

        val candidates = ordered.mapNotNull { buildCandidate(it, groups[it.groupId], category) }

        // For EMAIL fields, deduplicate identical email addresses so the user sees clean unique email IDs.
        return if (category == AutofillCategory.EMAIL) {
            candidates.distinctBy { it.primaryValue.lowercase() }.take(8)
        } else {
            candidates.take(8)
        }
    }

    private fun entryKind(entry: Entry, group: Group?): AutofillCategory? {
        val gTitle = group?.title?.lowercase().orEmpty()
        val gIcon = group?.icon?.lowercase().orEmpty()
        val eTitle = entry.title.lowercase()
        val eIcon = entry.icon.lowercase()

        if (entry.fields.any { containsAny(it.title.lowercase(), "ifsc", "account number", "account no") } ||
            gIcon == "bank" || eIcon == "bank" || containsAny(gTitle, "bank") || containsAny(eTitle, "bank", "hdfc", "icici", "sbi", "axis", "kotak", "netbanking")) {
            return AutofillCategory.BANK
        }
        if (gIcon == "card" || eIcon == "card" || containsAny(gTitle, "credit card", "debit card", "card") || containsAny(eTitle, "credit card", "debit card", "visa", "mastercard", "amex", "rupay")) {
            return AutofillCategory.CARD
        }
        if (gIcon == "email" || eIcon == "email" || containsAny(gTitle, "email", "e-mail", "mail") || containsAny(eTitle, "gmail", "outlook", "hotmail", "yahoo", "protonmail", "zoho mail")) {
            return AutofillCategory.EMAIL
        }
        if (gIcon == "phone" || eIcon == "phone" || containsAny(gTitle, "phone", "mobile", "sim")) {
            return AutofillCategory.PHONE
        }
        if (gIcon == "key" || gIcon == "vpn_key" || gIcon == "lock" || eIcon == "key" || containsAny(gTitle, "login", "password", "account", "social", "web")) {
            return AutofillCategory.LOGIN
        }
        return null
    }

    private fun matchesCategory(entry: Entry, group: Group?, category: AutofillCategory): Boolean {
        val kind = entryKind(entry, group)
        return when (category) {
            AutofillCategory.EMAIL ->
                kind == AutofillCategory.EMAIL ||
                    (kind != AutofillCategory.BANK && kind != AutofillCategory.CARD && findEmailValue(entry).isNotBlank())
            AutofillCategory.BANK ->
                kind == AutofillCategory.BANK
            AutofillCategory.CARD ->
                kind == AutofillCategory.CARD
            AutofillCategory.PHONE ->
                kind == AutofillCategory.PHONE || findPhoneValue(entry).isNotBlank()
            AutofillCategory.LOGIN ->
                kind == AutofillCategory.LOGIN || kind == AutofillCategory.EMAIL ||
                    (kind == null && hasPasswordField(entry))
            AutofillCategory.GENERAL -> true
        }
    }

    private fun buildCandidate(
        entry: Entry,
        group: Group?,
        category: AutofillCategory,
    ): AutofillCandidate? {
        val groupName = group?.title.orEmpty()
        val password = findPasswordValue(entry)
        val website = findFieldValue(entry, listOf("website", "url", "web", "domain", "site"))

        val primary: String = when (category) {
            AutofillCategory.EMAIL -> findEmailValue(entry)
            AutofillCategory.BANK -> findFieldValue(
                entry,
                listOf("account number", "account no", "customer id", "user id", "login id", "username", "upi", "ifsc", "account"),
            )
            AutofillCategory.CARD -> findFieldValue(
                entry,
                listOf("card number", "card no", "cardholder", "number"),
            )
            AutofillCategory.PHONE -> findPhoneValue(entry)
            AutofillCategory.LOGIN -> findLoginUsernameValue(entry)
            AutofillCategory.GENERAL -> findLoginUsernameValue(entry)
                .ifBlank { findEmailValue(entry) }
                .ifBlank { entry.fields.firstOrNull { !it.hidden && it.value.isNotBlank() }?.value.orEmpty() }
        }

        val hasUsableValue = when (category) {
            AutofillCategory.EMAIL -> primary.isNotBlank()
            AutofillCategory.BANK -> primary.isNotBlank() || password.isNotBlank()
            AutofillCategory.CARD -> primary.isNotBlank()
            AutofillCategory.PHONE -> primary.isNotBlank()
            AutofillCategory.LOGIN -> primary.isNotBlank() || password.isNotBlank()
            AutofillCategory.GENERAL -> primary.isNotBlank() || password.isNotBlank()
        }
        if (!hasUsableValue) return null

        val subtitle = when {
            category == AutofillCategory.CARD && primary.length >= 4 ->
                listOfNotNull("•••• ${primary.takeLast(4)}", groupName.takeIf { it.isNotBlank() }).joinToString(" · ")
            primary.isNotBlank() && groupName.isNotBlank() -> "$primary · $groupName"
            primary.isNotBlank() -> primary
            website.isNotBlank() -> website
            groupName.isNotBlank() -> groupName
            else -> "Tap to autofill"
        }

        return AutofillCandidate(
            entry = entry,
            primaryValue = primary,
            password = password,
            subtitle = subtitle,
            category = category,
        )
    }

    private fun extractQuery(parsed: ParsedAutofillFields): String {
        val domain = parsed.webDomain?.trim()?.lowercase().orEmpty()
        if (domain.isNotBlank()) {
            val clean = domain.removePrefix("www.").substringBefore(".")
            if (clean.length >= 2) return clean
        }
        val pkg = parsed.packageName?.trim()?.lowercase().orEmpty()
        if (pkg.isNotBlank()) {
            // Never treat a browser's own package name as the website query.
            if (BROWSER_KEYWORDS.any { it in pkg }) return ""
            val parts = pkg.split(".").filter {
                it !in setOf("com", "org", "net", "io", "in", "co", "app", "android", "mobile", "client", "ui", "www")
            }
            val best = parts.lastOrNull { it.length >= 2 }
            if (best != null) return best
        }
        return ""
    }

    private fun findEmailValue(entry: Entry): String {
        // 1. Prefer an explicit email/address field whose value looks like an email address.
        entry.fields.firstOrNull { f ->
            val t = f.title.lowercase()
            f.value.isNotBlank() &&
                containsAny(t, "email", "e-mail", "mail", "address") &&
                EMAIL_REGEX.matches(f.value.trim())
        }?.let { return it.value.trim() }

        // 2. Any non-hidden field whose value looks like an email address.
        entry.fields.firstOrNull { f ->
            !f.hidden && f.value.isNotBlank() && EMAIL_REGEX.matches(f.value.trim())
        }?.let { return it.value.trim() }

        // 3. Explicit "email" / "address" field (even if non-standard format).
        return findFieldValue(entry, listOf("email", "e-mail", "mail address", "address"))
    }

    private fun findLoginUsernameValue(entry: Entry): String {
        // Deliberately exclude bare "account" and "id" so Bank Account numbers are never used as usernames.
        return findFieldValue(
            entry,
            listOf("username", "user name", "email", "e-mail", "login id", "user id", "login", "mail address", "address"),
        ).ifBlank {
            // Fallback to any field whose value is a valid email address.
            entry.fields.firstOrNull { !it.hidden && EMAIL_REGEX.matches(it.value.trim()) }?.value?.trim().orEmpty()
        }
    }

    private fun findPasswordValue(entry: Entry): String =
        findFieldValue(entry, listOf("online password", "password", "passcode", "passwd", "secret", "mpin", "pin"))

    private fun findPhoneValue(entry: Entry): String =
        findFieldValue(entry, listOf("phone", "mobile", "telephone", "contact", "cell"))

    private fun hasPasswordField(entry: Entry): Boolean =
        findPasswordValue(entry).isNotBlank()

    private fun findFieldValue(entry: Entry, keywords: List<String>): String {
        for (kw in keywords) {
            val hit = entry.fields.firstOrNull { it.title.lowercase().contains(kw) && it.value.isNotBlank() }
            if (hit != null) return hit.value.trim()
        }
        return ""
    }

    fun buildDataset(
        context: Context,
        parsed: ParsedAutofillFields,
        candidate: AutofillCandidate,
    ): Dataset? {
        val presentation = RemoteViews(context.packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, candidate.entry.title.ifBlank { "Neolock" })
            setTextViewText(R.id.autofill_subtitle, candidate.subtitle)
        }
        val builder = Dataset.Builder(presentation)
        var setAny = false

        if (candidate.primaryValue.isNotBlank()) {
            val targetIds: List<AutofillId> = when (parsed.category) {
                AutofillCategory.EMAIL -> parsed.emailIds + parsed.usernameIds + parsed.generalIds
                AutofillCategory.CARD -> parsed.cardIds + parsed.generalIds
                AutofillCategory.BANK -> parsed.bankIds + parsed.usernameIds + parsed.emailIds + parsed.phoneIds
                AutofillCategory.PHONE -> parsed.phoneIds + parsed.generalIds
                AutofillCategory.LOGIN -> parsed.usernameIds + parsed.emailIds + parsed.phoneIds
                AutofillCategory.GENERAL -> parsed.generalIds + parsed.emailIds + parsed.usernameIds
            }.distinct()

            for (id in targetIds) {
                val e = candidate.entry
                val value = when (id) {
                    in parsed.cvvIds -> findFieldValue(e, listOf("cvv", "cvc", "security code"))
                    in parsed.expiryIds -> findFieldValue(e, listOf("expir", "valid"))
                    in parsed.holderIds -> findFieldValue(e, listOf("holder", "name on card", "name"))
                    in parsed.ifscIds -> findFieldValue(e, listOf("ifsc"))
                    in parsed.emailIds -> findEmailValue(e).ifBlank { candidate.primaryValue }
                    in parsed.phoneIds -> findPhoneValue(e)
                    in parsed.usernameIds ->
                        if (parsed.category == AutofillCategory.EMAIL) candidate.primaryValue
                        else findLoginUsernameValue(e).ifBlank { candidate.primaryValue }
                    else -> candidate.primaryValue
                }
                if (value.isBlank()) continue
                builder.setValue(id, AutofillValue.forText(value))
                setAny = true
            }
        }

        if (candidate.password.isNotBlank()) {
            for (id in parsed.passwordIds) {
                builder.setValue(id, AutofillValue.forText(candidate.password))
                setAny = true
            }
        }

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

        // Never offer suggestions on Neolock's own screens.
        if (structure.activityComponent?.packageName == packageName) {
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
            if (added > 0) {
                callback.onSuccess(responseBuilder.build())
                return
            }
        }

        // Vault is locked (or no direct match in unlocked snapshot): offer unlock + picker.
        val authPresentation = RemoteViews(packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, "Unlock Neolock")
            setTextViewText(R.id.autofill_subtitle, parsed.category.unlockSubtitle())
        }
        val authIntent = Intent(this, AutofillAuthActivity::class.java).apply {
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_EMAIL_IDS, ArrayList(parsed.emailIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_USERNAME_IDS, ArrayList(parsed.usernameIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_PASSWORD_IDS, ArrayList(parsed.passwordIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_CARD_IDS, ArrayList(parsed.cardIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_BANK_IDS, ArrayList(parsed.bankIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_PHONE_IDS, ArrayList(parsed.phoneIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_GENERAL_IDS, ArrayList(parsed.generalIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_CVV_IDS, ArrayList(parsed.cvvIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_EXPIRY_IDS, ArrayList(parsed.expiryIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_HOLDER_IDS, ArrayList(parsed.holderIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_IFSC_IDS, ArrayList(parsed.ifscIds))
            putExtra(AutofillAuthActivity.EXTRA_WEB_DOMAIN, parsed.webDomain)
            putExtra(AutofillAuthActivity.EXTRA_PACKAGE_NAME, parsed.packageName)
            putExtra(AutofillAuthActivity.EXTRA_CATEGORY, parsed.category.name)
        }
        val pi = PendingIntent.getActivity(
            this,
            request.id,
            authIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val locked = Dataset.Builder(authPresentation)
        parsed.allIds.forEach { locked.setValue(it, null) }
        locked.setAuthentication(pi.intentSender)
        val response = FillResponse.Builder().addDataset(locked.build()).build()
        callback.onSuccess(response)
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        callback.onSuccess()
    }
}
