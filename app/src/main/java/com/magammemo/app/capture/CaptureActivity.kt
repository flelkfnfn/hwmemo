package com.magammemo.app.capture

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.magammemo.app.TaskLinks

/**
 * 화면 없이 바로 닫히는 중계 화면.
 * - 카톡 등에서 "공유 → 마감메모" (ACTION_SEND)
 * - 글자를 길게 눌러 선택한 뒤 메뉴의 "마감메모에 추가" (ACTION_PROCESS_TEXT)
 * 로 받은 글을 앱의 새 과제 입력창으로 넘긴다.
 */
class CaptureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = when (intent?.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            else -> null
        }
        val captured = CapturedText.parse(text)
        startActivity(
            TaskLinks.intent(this, prefill = captured).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }
}
