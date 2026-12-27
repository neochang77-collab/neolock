package com.neolock.app.data

import com.neolock.app.ui.GroupIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.ui.graphics.vector.ImageVector

object IconResolver {
    fun getIconForTitle(title: String): String {
        val t = title.lowercase()
        return when {
            "bank" in t || "account" in t -> "bank"
            "card" in t || "credit" in t || "debit" in t -> "card"
            "login" in t || "password" in t -> "key"
            "mail" in t || "email" in t -> "email"
            "ident" in t || "passport" in t -> "badge"
            else -> "folder"
        }
    }
}
