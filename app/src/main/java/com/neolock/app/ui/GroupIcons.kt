package com.neolock.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.ContactPage
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.FamilyRestroom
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

/** Curated monochrome rounded icon set for the group icon picker (zero emojis). */
val GROUP_ICON_OPTIONS: List<GroupIconOption> = listOf(
    GroupIconOption("key", "Key", Icons.Rounded.Key),
    GroupIconOption("vpn_key", "Access", Icons.Rounded.VpnKey),
    GroupIconOption("lock", "Lock", Icons.Rounded.Lock),
    GroupIconOption("shield", "Shield", Icons.Rounded.Shield, "mint"),
    GroupIconOption("card", "Card", Icons.Rounded.CreditCard),
    GroupIconOption("bank", "Bank", Icons.Rounded.AccountBalance),
    GroupIconOption("wallet", "Wallet", Icons.Rounded.AccountBalanceWallet),
    GroupIconOption("receipt", "Licence", Icons.Rounded.ReceiptLong),
    GroupIconOption("wifi", "Wi-Fi", Icons.Rounded.Wifi, "mint"),
    GroupIconOption("globe", "Web", Icons.Rounded.Public),
    GroupIconOption("email", "Email", Icons.Rounded.Email),
    GroupIconOption("person", "Account", Icons.Rounded.Person),
    GroupIconOption("badge", "Identity", Icons.Rounded.Badge),
    GroupIconOption("home", "Home", Icons.Rounded.Home),
    GroupIconOption("car", "Vehicle", Icons.Rounded.DirectionsCar),
    GroupIconOption("flight", "Travel", Icons.Rounded.Flight),
    GroupIconOption("health", "Health", Icons.Rounded.LocalHospital, "mint"),
    GroupIconOption("school", "Education", Icons.Rounded.School),
    GroupIconOption("work", "Work", Icons.Rounded.Work),
    GroupIconOption("cart", "Shopping", Icons.Rounded.ShoppingCart),
    GroupIconOption("game", "Gaming", Icons.Rounded.SportsEsports),
    GroupIconOption("phone", "Phone", Icons.Rounded.Smartphone),
    GroupIconOption("laptop", "Laptop", Icons.Rounded.Laptop),
    GroupIconOption("desktop", "Desktop", Icons.Rounded.Computer),
    GroupIconOption("music", "Media", Icons.Rounded.MusicNote),
    GroupIconOption("camera", "Photos", Icons.Rounded.CameraAlt),
    GroupIconOption("book", "Library", Icons.Rounded.Book),
    GroupIconOption("note", "Notes", Icons.Rounded.Description),
    GroupIconOption("folder", "Folder", Icons.Rounded.Folder),
    GroupIconOption("star", "Starred", Icons.Rounded.Star),
    GroupIconOption("payments", "Payments", Icons.Rounded.Payments),
    GroupIconOption("savings", "Savings", Icons.Rounded.Savings),
    GroupIconOption("crypto", "Crypto", Icons.Rounded.CurrencyBitcoin),
    GroupIconOption("store", "Store", Icons.Rounded.Store),
    GroupIconOption("fingerprint", "Fingerprint", Icons.Rounded.Fingerprint),
    GroupIconOption("cloud", "Cloud", Icons.Rounded.Cloud),
    GroupIconOption("code", "Code", Icons.Rounded.Code),
    GroupIconOption("server", "Server", Icons.Rounded.Dns),
    GroupIconOption("router", "Router", Icons.Rounded.Router),
    GroupIconOption("storage", "Storage", Icons.Rounded.Storage),
    GroupIconOption("chat", "Chat", Icons.Rounded.Chat),
    GroupIconOption("social", "Social", Icons.Rounded.Groups),
    GroupIconOption("video", "Video", Icons.Rounded.Movie),
    GroupIconOption("tv", "Tv", Icons.Rounded.Tv),
    GroupIconOption("food", "Food", Icons.Rounded.Restaurant),
    GroupIconOption("taxi", "Taxi", Icons.Rounded.LocalTaxi),
    GroupIconOption("train", "Train", Icons.Rounded.Train),
    GroupIconOption("bus", "Bus", Icons.Rounded.DirectionsBus),
    GroupIconOption("bike", "Bike", Icons.Rounded.TwoWheeler),
    GroupIconOption("hotel", "Hotel", Icons.Rounded.Hotel),
    GroupIconOption("power", "Power", Icons.Rounded.ElectricBolt),
    GroupIconOption("water", "Water", Icons.Rounded.WaterDrop),
    GroupIconOption("fuel", "Fuel", Icons.Rounded.LocalGasStation),
    GroupIconOption("insurance", "Insurance", Icons.Rounded.HealthAndSafety),
    GroupIconOption("medicine", "Medicine", Icons.Rounded.Medication),
    GroupIconOption("pets", "Pets", Icons.Rounded.Pets),
    GroupIconOption("legal", "Legal", Icons.Rounded.Gavel),
    GroupIconOption("contact", "Contact", Icons.Rounded.ContactPage),
    GroupIconOption("qr", "Qr", Icons.Rounded.QrCode),
    GroupIconOption("apps", "Apps", Icons.Rounded.Apps),
    GroupIconOption("business", "Business", Icons.Rounded.Business),
    GroupIconOption("membership", "Membership", Icons.Rounded.CardMembership),
    GroupIconOption("heart", "Heart", Icons.Rounded.Favorite),
    GroupIconOption("pin", "Pin", Icons.Rounded.Pin),
    GroupIconOption("family", "Family", Icons.Rounded.FamilyRestroom),
    GroupIconOption("tools", "Tools", Icons.Rounded.Build),
    GroupIconOption("gift", "Gift", Icons.Rounded.CardGiftcard),
)

private val OPTIONS_BY_KEY = GROUP_ICON_OPTIONS.associateBy { it.key }

/** Default palette key for an icon key (used to pre-select a color in the group editor). */
fun defaultColorKeyForIcon(iconKey: String): String =
    OPTIONS_BY_KEY[iconKey]?.defaultColorKey ?: "orange"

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

    val mapped: Pair<ImageVector, String>? = when (raw) {
        "🔑", "icon19" -> Icons.Rounded.Key to "orange"
        "🔐" -> Icons.Rounded.Lock to "orange"
        "🗝️", "🗝" -> Icons.Rounded.VpnKey to "orange"
        "💳", "icon02" -> Icons.Rounded.CreditCard to "orange"
        "🏦", "icon05" -> Icons.Rounded.AccountBalance to "orange"
        "💰" -> Icons.Rounded.AccountBalanceWallet to "orange"
        "🧾", "icon14" -> Icons.Rounded.ReceiptLong to "orange"
        "📶" -> Icons.Rounded.Wifi to "mint"
        "🌐", "icon04" -> Icons.Rounded.Public to "orange"
        "📧", "icon24" -> Icons.Rounded.Email to "orange"
        "👤" -> Icons.Rounded.Person to "orange"
        "🪪", "icon12", "icon07", "🛂" -> Icons.Rounded.Badge to "mint"
        "🏠" -> Icons.Rounded.Home to "orange"
        "🚗", "icon11" -> Icons.Rounded.DirectionsCar to "orange"
        "✈️", "✈", "icon06" -> Icons.Rounded.Flight to "orange"
        "🏥" -> Icons.Rounded.LocalHospital to "mint"
        "💉", "icon15" -> Icons.Rounded.Vaccines to "mint"
        "💊", "icon16" -> Icons.Rounded.Medication to "mint"
        "🎓" -> Icons.Rounded.School to "orange"
        "💼" -> Icons.Rounded.Work to "orange"
        "🛒" -> Icons.Rounded.ShoppingCart to "orange"
        "🎮" -> Icons.Rounded.SportsEsports to "orange"
        "📱" -> Icons.Rounded.Smartphone to "orange"
        "💻", "icon26" -> Icons.Rounded.Laptop to "orange"
        "🖥️", "🖥" -> Icons.Rounded.Computer to "orange"
        "🎵" -> Icons.Rounded.MusicNote to "orange"
        "📷" -> Icons.Rounded.CameraAlt to "orange"
        "📚" -> Icons.Rounded.Book to "orange"
        "🔒", "icon28" -> Icons.Rounded.Lock to "orange"
        "🛡️", "🛡", "icon29" -> Icons.Rounded.Shield to "mint"
        "⭐" -> Icons.Rounded.Star to "amber"
        "❤️", "❤" -> Icons.Rounded.Favorite to "rose"
        "📝", "icon08" -> Icons.Rounded.Description to "orange"
        "📁" -> Icons.Rounded.Folder to "orange"
        "🎁" -> Icons.Rounded.CardGiftcard to "orange"
        "⚙️", "⚙" -> Icons.Rounded.Settings to "orange"
        "🔔" -> Icons.Rounded.Notifications to "orange"
        "💎" -> Icons.Rounded.Diamond to "mint"
        "🔢", "icon09" -> Icons.Rounded.Pin to "orange"
        "🎫", "icon17" -> Icons.Rounded.ConfirmationNumber to "orange"
        "👓", "icon25" -> Icons.Rounded.Visibility to "orange"
        else -> null
    }
    if (mapped != null) {
        val tint = customTint ?: resolveGroupColor(mapped.second, isDark)!!
        return mapped.first to tint
    }

    val t = groupTitle.lowercase()
    val fallback: Pair<ImageVector, String> = when {
        "login" in t || "password" in t -> Icons.Rounded.Key to "orange"
        "card" in t || "credit" in t || "debit" in t -> Icons.Rounded.CreditCard to "orange"
        "bank" in t -> Icons.Rounded.AccountBalance to "orange"
        "wi" in t && "fi" in t -> Icons.Rounded.Wifi to "mint"
        "mail" in t -> Icons.Rounded.Email to "orange"
        "ident" in t || "passport" in t -> Icons.Rounded.Badge to "mint"
        "licen" in t || "software" in t -> Icons.Rounded.ReceiptLong to "orange"
        "note" in t -> Icons.Rounded.Description to "orange"
        "secur" in t || "shield" in t -> Icons.Rounded.Shield to "mint"
        else -> Icons.Rounded.Folder to "orange"
    }
    val tint = customTint ?: resolveGroupColor(fallback.second, isDark)!!
    return fallback.first to tint
}

/** Normalizes an existing group icon string (key or legacy emoji) to its picker key. */
fun normalizeGroupIconKey(raw: String): String {
    if (OPTIONS_BY_KEY.containsKey(raw)) return raw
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
        else -> "key"
    }
}

/** Keywords (whole words) used to pick an item icon automatically. First match wins. */
private val AUTO_ICONS: List<Pair<String, String>> = listOf(
    "badge" to "aadhaar aadhar pan passport licence license voter identity",
    "card" to "credit debit visa mastercard rupay amex card",
    "bank" to "bank banking sbi hdfc icici axis kotak pnb ifsc netbanking",
    "payments" to "upi paytm phonepe gpay paypal razorpay payment",
    "crypto" to "crypto bitcoin binance coinbase wazirx",
    "savings" to "demat zerodha groww mutual investment deposit ppf",
    "insurance" to "insurance policy lic", "email" to "email mail gmail outlook yahoo",
    "wifi" to "wifi wi-fi wlan", "router" to "router modem",
    "social" to "facebook instagram twitter linkedin snapchat reddit",
    "chat" to "whatsapp telegram signal discord slack",
    "video" to "netflix youtube hotstar prime", "music" to "spotify music gaana",
    "cart" to "amazon flipkart myntra meesho shopping", "food" to "zomato swiggy food",
    "taxi" to "uber ola rapido", "train" to "irctc railway train", "flight" to "flight airline indigo",
    "cloud" to "drive dropbox icloud onedrive cloud", "code" to "github gitlab",
    "server" to "server ssh ftp hosting", "power" to "electricity mseb mahavitaran",
    "car" to "car vehicle fastag", "health" to "hospital health", "school" to "school college university exam",
    "game" to "steam game gaming playstation xbox", "phone" to "sim mobile jio airtel",
)

/** Icon key and palette key for an item: the chosen ones, else automatic. */
fun entryIconKeys(title: String, icon: String, color: String, groupIcon: String, groupColor: String): Pair<String, String> {
    if (icon.isNotEmpty()) return icon to color
    val words = title.lowercase().split(Regex("[^a-z0-9-]+")).toSet()
    val hit = AUTO_ICONS.firstOrNull { (_, k) -> k.split(" ").any { it in words } }?.first
    return (hit ?: normalizeGroupIconKey(groupIcon)) to color.ifEmpty { groupColor }
}
