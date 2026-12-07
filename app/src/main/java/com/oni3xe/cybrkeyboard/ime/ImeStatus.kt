package com.oni3xe.cybrkeyboard.ime

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class ImeStatus(val enabled: Boolean, val selected: Boolean)

/**
 * [imeIds] is every string the system might use for this keyboard (short and full component names).
 * Selected counts only when the keyboard is also enabled.
 */
fun imeStatus(imeIds: Set<String>, enabledIds: Iterable<String>, selectedId: String?): ImeStatus {
    val enabled = enabledIds.any { it in imeIds }
    val selected = enabled && selectedId != null && selectedId in imeIds
    return ImeStatus(enabled = enabled, selected = selected)
}

fun readImeStatus(context: Context): ImeStatus = runCatching {
    val name = ComponentName(context, CybrInputMethodService::class.java)
    val ids = setOf(name.flattenToShortString(), name.flattenToString())
    val imm = context.getSystemService(InputMethodManager::class.java)
    val enabled = imm?.enabledInputMethodList?.map { it.id }.orEmpty()
    val selected = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    imeStatus(ids, enabled, selected)
}.getOrDefault(ImeStatus(enabled = false, selected = false))

fun openInputMethodSettings(context: Context): Boolean = runCatching {
    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    true
}.getOrDefault(false)

fun showInputMethodPicker(context: Context): Boolean {
    val imm = context.getSystemService(InputMethodManager::class.java) ?: return false
    return runCatching {
        imm.showInputMethodPicker()
        true
    }.getOrDefault(false)
}
