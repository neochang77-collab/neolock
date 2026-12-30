package com.neolock.app.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.io.StringWriter

/**
 * Import/export in the original Wallet XML layout:
 *
 *   <groups>
 *     <group title="Logins" icon="icon19">
 *       <groupField title="Password" hidden="true"/>
 *       <entry title="Example" notes="">
 *         <field title="Password" hidden="true" value="..."/>
 *       </entry>
 *     </group>
 *   </groups>
 *
 * Uses a pull parser (no DTD/entity expansion), so untrusted files are safe to read.
 */
object WalletXml {
    private val iconToEmoji = mapOf(
        "icon02" to "💳", "icon04" to "🌐", "icon05" to "🏦", "icon06" to "✈️", "icon07" to "🛂",
        "icon08" to "📝", "icon09" to "🔢", "icon11" to "🚗", "icon12" to "🪪", "icon14" to "🧾",
        "icon15" to "💉", "icon16" to "💊", "icon17" to "🎫", "icon19" to "🔑", "icon24" to "📧",
        "icon25" to "👓", "icon26" to "💻", "icon28" to "🔒", "icon29" to "🛡️",
    )
    private val keyToIcon = mapOf(
        "card" to "icon02", "globe" to "icon04", "bank" to "icon05", "flight" to "icon06",
        "note" to "icon08", "car" to "icon11", "badge" to "icon12", "receipt" to "icon14",
        "health" to "icon15", "key" to "icon19", "vpn_key" to "icon19", "email" to "icon24",
        "laptop" to "icon26", "lock" to "icon28", "shield" to "icon29",
    )
    private val emojiToIcon = iconToEmoji.entries.associate { it.value to it.key }

    fun export(vault: Vault): String {
        val w = StringWriter()
        val s = Xml.newSerializer()
        s.setOutput(w)
        s.startDocument("UTF-8", null)
        s.startTag(null, "groups")
        for (g in vault.groups) {
            s.startTag(null, "group")
            s.attribute(null, "title", g.title)
            s.attribute(null, "icon", keyToIcon[g.icon] ?: emojiToIcon[g.icon] ?: g.icon)
            if (g.color.isNotEmpty()) s.attribute(null, "color", g.color)
            for (f in g.fields) {
                s.startTag(null, "groupField")
                s.attribute(null, "title", f.title)
                s.attribute(null, "hidden", f.hidden.toString())
                s.endTag(null, "groupField")
            }
            for (e in vault.entries.filter { it.groupId == g.id }) {
                s.startTag(null, "entry")
                s.attribute(null, "title", e.title)
                s.attribute(null, "notes", e.notes)
                if (e.icon.isNotEmpty()) s.attribute(null, "icon", e.icon)
                if (e.color.isNotEmpty()) s.attribute(null, "color", e.color)
                for (f in e.fields) {
                    s.startTag(null, "field")
                    s.attribute(null, "title", f.title)
                    s.attribute(null, "hidden", f.hidden.toString())
                    s.attribute(null, "value", f.value)
                    s.endTag(null, "field")
                }
                s.endTag(null, "entry")
            }
            s.endTag(null, "group")
        }
        s.endTag(null, "groups")
        s.endDocument()
        return w.toString()
    }

    private class GroupB(val title: String, val icon: String, val color: String = "") {
        val defs = ArrayList<FieldDef>()
        val entries = ArrayList<Entry>()
    }

    data class Result(val vault: Vault, val groupsAdded: Int, val entriesAdded: Int)

    /** Merges the XML into [vault]: groups matched by title, identical entries are skipped. */
    fun import(text: String, vault: Vault): Result {
        val p = Xml.newPullParser()
        p.setInput(StringReader(text))
        val builders = ArrayList<GroupB>()
        var g: GroupB? = null
        var entryTitle = ""
        var entryNotes = ""
        var entryIcon = ""
        var entryColor = ""
        var entryFields: ArrayList<Field>? = null
        var sawRoot = false

        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                fun a(n: String) = p.getAttributeValue(null, n) ?: ""
                when (p.name) {
                    "groups" -> sawRoot = true
                    "group" -> {
                        val raw = a("icon")
                        g = GroupB(
                            a("title").ifBlank { "Imported" },
                            iconToEmoji[raw] ?: raw.ifBlank { "📁" }.let {
                                if (it.startsWith("icon")) "📁" else it
                            },
                            a("color"),
                        )
                        builders += g
                    }
                    "groupField" -> g?.defs?.add(FieldDef(a("title"), a("hidden") == "true"))
                    "entry" -> {
                        entryTitle = a("title")
                        entryNotes = a("notes")
                        entryIcon = a("icon")
                        entryColor = a("color")
                        entryFields = ArrayList()
                    }
                    "field" -> entryFields?.add(Field(a("title"), a("value"), a("hidden") == "true"))
                }
            } else if (ev == XmlPullParser.END_TAG) {
                if (p.name == "entry") {
                    val cur = g
                    val fl = entryFields
                    if (cur != null && fl != null) {
                        cur.entries += Entry(
                            groupId = "",
                            title = entryTitle,
                            notes = entryNotes,
                            fields = fl,
                            icon = entryIcon,
                            color = entryColor,
                        )
                    }
                    entryFields = null
                } else if (p.name == "group") g = null
            }
            ev = p.next()
        }
        if (!sawRoot) throw IllegalArgumentException("Not a Wallet XML file")

        val groups = vault.groups.toMutableList()
        val entries = vault.entries.toMutableList()
        var gAdded = 0
        var eAdded = 0
        for (b in builders) {
            var target = groups.firstOrNull { it.title.equals(b.title, true) }
            if (target == null) {
                target = Group(title = b.title, icon = b.icon, fields = b.defs.toList(), color = b.color)
                groups += target
                gAdded++
            }
            val tg: Group = target
            for (e in b.entries) {
                val dup = entries.any { ex ->
                    ex.groupId == tg.id && ex.title == e.title && ex.notes == e.notes && ex.fields == e.fields
                }
                if (!dup) {
                    entries += e.copy(groupId = tg.id)
                    eAdded++
                }
            }
        }
        return Result(Vault(groups, entries), gAdded, eAdded)
    }
}
