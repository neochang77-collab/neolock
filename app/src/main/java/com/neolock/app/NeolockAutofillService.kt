package com.neolock.app

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Intent
import android.os.CancellationSignal
import android.service.autofill.*
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import android.widget.RemoteViews

/** Offers "Fill with Neolock" on login and card forms. Nothing is decrypted until the person unlocks. */
class NeolockAutofillService : AutofillService() {
    override fun onFillRequest(request: FillRequest, signal: CancellationSignal, callback: FillCallback) {
        val structure = request.fillContexts.last().structure
        val pkg = structure.activityComponent.packageName
        val found = LinkedHashMap<String, AutofillId>()
        var domain = ""
        fun walk(n: AssistStructure.ViewNode) {
            n.webDomain?.let { if (domain.isEmpty()) domain = it }
            val id = n.autofillId
            if (id != null && n.autofillType == View.AUTOFILL_TYPE_TEXT) kind(n)?.let { found.putIfAbsent(it, id) }
            for (i in 0 until n.childCount) walk(n.getChildAt(i))
        }
        for (i in 0 until structure.windowNodeCount) walk(structure.getWindowNodeAt(i).rootViewNode)
        if (found.isEmpty() || pkg == packageName) return callback.onSuccess(null)

        val intent = Intent(this, AutofillActivity::class.java)
            .putExtra("kinds", found.keys.toTypedArray())
            .putParcelableArrayListExtra("ids", ArrayList(found.values))
            .putExtra("target", domain.ifEmpty { pkg })
        val sender = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE,
        ).intentSender
        val view = RemoteViews(packageName, android.R.layout.simple_list_item_1)
        view.setTextViewText(android.R.id.text1, "Fill with Neolock")
        val set = Dataset.Builder(view)
        found.values.forEach { set.setValue(it, null) }
        set.setAuthentication(sender)
        callback.onSuccess(FillResponse.Builder().addDataset(set.build()).build())
    }

    private fun kind(n: AssistStructure.ViewNode): String? {
        val attrs = n.htmlInfo?.attributes?.joinToString(" ") { "${it.first}=${it.second}" } ?: ""
        val s = "${n.autofillHints?.joinToString(" ")} ${n.idEntry} ${n.hint} $attrs".lowercase()
        val type = n.inputType and InputType.TYPE_MASK_VARIATION
        val isText = n.inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
        return when {
            "cvv" in s || "cvc" in s || "securitycode" in s || "cc-csc" in s -> "cvv"
            "cardnumber" in s || "card_number" in s || "cc-number" in s || "creditcardnumber" in s -> "card"
            "expir" in s || "cc-exp" in s -> "expiry"
            "password" in s || isText && (type == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                type == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) -> "password"
            "user" in s || "email" in s || "login" in s -> "username"
            else -> null
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) = callback.onSuccess()
}
