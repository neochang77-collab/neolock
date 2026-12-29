package com.neolock.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

/** A field template that belongs to a group (e.g. "Password", hidden = true). */
data class FieldDef(val title: String, val hidden: Boolean)

/** A category such as "Logins" or "Credit Cards". New entries start from its field templates. */
data class Group(
    val id: String = newId(),
    val title: String,
    val icon: String,
    val fields: List<FieldDef>,
    /** Optional palette key for the group icon badge (empty = theme/icon default). */
    val color: String = "",
)

/** A concrete labelled value inside an entry. Hidden values are masked until revealed. */
data class Field(val title: String, val value: String, val hidden: Boolean)

data class Entry(
    val id: String = newId(),
    val groupId: String,
    val title: String,
    val notes: String = "",
    val fields: List<Field>,
    val updatedAt: Long = System.currentTimeMillis(),
    /** Optional semantic icon key for this item (empty = auto-detect from title/group). */
    val icon: String = "",
    /** Optional palette key for this item's icon badge (empty = icon/group default). */
    val color: String = "",
)

data class Vault(
    val groups: List<Group> = emptyList(),
    val entries: List<Entry> = emptyList(),
)

object DefaultGroups {
    fun create(): List<Group> = listOf(
        Group(title = "Logins", icon = "key", fields = listOf(
            FieldDef("Username", false), FieldDef("Password", true), FieldDef("Website", false))),
        Group(title = "Credit Cards", icon = "card", fields = listOf(
            FieldDef("Cardholder", false), FieldDef("Card number", true), FieldDef("Expiry", false),
            FieldDef("CVV", true), FieldDef("PIN", true))),
        Group(title = "Bank Accounts", icon = "bank", fields = listOf(
            FieldDef("Account number", true), FieldDef("IFSC / Routing", false),
            FieldDef("Online password", true), FieldDef("PIN", true))),
        Group(title = "Wi‑Fi", icon = "wifi", fields = listOf(
            FieldDef("Network name", false), FieldDef("Password", true))),
        Group(title = "Email", icon = "email", fields = listOf(
            FieldDef("Address", false), FieldDef("Password", true), FieldDef("Server", false))),
        Group(title = "Identity", icon = "badge", fields = listOf(
            FieldDef("Number", true), FieldDef("Name", false), FieldDef("Issued", false), FieldDef("Expires", false))),
        Group(title = "Software Licences", icon = "receipt", fields = listOf(
            FieldDef("Product", false), FieldDef("Licence key", true), FieldDef("Registered email", false))),
        Group(title = "Secure Notes", icon = "note", fields = emptyList()),
    )

    fun loginTemplate(): List<FieldDef> = listOf(
        FieldDef("Username", false), FieldDef("Password", true), FieldDef("Website", false))
}

// ---------- JSON (org.json is part of Android, no extra dependency) ----------

private fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> =
    (0 until length()).map { f(getJSONObject(it)) }

fun Vault.toJson(): JSONObject = JSONObject().apply {
    put("schema", 1)
    put("groups", JSONArray().also { arr ->
        groups.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("icon", g.icon)
                if (g.color.isNotEmpty()) put("color", g.color)
                put("fields", JSONArray().also { fa ->
                    g.fields.forEach { f ->
                        fa.put(JSONObject().apply { put("title", f.title); put("hidden", f.hidden) })
                    }
                })
            })
        }
    })
    put("entries", JSONArray().also { arr ->
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("groupId", e.groupId)
                put("title", e.title)
                put("notes", e.notes)
                put("updatedAt", e.updatedAt)
                if (e.icon.isNotEmpty()) put("icon", e.icon)
                if (e.color.isNotEmpty()) put("color", e.color)
                put("fields", JSONArray().also { fa ->
                    e.fields.forEach { f ->
                        fa.put(JSONObject().apply {
                            put("title", f.title); put("value", f.value); put("hidden", f.hidden)
                        })
                    }
                })
            })
        }
    })
}

fun vaultFromJson(o: JSONObject): Vault {
    val groups = (o.optJSONArray("groups") ?: JSONArray()).mapObjects { g ->
        Group(
            id = g.optString("id").ifBlank { newId() },
            title = g.optString("title"),
            icon = g.optString("icon", "🔑"),
            fields = (g.optJSONArray("fields") ?: JSONArray()).mapObjects { f ->
                FieldDef(f.optString("title"), f.optBoolean("hidden"))
            },
            color = g.optString("color", ""),
        )
    }
    val entries = (o.optJSONArray("entries") ?: JSONArray()).mapObjects { e ->
        Entry(
            id = e.optString("id").ifBlank { newId() },
            groupId = e.optString("groupId"),
            title = e.optString("title"),
            notes = e.optString("notes"),
            updatedAt = e.optLong("updatedAt", System.currentTimeMillis()),
            fields = (e.optJSONArray("fields") ?: JSONArray()).mapObjects { f ->
                Field(f.optString("title"), f.optString("value"), f.optBoolean("hidden"))
            },
            icon = e.optString("icon", ""),
            color = e.optString("color", ""),
        )
    }
    return Vault(groups, entries)
}
