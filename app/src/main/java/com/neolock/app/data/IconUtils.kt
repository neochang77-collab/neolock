package com.neolock.app.data

import com.neolock.app.ui.GroupIcons
import com.neolock.app.ui.GroupIcons.resolveGroupIcon
import com.neolock.app.ui.GroupIcons.normalizeGroupIconKey
import com.neolock.app.ui.resolveGroupColor

/**
 * Returns the appropriate icon key for a given item title.
 * This function determines which icon to use based on the title content.
 */
fun getIconForTitle(title: String): String {
    val t = title.lowercase()
    return when {
        "bank" in t || "account" in t || "ifsc" in t -> "bank"
        "card" in t || "credit" in t || "debit" in t -> "card"
        "login" in t || "password" in t -> "key"
        "email" in t || "mail" in t -> "email"
        "ident" in t || "passport" in t -> "badge"
        "wifi" in t -> "wifi"
        "home" in t -> "home"
        "vehicle" in t || "car" in t -> "car"
        "flight" in t || "travel" in t -> "flight"
        "health" in t -> "health"
        "school" in t -> "school"
        "work" in t -> "work"
        "shopping" in t -> "cart"
        "gaming" in t -> "game"
        "phone" in t -> "phone"
        "laptop" in t -> "laptop"
        "desktop" in t -> "desktop"
        "music" in t -> "music"
        "camera" in t -> "camera"
        "book" in t -> "book"
        "note" in t -> "note"
        "folder" in t -> "folder"
        "star" in t -> "star"
        "security" in t -> "shield"
        "receipt" in t -> "receipt"
        "money" in t -> "wallet"
        else -> "folder"
    }
}