package com.magammemo.app.capture

/**
 * 다른 앱에서 받아온 글(카톡 공유, 텍스트 선택 메뉴)을 새 과제 입력값으로 나눈다.
 * 첫 줄은 제목, 나머지는 제출 조건 입력칸에 넣어 사용자가 확인 후 저장한다.
 */
data class CapturedText(val title: String, val detail: String) {
    companion object {
        const val TITLE_MAX = 100
        const val DETAIL_MAX = 200

        fun parse(raw: String?): CapturedText? {
            val lines = raw.orEmpty()
                .replace("\r\n", "\n")
                .split('\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (lines.isEmpty()) return null
            val title = lines.first().take(TITLE_MAX)
            val detail = lines.drop(1).joinToString(" ").take(DETAIL_MAX)
            return CapturedText(title, detail)
        }
    }
}
