package com.magammemo.app

import android.content.Context
import android.content.Intent
import android.net.Uri

internal object TaskLinks {
    const val SCHEME = "magammemo"
    const val HOST = "task"
    const val ADD = "add"

    fun intent(context: Context, taskId: Long? = null): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("$SCHEME://$HOST/${taskId ?: ADD}"), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}
