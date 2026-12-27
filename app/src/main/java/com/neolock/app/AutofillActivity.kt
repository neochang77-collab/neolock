package com.neolock.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.service.autofill.Dataset
import android.text.InputType
import android.view.WindowManager
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.*
import android.widget.Toast
import com.neolock.app.data.Entry
import com.neolock.app.data.VaultStore

/** Unlock with the master password, then choose the item to fill. */
class AutofillActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val target = intent.getStringExtra("target") ?: ""
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 48, 48, 48); fitsSystemWindows = true }
        val label = TextView(this).apply { text = "Fill into: $target"; textSize = 16f }
        val password = EditText(this).apply {
            hint = "Master password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
        }
        val button = Button(this).apply { text = "Unlock" }
        box.addView(label); box.addView(password); box.addView(button)
        setContentView(box)
        button.setOnClickListener {
            val pw = password.text.toString().toCharArray()
            button.isEnabled = false
            Thread {
                val result = runCatching {
                    val (vault, key) = VaultStore(filesDir).open(pw)
                    key.fill(0)
                    vault
                }
                pw.fill(' ')
                runOnUiThread {
                    button.isEnabled = true
                    val vault = result.getOrNull()
                    if (vault == null) password.error = result.exceptionOrNull()?.message ?: "Could not unlock"
                    else {
                        // Items that look related to this app or site come first.
                        val parts = target.lowercase().split('.').filter { it.length > 2 && it !in setOf("com", "www", "android", "app", "org", "net") }
                        val items = vault.entries.sortedWith(compareByDescending<Entry> { e ->
                            val text = (e.title + " " + e.fields.filter { !it.hidden }.joinToString(" ") { it.value }).lowercase()
                            parts.count { it in text }
                        }.thenBy { it.title.lowercase() })
                        box.removeView(password); box.removeView(button)
                        val list = ListView(this)
                        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items.map { it.title })
                        list.setOnItemClickListener { _, _, i, _ -> fill(items[i]) }
                        box.addView(list)
                    }
                }
            }.start()
        }
    }

    @Suppress("DEPRECATION")
    private fun fill(e: Entry) {
        val kinds = intent.getStringArrayExtra("kinds") ?: return
        val ids = intent.getParcelableArrayListExtra<AutofillId>("ids") ?: return
        fun field(vararg names: String) = e.fields.firstOrNull { f -> names.any { f.title.contains(it, true) } }?.value
        val view = RemoteViews(packageName, android.R.layout.simple_list_item_1)
        view.setTextViewText(android.R.id.text1, e.title)
        val set = Dataset.Builder(view)
        var count = 0
        kinds.zip(ids).forEach { (kind, id) ->
            val value = when (kind) {
                "username" -> field("user", "email", "address", "login")
                "password" -> field("password")
                "card" -> field("card number")
                "cvv" -> field("cvv")
                else -> field("expiry")
            }
            if (!value.isNullOrEmpty()) { set.setValue(id, AutofillValue.forText(value)); count++ }
        }
        if (count == 0) { Toast.makeText(this, "That item has nothing to fill here", Toast.LENGTH_SHORT).show(); return }
        setResult(RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, set.build()))
        finish()
    }
}
