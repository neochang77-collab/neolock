package com.neolock.app

import android.app.assist.AssistStructure
import android.content.Intent
import android.os.Bundle
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillContext
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.AutofillService
import android.view.autofill.AutofillId
import android.widget.RemoteViews
import android.util.Log
import com.neolock.app.data.VaultStore
import com.neolock.app.data.Entry

class NeolockAutofillService : AutofillService() {

    private val store by lazy { VaultStore(this.filesDir) }

    override fun onFillRequest(request: FillRequest, cancellationSignal: android.os.CancellationSignal, callback: FillCallback) {
        val context = fillContexts.firstOrNull() ?: run {
            callback.onFailure("No fill context")
            return
        }
        val structure = context.structure
        val focusedId = findFocusedId(structure) ?: run {
            callback.onSuccess(null)
            return
        }

        val response = FillResponse.Builder().build()
        callback.onSuccess(response)
    }

    override fun onSaveRequest(request: android.service.autofill.SaveRequest, callback: SaveCallback) {
        callback.onSuccess()
    }

    private fun findFocusedId(structure: AssistStructure): AutofillId? {
        val nodes = structure.windowNodeCount
        for (i in 0 until nodes) {
            val node = structure.getWindowNodeAt(i)
            val view = node.rootView
            val found = traverse(view)
            if (found != null) return found
        }
        return null
    }

    private fun traverse(view: AssistStructure.ViewNode): AutofillId? {
        if (view.autofillHints?.any { it.contains("password") } == true || view.htmlAttributes?.containsKey("password") == true) {
            return view.autofillId
        }
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i)
            val found = traverse(child)
            if (found != null) return found
        }
        return null
    }
}