package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.AlbumId
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumSelectionStoreTest {
    @Test
    fun `选择记录序列化后保持名称和顺序`() {
        val selections = listOf(
            AlbumSelection(AlbumId(7L), "AI｜智能体\n课程"),
            AlbumSelection(AlbumId(-9L), "产品课"),
        )

        val decoded = AlbumSelectionCodec.decode(AlbumSelectionCodec.encode(selections))

        assertEquals(selections, decoded)
    }

    @Test
    fun `损坏的选择记录会被安全忽略`() {
        val decoded = AlbumSelectionCodec.decode("broken\n1|***")

        assertEquals(emptyList<AlbumSelection>(), decoded)
    }
}
