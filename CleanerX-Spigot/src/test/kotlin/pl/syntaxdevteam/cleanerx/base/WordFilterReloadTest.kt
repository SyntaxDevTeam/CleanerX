package pl.syntaxdevteam.cleanerx.base

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.io.TempDir
import pl.syntaxdevteam.cleanerx.CleanerX
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WordFilterReloadTest {
    @TempDir
    lateinit var dataDir: File

    private lateinit var wordFilter: WordFilter

    @BeforeTest
    fun setUp() {
        writeLists(banned = "idiot", allowed = "idiotyzm")
        val plugin = mockk<CleanerX>(relaxed = true)
        every { plugin.dataFolder } returns dataDir
        wordFilter = WordFilter(plugin)
    }

    private fun writeLists(banned: String, allowed: String) {
        dataDir.resolve("banned_words.yml").writeText("bannedWords:\n  - $banned\n")
        dataDir.resolve("whitelist_words.yml").writeText("whitelistWords:\n  - $allowed\n")
    }

    @Test
    fun `word removed from the whitelist is censored immediately`() {
        assertFalse(wordFilter.containsBannedWord("idiotyzm"))
        assertTrue(wordFilter.removeWhitelistWord("idiotyzm"))
        assertTrue(wordFilter.containsBannedWord("idiotyzm"))
    }

    @Test
    fun `reloadFromFiles applies manually edited lists`() {
        writeLists(banned = "debil", allowed = "debilny")
        wordFilter.reloadFromFiles()
        assertFalse(wordFilter.containsBannedWord("idiot"))
        assertTrue(wordFilter.containsBannedWord("debil"))
        assertFalse(wordFilter.containsBannedWord("debilny"))
    }
}
