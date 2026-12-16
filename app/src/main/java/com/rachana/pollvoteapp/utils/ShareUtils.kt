package com.rachana.pollvoteapp.utils

import android.content.Context
import android.content.Intent

/** Opens the Android share sheet with plain text. */
fun Context.shareText(text: String, chooserTitle: String = "Share poll") {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(send, chooserTitle))
}
