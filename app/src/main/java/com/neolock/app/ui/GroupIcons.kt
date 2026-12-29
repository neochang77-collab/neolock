package com.neolock.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class GroupColorOption(
    val key: String,
    val label: String,
    val dark: Color,
    val light: Color,
) {
    fun colorFor(isDark: Boolean): Color = if (isDark) dark else light
}

/**
 * Curated 12-color palette (2 rows of 6) harmonious with both the
 * Obsidian-Orange dark UI and the Porcelain-Orange light UI.
 */
val GROUP_COLOR_OPTIONS: List<GroupColorOption> = listOf(
    GroupColorOption("orange", "Orange", Color(0xFFFFA45E), Color(0xFFD95508)),
    GroupColorOption("amber", "Amber", Color(0xFFF5B642), Color(0xFFB36B00)),
    GroupColorOption("coral", "Coral", Color(0xFFFF7A66), Color(0xFFCF3C2B)),
    GroupColorOption("rose", "Rose", Color(0xFFFF6B8A), Color(0xFFC42550)),
    GroupColorOption("mint", "Mint", Color(0xFF45E0C2), Color(0xFF0A826C)),
    GroupColorOption("teal", "Teal", Color(0xFF3FD0E6), Color(0xFF067A8F)),
    GroupColorOption("sky", "Sky", Color(0xFF66B2FF), Color(0xFF1A6AC2)),
    GroupColorOption("indigo", "Indigo", Color(0xFF8C9BFF), Color(0xFF4452C4)),
    GroupColorOption("violet", "Violet", Color(0xFFB58CFF), Color(0xFF6E3EC4)),
    GroupColorOption("lime", "Sage", Color(0xFF7BE08F), Color(0xFF288240)),
    GroupColorOption("bronze", "Copper", Color(0xFFD9A077), Color(0xFF945A2D)),
    GroupColorOption("slate", "Slate", Color(0xFFB4BCCD), Color(0xFF4F596E)),
)

private val COLORS_BY_KEY = GROUP_COLOR_OPTIONS.associateBy { it.key }

fun resolveGroupColor(colorKey: String, isDark: Boolean): Color? =
    COLORS_BY_KEY[colorKey]?.colorFor(isDark)

fun groupColorLabel(colorKey: String): String =
    COLORS_BY_KEY[colorKey]?.label ?: "Default"

data class GroupIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val defaultColorKey: String = "orange",
)

/** Curated monochrome rounded icon set for groups and items (54 icons, 9 rows of 6). */
val GROUP_ICON_OPTIONS: List<GroupIconOption> = listOf(
    // Security & Access
    GroupIconOption("key", "Key", Icons.Rounded.Key, "orange"),
    GroupIconOption("vpn_key", "Access", Icons.Rounded.VpnKey, "orange"),
    GroupIconOption("lock", "Lock", Icons.Rounded.Lock, "orange"),
    GroupIconOption("shield", "Shield", Icons.Rounded.Shield, "mint"),
    GroupIconOption("security", "Security", Icons.Rounded.Security, "mint"),
    GroupIconOption("fingerprint", "Biometric", Icons.Rounded.Fingerprint, "teal"),
    GroupIconOption("password", "Password", Icons.Rounded.Password, "amber"),
    GroupIconOption("pin", "PIN", Icons.Rounded.Pin, "amber"),
    GroupIconOption("qrcode", "2FA / QR", Icons.Rounded.QrCode2, "teal"),
    // Finance & Banking
    GroupIconOption("card", "Card", Icons.Rounded.CreditCard, "orange"),
    GroupIconOption("bank", "Bank", Icons.Rounded.AccountBalance, "sky"),
    GroupIconOption("wallet", "Wallet", Icons.Rounded.AccountBalanceWallet, "bronze"),
    GroupIconOption("savings", "Savings", Icons.Rounded.Savings, "lime"),
    GroupIconOption("payments", "Payments", Icons.Rounded.Payments, "mint"),
    GroupIconOption("investing", "Invest", Icons.Rounded.TrendingUp, "lime"),
    GroupIconOption("crypto", "Currency", Icons.Rounded.CurrencyExchange, "amber"),
    GroupIconOption("receipt", "Licence", Icons.Rounded.ReceiptLong, "amber"),
    GroupIconOption("insurance", "Insurance", Icons.Rounded.HealthAndSafety, "teal"),
    // Network, Web & Tech
    GroupIconOption("wifi", "Wi-Fi", Icons.Rounded.Wifi, "mint"),
    GroupIconOption("router", "Router", Icons.Rounded.Router, "teal"),
    GroupIconOption("globe", "Web", Icons.Rounded.Public, "sky"),
    GroupIconOption("cloud", "Cloud", Icons.Rounded.Cloud, "sky"),
    GroupIconOption("server", "Server", Icons.Rounded.Dns, "indigo"),
    GroupIconOption("storage", "Storage", Icons.Rounded.Storage, "indigo"),
    GroupIconOption("code", "Code / API", Icons.Rounded.Code, "violet"),
    GroupIconOption("terminal", "SSH / CLI", Icons.Rounded.Terminal, "slate"),
    GroupIconOption("usb", "Hardware", Icons.Rounded.Usb, "slate"),
    // Devices
    GroupIconOption("phone", "Phone", Icons.Rounded.Smartphone, "orange"),
    GroupIconOption("laptop", "Laptop", Icons.Rounded.Laptop, "indigo"),
    GroupIconOption("desktop", "Desktop", Icons.Rounded.Computer, "slate"),
    GroupIconOption("tv", "TV", Icons.Rounded.Tv, "violet"),
    GroupIconOption("watch", "Watch", Icons.Rounded.Watch, "teal"),
    // Communication & Identity
    GroupIconOption("email", "Email", Icons.Rounded.Email, "coral"),
    GroupIconOption("chat", "Chat", Icons.Rounded.Chat, "sky"),
    GroupIconOption("person", "Account", Icons.Rounded.Person, "orange"),
    GroupIconOption("social", "Social", Icons.Rounded.Group, "rose"),
    GroupIconOption("badge", "Identity", Icons.Rounded.Badge, "mint"),
    GroupIconOption("legal", "Legal", Icons.Rounded.Gavel, "bronze"),
    // Life, Work & Travel
    GroupIconOption("home", "Home", Icons.Rounded.Home, "amber"),
    GroupIconOption("car", "Vehicle", Icons.Rounded.DirectionsCar, "coral"),
    GroupIconOption("flight", "Travel", Icons.Rounded.Flight, "sky"),
    GroupIconOption("hotel", "Hotel", Icons.Rounded.Hotel, "indigo"),
    GroupIconOption("health", "Health", Icons.Rounded.LocalHospital, "rose"),
    GroupIconOption("school", "Education", Icons.Rounded.School, "indigo"),
    GroupIconOption("work", "Work", Icons.Rounded.Work, "bronze"),
    GroupIconOption("business", "Business", Icons.Rounded.Business, "slate"),
    // Shopping, Media & Lifestyle
    GroupIconOption("cart", "Shopping", Icons.Rounded.ShoppingCart, "orange"),
    GroupIconOption("gift", "Gift Card", Icons.Rounded.CardGiftcard, "rose"),
    GroupIconOption("game", "Gaming", Icons.Rounded.SportsEsports, "violet"),
    GroupIconOption("video", "Video", Icons.Rounded.PlayCircle, "coral"),
    GroupIconOption("music", "Media", Icons.Rounded.MusicNote, "rose"),
    GroupIconOption("camera", "Photos", Icons.Rounded.CameraAlt, "amber"),
    // Documents & General
    GroupIconOption("note", "Notes", Icons.Rounded.Description, "amber"),
    GroupIconOption("folder", "Folder", Icons.Rounded.Folder, "orange"),
)

/** Additional icons supported for legacy mappings or auto-inference even if not in primary grid. */
private val EXTRA_ICONS: Map<String, Pair<ImageVector, String>> = mapOf(
    "book" to (Icons.Rounded.Book to "bronze"),
    "bookmark" to (Icons.Rounded.Bookmark to "amber"),
    "star" to (Icons.Rounded.Star to "amber"),
    "heart" to (Icons.Rounded.Favorite to "rose"),
    "food" to (Icons.Rounded.Restaurant to "coral"),
    "fitness" to (Icons.Rounded.FitnessCenter to "lime"),
    "pets" to (Icons.Rounded.Pets to "bronze"),
    "calendar" to (Icons.Rounded.CalendarMonth to "sky"),
    "tag" to (Icons.Rounded.LocalOffer to "orange"),
    "settings" to (Icons.Rounded.Settings to "slate"),
    "bell" to (Icons.Rounded.Notifications to "amber"),
    "diamond" to (Icons.Rounded.Diamond to "teal"),
    "ticket" to (Icons.Rounded.ConfirmationNumber to "coral"),
    "medication" to (Icons.Rounded.Medication to "rose"),
    "vaccines" to (Icons.Rounded.Vaccines to "mint"),
)

private val OPTIONS_BY_KEY = GROUP_ICON_OPTIONS.associateBy { it.key }

/** Default palette key for an icon key (used to pre-select a color in the editor). */
fun defaultColorKeyForIcon(iconKey: String): String =
    OPTIONS_BY_KEY[iconKey]?.defaultColorKey ?: EXTRA_ICONS[iconKey]?.second ?: "orange"

/**
 * Automatically infers the most appropriate icon key for an item based on its title,
 * optionally falling back to the parent group's icon or title.
 */
fun inferEntryIconKey(
    entryTitle: String,
    groupTitle: String = "",
    groupIcon: String = "",
): String {
    val t = entryTitle.lowercase().trim()
    if (t.isNotEmpty()) {
        // Check specific item title keywords first so e.g. a "HDFC Bank" entry inside "Logins" gets "bank".
        when {
            // Credit / Debit cards
            Regex("\\b(credit|debit|visa|mastercard|amex|rupay|diners|discover|card)\\b").containsMatchIn(t) -> return "card"
            // Banking & finance
            Regex("\\b(bank|hdfc|icici|sbi|axis|kotak|chase|citi|hsbc|wells fargo|barclays|checking|netbanking|ifsc|swift|iban)\\b").containsMatchIn(t) -> return "bank"
            Regex("\\b(wallet|paypal|paytm|gpay|phonepe|venmo|cashapp|upi|revolut|wise)\\b").containsMatchIn(t) -> return "wallet"
            Regex("\\b(saving|deposit|fd|rd|retirement|401k|pf|epf|ppf|nps)\\b").containsMatchIn(t) -> return "savings"
            Regex("\\b(stock|invest|broker|zerodha|groww|robinhood|fidelity|vanguard|mutual|demat|trading|etf)\\b").containsMatchIn(t) -> return "investing"
            Regex("\\b(crypto|bitcoin|btc|eth|binance|coinbase|solana|ledger|trezor|metamask)\\b").containsMatchIn(t) -> return "crypto"
            Regex("\\b(tax|invoice|receipt|bill|gst|irs)\\b").containsMatchIn(t) -> return "receipt"
            Regex("\\b(insurance|policy|lic|health plan|geico|allianz|axa)\\b").containsMatchIn(t) -> return "insurance"
            // Auth & Security
            Regex("\\b(2fa|totp|otp|authenticator|recovery|backup code|qr)\\b").containsMatchIn(t) -> return "qrcode"
            Regex("\\b(pin|passcode|atm pin|mpin|lock code)\\b").containsMatchIn(t) -> return "pin"
            Regex("\\b(vpn|wireguard|openvpn|nordvpn|protonvpn|expressvpn)\\b").containsMatchIn(t) -> return "vpn_key"
            Regex("\\b(biometric|fingerprint|face id|passkey|yubikey|fido)\\b").containsMatchIn(t) -> return "fingerprint"
            // Tech, Network & Cloud
            Regex("\\b(wi-?fi|hotspot|broadband|fiber|internet)\\b").containsMatchIn(t) -> return "wifi"
            Regex("\\b(router|modem|gateway|tplink|netgear|asus|ubiquiti)\\b").containsMatchIn(t) -> return "router"
            Regex("\\b(aws|azure|gcp|google cloud|icloud|dropbox|onedrive|drive|mega|cloud|s3)\\b").containsMatchIn(t) -> return "cloud"
            Regex("\\b(server|vps|digitalocean|linode|vultr|hetzner|cpanel|plesk|nas|synology)\\b").containsMatchIn(t) -> return "server"
            Regex("\\b(github|gitlab|bitbucket|api|token|dev|jira|vercel|netlify|docker|npm|pypi)\\b").containsMatchIn(t) -> return "code"
            Regex("\\b(ssh|terminal|linux|ubuntu|root|bash|putty|pgp|gpg)\\b").containsMatchIn(t) -> return "terminal"
            Regex("\\b(domain|dns|godaddy|namecheap|cloudflare|hosting|website)\\b").containsMatchIn(t) -> return "globe"
            // Email & Chat
            Regex("\\b(e-?mail|gmail|outlook|hotmail|yahoo|proton|zoho|icloud mail|imap|smtp)\\b").containsMatchIn(t) -> return "email"
            Regex("\\b(whatsapp|telegram|signal|discord|slack|teams|skype|zoom|chat|messenger)\\b").containsMatchIn(t) -> return "chat"
            Regex("\\b(instagram|facebook|twitter|linkedin|reddit|snapchat|tiktok|social|threads|mastodon)\\b").containsMatchIn(t) -> return "social"
            // Identity & Legal
            Regex("\\b(passport|aadhaar|aadhar|pan card|ssn|national id|driver|license|licence|voter|visa stamp|identity)\\b").containsMatchIn(t) -> return "badge"
            // Travel, Home & Vehicle
            Regex("\\b(flight|airline|indigo|air india|delta|united|emirates|lufthansa|airport|travel|booking)\\b").containsMatchIn(t) -> return "flight"
            Regex("\\b(hotel|airbnb|marriott|hilton|oyo|resort|stay)\\b").containsMatchIn(t) -> return "hotel"
            Regex("\\b(car|vehicle|bike|motorcycle|uber|lyft|ola|tesla|rc|fastag|fuel)\\b").containsMatchIn(t) -> return "car"
            Regex("\\b(home|house|rent|mortgage|gate|alarm|smart home|door|electricity|water|gas)\\b").containsMatchIn(t) -> return "home"
            // Health & Education & Work
            Regex("\\b(hospital|doctor|clinic|health|medical|dental|pharmacy|lab|blood)\\b").containsMatchIn(t) -> return "health"
            Regex("\\b(school|college|university|course|udemy|coursera|exam|student|library|edu)\\b").containsMatchIn(t) -> return "school"
            Regex("\\b(work|office|company|employer|corporate|payroll|hr|vpn work|sap|salesforce)\\b").containsMatchIn(t) -> return "work"
            // Shopping, Media & Entertainment
            Regex("\\b(amazon|flipkart|ebay|walmart|target|myntra|apple store|shop|store|order)\\b").containsMatchIn(t) -> return "cart"
            Regex("\\b(gift|voucher|coupon|promo|reward)\\b").containsMatchIn(t) -> return "gift"
            Regex("\\b(steam|xbox|playstation|psn|nintendo|epic|riot|valorant|game|gaming|ubisoft)\\b").containsMatchIn(t) -> return "game"
            Regex("\\b(netflix|youtube|prime video|disney|hulu|hotstar|max|hbo|crunchyroll|plex|twitch)\\b").containsMatchIn(t) -> return "video"
            Regex("\\b(spotify|apple music|music|soundcloud|deezer|tidal|jiosaavn|gaana|audible)\\b").containsMatchIn(t) -> return "music"
            Regex("\\b(photo|camera|lightroom|flickr|instagram|canon|nikon|sony)\\b").containsMatchIn(t) -> return "camera"
            // Devices
            Regex("\\b(iphone|android|phone|mobile|sim|imei|puk|jio|airtel|verizon|t-mobile)\\b").containsMatchIn(t) -> return "phone"
            Regex("\\b(macbook|laptop|thinkpad|dell|hp|lenovo|surface)\\b").containsMatchIn(t) -> return "laptop"
            Regex("\\b(pc|desktop|windows|bios|bitlocker|computer)\\b").containsMatchIn(t) -> return "desktop"
            Regex("\\b(tv|roku|firestick|chromecast|smart tv|apple tv)\\b").containsMatchIn(t) -> return "tv"
            Regex("\\b(note|memo|journal|seed|phrase|mnemonic)\\b").containsMatchIn(t) -> return "note"
            Regex("\\b(soft|serial|key|activation|office|adobe|windows key)\\b").containsMatchIn(t) -> return "receipt"
        }
    }

    // Fall back to parent group's icon if available
    if (groupIcon.isNotBlank()) {
        val normalized = normalizeGroupIconKey(groupIcon)
        if (normalized.isNotBlank()) return normalized
    }

    // Fall back to group title keywords
    val gt = groupTitle.lowercase()
    return when {
        "bank" in gt -> "bank"
        "card" in gt || "credit" in gt || "debit" in gt -> "card"
        "wi" in gt && "fi" in gt -> "wifi"
        "mail" in gt -> "email"
        "ident" in gt || "passport" in gt -> "badge"
        "licen" in gt || "software" in gt -> "receipt"
        "note" in gt -> "note"
        "secur" in gt || "shield" in gt -> "shield"
        "login" in gt || "password" in gt -> "key"
        else -> "key"
    }
}

/**
 * Resolves either a semantic icon key OR a legacy emoji / Wallet icon code
 * stored in an existing vault file into a consistent Material Rounded vector icon
 * paired with a theme-aware tint (respecting an optional user-selected [colorKey]).
 */
fun resolveGroupIcon(
    raw: String,
    groupTitle: String = "",
    colorKey: String = "",
    isDark: Boolean = true,
): Pair<ImageVector, Color> {
    val customTint = resolveGroupColor(colorKey, isDark)
    OPTIONS_BY_KEY[raw]?.let { opt ->
        val tint = customTint ?: resolveGroupColor(opt.defaultColorKey, isDark)!!
        return opt.icon to tint
    }
    EXTRA_ICONS[raw]?.let { (vec, defColor) ->
        val tint = customTint ?: resolveGroupColor(defColor, isDark)!!
        return vec to tint
    }

    val mapped: Pair<ImageVector, String>? = when (raw) {
        "🔑", "icon19" -> Icons.Rounded.Key to "orange"
        "🔐" -> Icons.Rounded.Lock to "orange"
        "🗝️", "🗝" -> Icons.Rounded.VpnKey to "orange"
        "💳", "icon02" -> Icons.Rounded.CreditCard to "orange"
        "🏦", "icon05" -> Icons.Rounded.AccountBalance to "sky"
        "💰" -> Icons.Rounded.AccountBalanceWallet to "bronze"
        "🧾", "icon14" -> Icons.Rounded.ReceiptLong to "amber"
        "📶" -> Icons.Rounded.Wifi to "mint"
        "🌐", "icon04" -> Icons.Rounded.Public to "sky"
        "📧", "icon24" -> Icons.Rounded.Email to "coral"
        "👤" -> Icons.Rounded.Person to "orange"
        "🪪", "icon12", "icon07", "🛂" -> Icons.Rounded.Badge to "mint"
        "🏠" -> Icons.Rounded.Home to "amber"
        "🚗", "icon11" -> Icons.Rounded.DirectionsCar to "coral"
        "✈️", "✈", "icon06" -> Icons.Rounded.Flight to "sky"
        "🏥" -> Icons.Rounded.LocalHospital to "rose"
        "💉", "icon15" -> Icons.Rounded.Vaccines to "mint"
        "💊", "icon16" -> Icons.Rounded.Medication to "rose"
        "🎓" -> Icons.Rounded.School to "indigo"
        "💼" -> Icons.Rounded.Work to "bronze"
        "🛒" -> Icons.Rounded.ShoppingCart to "orange"
        "🎮" -> Icons.Rounded.SportsEsports to "violet"
        "📱" -> Icons.Rounded.Smartphone to "orange"
        "💻", "icon26" -> Icons.Rounded.Laptop to "indigo"
        "🖥️", "🖥" -> Icons.Rounded.Computer to "slate"
        "🎵" -> Icons.Rounded.MusicNote to "rose"
        "📷" -> Icons.Rounded.CameraAlt to "amber"
        "📚" -> Icons.Rounded.Book to "bronze"
        "🔒", "icon28" -> Icons.Rounded.Lock to "orange"
        "🛡️", "🛡", "icon29" -> Icons.Rounded.Shield to "mint"
        "⭐" -> Icons.Rounded.Star to "amber"
        "❤️", "❤" -> Icons.Rounded.Favorite to "rose"
        "📝", "icon08" -> Icons.Rounded.Description to "amber"
        "📁" -> Icons.Rounded.Folder to "orange"
        "🎁" -> Icons.Rounded.CardGiftcard to "rose"
        "⚙️", "⚙" -> Icons.Rounded.Settings to "slate"
        "🔔" -> Icons.Rounded.Notifications to "amber"
        "💎" -> Icons.Rounded.Diamond to "teal"
        "🔢", "icon09" -> Icons.Rounded.Pin to "amber"
        "🎫", "icon17" -> Icons.Rounded.ConfirmationNumber to "coral"
        "👓", "icon25" -> Icons.Rounded.Visibility to "orange"
        else -> null
    }
    if (mapped != null) {
        val tint = customTint ?: resolveGroupColor(mapped.second, isDark)!!
        return mapped.first to tint
    }

    val inferred = inferEntryIconKey(groupTitle)
    val fallbackOpt = OPTIONS_BY_KEY[inferred]
    if (fallbackOpt != null) {
        val tint = customTint ?: resolveGroupColor(fallbackOpt.defaultColorKey, isDark)!!
        return fallbackOpt.icon to tint
    }
    val tint = customTint ?: resolveGroupColor("orange", isDark)!!
    return Icons.Rounded.Folder to tint
}

/**
 * Returns the effective `(iconKey, colorKey)` to display for an entry.
 * If the user picked an explicit icon/color it is used; otherwise an appropriate
 * icon is automatically inferred from the entry title and parent group.
 */
fun effectiveEntryAppearance(
    entryIcon: String,
    entryTitle: String,
    entryColor: String,
    groupIcon: String = "",
    groupTitle: String = "",
    groupColor: String = "",
): Pair<String, String> {
    val resolvedIcon = if (entryIcon.isNotBlank()) normalizeGroupIconKey(entryIcon)
    else inferEntryIconKey(entryTitle, groupTitle, groupIcon)
    val resolvedColor = when {
        entryColor.isNotBlank() -> entryColor
        entryIcon.isNotBlank() -> defaultColorKeyForIcon(resolvedIcon)
        resolvedIcon != normalizeGroupIconKey(groupIcon) -> defaultColorKeyForIcon(resolvedIcon)
        groupColor.isNotBlank() -> groupColor
        else -> defaultColorKeyForIcon(resolvedIcon)
    }
    return resolvedIcon to resolvedColor
}

/** Normalizes an existing icon string (key or legacy emoji) to its picker key. */
fun normalizeGroupIconKey(raw: String): String {
    if (OPTIONS_BY_KEY.containsKey(raw) || EXTRA_ICONS.containsKey(raw)) return raw
    return when (raw) {
        "🔑", "icon19" -> "key"
        "🔐", "🔒", "icon28" -> "lock"
        "🗝️", "🗝" -> "vpn_key"
        "💳", "icon02" -> "card"
        "🏦", "icon05" -> "bank"
        "💰" -> "wallet"
        "🧾", "icon14" -> "receipt"
        "📶" -> "wifi"
        "🌐", "icon04" -> "globe"
        "📧", "icon24" -> "email"
        "👤" -> "person"
        "🪪", "icon12", "icon07", "🛂" -> "badge"
        "🏠" -> "home"
        "🚗", "icon11" -> "car"
        "✈️", "✈", "icon06" -> "flight"
        "🏥", "💉", "icon15", "💊", "icon16" -> "health"
        "🎓" -> "school"
        "💼" -> "work"
        "🛒" -> "cart"
        "🎮" -> "game"
        "📱" -> "phone"
        "💻", "icon26" -> "laptop"
        "🖥️", "🖥" -> "desktop"
        "🎵" -> "music"
        "📷" -> "camera"
        "📚" -> "book"
        "🛡️", "🛡", "icon29" -> "shield"
        "📝", "icon08" -> "note"
        "⭐" -> "star"
        "🔢", "icon09" -> "pin"
        "🎁" -> "gift"
        "📁" -> "folder"
        else -> "key"
    }
}
