package com.hghub.pluginfinder.ui

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.hghub.pluginfinder.R

/** 成人内容二次确认（仅当次会话有效，每次启动重新确认）。 */
object AdultGate {

    fun confirm(activity: AppCompatActivity, onUnlock: () -> Unit) {
        AlertDialog.Builder(activity)
            .setTitle(R.string.adult_title)
            .setMessage(R.string.adult_confirm_msg)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.adult_confirm_ok) { _, _ -> onUnlock() }
            .show()
    }
}
