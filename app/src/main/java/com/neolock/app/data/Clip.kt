package com.neolock.app.data

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle

/** Copies secrets to the clipboard (flagged sensitive) and wipes them after a delay. */
object Clip {
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null
    private var hasOurClip = false

    fun copy(context: Context, label: String, text: String, clearAfterSec: Int) {
        val app = context.applicationContext
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        cm.setPrimaryClip(clip)
        hasOurClip = true
        pending?.let { handler.removeCallbacks(it) }
        pending = null
        if (clearAfterSec > 0) {
            val r = Runnable { clearNow(app) }
            pending = r
            handler.postDelayed(r, clearAfterSec * 1000L)
        }
    }

    fun clearNow(context: Context) {
        pending?.let { handler.removeCallbacks(it) }
        pending = null
        if (!hasOurClip) return
        hasOurClip = false
        val cm = context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        try {
            if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip()
            else cm.setPrimaryClip(ClipData.newPlainText("", ""))
        } catch (_: Exception) {
        }
    }
}
