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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.neolock.app.ui.theme.NeoColors

data class GroupIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color = NeoColors.OrangeBright,
)

/** Curated monochrome rounded icon set for the group icon picker (zero emojis). */
val GROUP_ICON_OPTIONS: List<GroupIconOption> = listOf(
    GroupIconOption("key", "Key", Icons.Rounded.Key),
    GroupIconOption("vpn_key", "Access", Icons.Rounded.VpnKey),
    GroupIconOption("lock", "Lock", Icons.Rounded.Lock),
    GroupIconOption("shield", "Shield", Icons.Rounded.Shield, NeoColors.Mint),
    GroupIconOption("card", "Card", Icons.Rounded.CreditCard),
    GroupIconOption("bank", "Bank", Icons.Rounded.AccountBalance),
    GroupIconOption("wallet", "Wallet", Icons.Rounded.AccountBalanceWallet),
    GroupIconOption("receipt", "Licence", Icons.Rounded.ReceiptLong),
    GroupIconOption("wifi", "Wi-Fi", Icons.Rounded.Wifi, NeoColors.Mint),
    GroupIconOption("globe", "Web", Icons.Rounded.Public),
    GroupIconOption("email", "Email", Icons.Rounded.Email),
    GroupIconOption("person", "Account", Icons.Rounded.Person),
    GroupIconOption("badge", "Identity", Icons.Rounded.Badge),
    GroupIconOption("home", "Home", Icons.Rounded.Home),
    GroupIconOption("car", "Vehicle", Icons.Rounded.DirectionsCar),
    GroupIconOption("flight", "Travel", Icons.Rounded.Flight),
    GroupIconOption("health", "Health", Icons.Rounded.LocalHospital, NeoColors.Mint),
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
)

private val OPTIONS_BY_KEY = GROUP_ICON_OPTIONS.associateBy { it.key }

/**
 * Resolves either a semantic icon key OR a legacy emoji / Wallet icon code
 * stored in an existing vault file into a consistent Material Rounded vector icon.
 */
fun resolveGroupIcon(raw: String, groupTitle: String = ""): Pair<ImageVector, Color> {
    OPTIONS_BY_KEY[raw]?.let { return it.icon to it.tint }

    val mapped: Pair<ImageVector, Color>? = when (raw) {
        "🔑", "icon19" -> Icons.Rounded.Key to NeoColors.OrangeBright
        "🔐" -> Icons.Rounded.Lock to NeoColors.OrangeBright
        "🗝️", "🗝" -> Icons.Rounded.VpnKey to NeoColors.OrangeBright
        "💳", "icon02" -> Icons.Rounded.CreditCard to NeoColors.OrangeBright
        "🏦", "icon05" -> Icons.Rounded.AccountBalance to NeoColors.OrangeBright
        "💰" -> Icons.Rounded.AccountBalanceWallet to NeoColors.OrangeBright
        "🧾", "icon14" -> Icons.Rounded.ReceiptLong to NeoColors.OrangeBright
        "📶" -> Icons.Rounded.Wifi to NeoColors.Mint
        "🌐", "icon04" -> Icons.Rounded.Public to NeoColors.OrangeBright
        "📧", "icon24" -> Icons.Rounded.Email to NeoColors.OrangeBright
        "👤" -> Icons.Rounded.Person to NeoColors.OrangeBright
        "🪪", "icon12", "icon07", "🛂" -> Icons.Rounded.Badge to NeoColors.Mint
        "🏠" -> Icons.Rounded.Home to NeoColors.OrangeBright
        "🚗", "icon11" -> Icons.Rounded.DirectionsCar to NeoColors.OrangeBright
        "✈️", "✈", "icon06" -> Icons.Rounded.Flight to NeoColors.OrangeBright
        "🏥" -> Icons.Rounded.LocalHospital to NeoColors.Mint
        "💉", "icon15" -> Icons.Rounded.Vaccines to NeoColors.Mint
        "💊", "icon16" -> Icons.Rounded.Medication to NeoColors.Mint
        "🎓" -> Icons.Rounded.School to NeoColors.OrangeBright
        "💼" -> Icons.Rounded.Work to NeoColors.OrangeBright
        "🛒" -> Icons.Rounded.ShoppingCart to NeoColors.OrangeBright
        "🎮" -> Icons.Rounded.SportsEsports to NeoColors.OrangeBright
        "📱" -> Icons.Rounded.Smartphone to NeoColors.OrangeBright
        "💻", "icon26" -> Icons.Rounded.Laptop to NeoColors.OrangeBright
        "🖥️", "🖥" -> Icons.Rounded.Computer to NeoColors.OrangeBright
        "🎵" -> Icons.Rounded.MusicNote to NeoColors.OrangeBright
        "📷" -> Icons.Rounded.CameraAlt to NeoColors.OrangeBright
        "📚" -> Icons.Rounded.Book to NeoColors.OrangeBright
        "🔒", "icon28" -> Icons.Rounded.Lock to NeoColors.OrangeBright
        "🛡️", "🛡", "icon29" -> Icons.Rounded.Shield to NeoColors.Mint
        "⭐" -> Icons.Rounded.Star to NeoColors.Amber
        "❤️", "❤" -> Icons.Rounded.Favorite to NeoColors.Danger
        "📝", "icon08" -> Icons.Rounded.Description to NeoColors.OrangeBright
        "📁" -> Icons.Rounded.Folder to NeoColors.OrangeBright
        "🎁" -> Icons.Rounded.CardGiftcard to NeoColors.OrangeBright
        "⚙️", "⚙" -> Icons.Rounded.Settings to NeoColors.OrangeBright
        "🔔" -> Icons.Rounded.Notifications to NeoColors.OrangeBright
        "💎" -> Icons.Rounded.Diamond to NeoColors.Mint
        "🔢", "icon09" -> Icons.Rounded.Pin to NeoColors.OrangeBright
        "🎫", "icon17" -> Icons.Rounded.ConfirmationNumber to NeoColors.OrangeBright
        "👓", "icon25" -> Icons.Rounded.Visibility to NeoColors.OrangeBright
        else -> null
    }
    if (mapped != null) return mapped

    val t = groupTitle.lowercase()
    return when {
        "login" in t || "password" in t -> Icons.Rounded.Key to NeoColors.OrangeBright
        "card" in t || "credit" in t || "debit" in t -> Icons.Rounded.CreditCard to NeoColors.OrangeBright
        "bank" in t -> Icons.Rounded.AccountBalance to NeoColors.OrangeBright
        "wi" in t && "fi" in t -> Icons.Rounded.Wifi to NeoColors.Mint
        "mail" in t -> Icons.Rounded.Email to NeoColors.OrangeBright
        "ident" in t || "passport" in t -> Icons.Rounded.Badge to NeoColors.Mint
        "licen" in t || "software" in t -> Icons.Rounded.ReceiptLong to NeoColors.OrangeBright
        "note" in t -> Icons.Rounded.Description to NeoColors.OrangeBright
        "secur" in t || "shield" in t -> Icons.Rounded.Shield to NeoColors.Mint
        else -> Icons.Rounded.Folder to NeoColors.OrangeBright
    }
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
