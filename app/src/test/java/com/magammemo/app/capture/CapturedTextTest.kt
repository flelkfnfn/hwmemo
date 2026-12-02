package com.magammemo.app.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CapturedTextTest {
    @Test
    fun firstLineIsTitleAndRestIsDetail() {
        val captured = CapturedText.parse("[공지] 창직 기말 PRD 제출\r\n\r\n12/9(화) 23:59까지\nPDF만 받습니다")
        assertEquals("[공지] 창직 기말 PRD 제출", captured?.title)
        assertEquals("12/9(화) 23:59까지 PDF만 받습니다", captured?.detail)
    }

    @Test
    fun blankOrNullTextGivesNothing() {
        assertNull(CapturedText.parse(null))
        assertNull(CapturedText.parse("   \n  \n"))
    }

    @Test
    fun longTextIsCut() {
        val captured = CapturedText.parse("가".repeat(150) + "\n" + "나".repeat(300))
        assertEquals(CapturedText.TITLE_MAX, captured?.title?.length)
        assertEquals(CapturedText.DETAIL_MAX, captured?.detail?.length)
    }
}
