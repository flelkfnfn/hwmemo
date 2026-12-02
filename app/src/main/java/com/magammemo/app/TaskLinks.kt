package com.magammemo.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.magammemo.app.capture.CapturedText

internal object TaskLinks {
    const val SCHEME = "magammemo"
    const val HOST = "task"
    const val ADD = "add"
    const val EXTRA_PREFILL_TITLE = "prefillTitle"
    const val EXTRA_PREFILL_DETAIL = "prefillDetail"

    fun intent(context: Context, taskId: Long? = null, prefill: CapturedText? = null): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("$SCHEME://$HOST/${taskId ?: ADD}"), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .apply {
                if (prefill != null) {
                    putExtra(EXTRA_PREFILL_TITLE, prefill.title)
                    putExtra(EXTRA_PREFILL_DETAIL, prefill.detail)
                }
            }
}
