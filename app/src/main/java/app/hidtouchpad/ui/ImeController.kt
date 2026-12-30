package app.hidtouchpad.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

object ImeController {
    fun show(field: View) {
        field.isFocusable = true
        field.isFocusableInTouchMode = true
        field.requestFocus()
        val activity = field.context.findActivity()
        val window = activity?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, field)
                .show(WindowInsetsCompat.Type.ime())
        }
        val imm = field.context.getSystemService(InputMethodManager::class.java)
        imm?.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT)
        field.post {
            field.requestFocus()
            imm?.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT)
            if (window != null) {
                WindowCompat.getInsetsController(window, field)
                    .show(WindowInsetsCompat.Type.ime())
            }
        }
    }

    fun hide(anchor: View) {
        val activity = anchor.context.findActivity()
        val focused = activity?.currentFocus ?: anchor.findFocus() ?: anchor
        focused.clearFocus()
        anchor.clearFocus()
        activity?.window?.decorView?.clearFocus()
        val window = activity?.window
        val tokenView = focused.takeIf { it.windowToken != null } ?: anchor
        if (window != null) {
            WindowCompat.getInsetsController(window, tokenView)
                .hide(WindowInsetsCompat.Type.ime())
        }
        val imm = anchor.context.getSystemService(InputMethodManager::class.java)
        val token = tokenView.windowToken ?: anchor.windowToken ?: window?.decorView?.windowToken
        if (token != null) {
            imm?.hideSoftInputFromWindow(token, 0)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
