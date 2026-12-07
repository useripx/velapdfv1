package com.njagakneai.velapdf.domain.changelog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppChangelogProviderTest {

    @Test
    fun `shouldShowWhatsNew returns true only once when lastSeenVersionCode is behind currentVersionCode`() {
        assertTrue(AppChangelogProvider.shouldShowWhatsNew(lastSeenVersionCode = 0, currentVersionCode = 8))
        assertTrue(AppChangelogProvider.shouldShowWhatsNew(lastSeenVersionCode = 7, currentVersionCode = 8))
        assertFalse(AppChangelogProvider.shouldShowWhatsNew(lastSeenVersionCode = 8, currentVersionCode = 8))
        assertFalse(AppChangelogProvider.shouldShowWhatsNew(lastSeenVersionCode = Int.MAX_VALUE, currentVersionCode = 8))
    }

    @Test
    fun `latestEntryFor includes Auto-Archiving and FTS4 highlights`() {
        val latest = AppChangelogProvider.latestEntryFor(12)
        assertTrue(latest.quoteOfTheDay?.contains("Calvin Butler") == true)
        assertTrue(latest.highlights.any { it.contains("Share Target", ignoreCase = true) })
        assertTrue(AppChangelogProvider.entries.size >= 5)
    }
}
