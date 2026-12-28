package com.xnotes.clone

import com.xnotes.settings.ExplorerSortKey
import org.junit.Test
import org.junit.Assert.assertEquals

class CloneLayoutTest {
    @Test
    fun gridColumnsStayWithinProvisionalBounds() {
        assertEquals(2, cloneGridColumns(0))
        assertEquals(2, cloneGridColumns(299))
        assertEquals(2, cloneGridColumns(300))
        assertEquals(3, cloneGridColumns(450))
        assertEquals(4, cloneGridColumns(600))
        assertEquals(4, cloneGridColumns(1200))
    }

    @Test
    fun textSizeCyclesWithoutReachingZero() {
        assertEquals(16, cloneNextTextSize(12))
        assertEquals(20, cloneNextTextSize(16))
        assertEquals(24, cloneNextTextSize(20))
        assertEquals(12, cloneNextTextSize(24))
        assertEquals(12, cloneNextTextSize(32))
    }

    @Test
    fun previewSortCycleHandlesExistingSizeSortExplicitly() {
        assertEquals(ExplorerSortKey.MODIFIED, cloneNextSortKey(ExplorerSortKey.NAME))
        assertEquals(ExplorerSortKey.CREATED, cloneNextSortKey(ExplorerSortKey.MODIFIED))
        assertEquals(ExplorerSortKey.NAME, cloneNextSortKey(ExplorerSortKey.CREATED))
        assertEquals(ExplorerSortKey.NAME, cloneNextSortKey(ExplorerSortKey.SIZE))
    }
}
