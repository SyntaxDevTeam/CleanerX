@file:Suppress("DEPRECATION")

package pl.syntaxdevteam.cleanerx.eventhandler

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.papermc.paper.event.player.AsyncChatEvent
import net.kyori.adventure.text.Component
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.event.player.AsyncPlayerChatEvent
import org.junit.jupiter.api.io.TempDir
import pl.syntaxdevteam.cleanerx.CleanerX
import pl.syntaxdevteam.cleanerx.base.SwearCounter
import pl.syntaxdevteam.cleanerx.base.WordFilter
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatPhraseTest {
    @TempDir
    lateinit var dataDir: File

    private val plugin = mockk<CleanerX>(relaxed = true)
    private val player = mockk<Player>(relaxed = true)
    private val swearCounter = mockk<SwearCounter>(relaxed = true)

    @BeforeTest
    fun setUp() {
        dataDir.resolve("banned_words.yml").writeText("bannedWords:\n  - kurwa mać\n  - idiot\n  - idiot jeden\n")
        dataDir.resolve("whitelist_words.yml").writeText("whitelistWords:\n  - idiot roku\n")
        every { plugin.dataFolder } returns dataDir
        every { plugin.punisherXApi } returns null
        every { plugin.config } returns YamlConfiguration().apply { set("use-punishment", true) }
    }

    private fun send(message: String): String {
        val event = AsyncPlayerChatEvent(true, player, message, mutableSetOf())
        CleanerXChat(plugin, WordFilter(plugin), true, swearCounter, true, false).onLegacyChat(event)
        return event.message
    }

    @Test
    fun `banned phrase is censored and counted once`() {
        assertEquals("no ***** *** dzis", send("no kurwa mać dzis"))
        verify(exactly = 1) { swearCounter.incrementSwearCount(player, 1) }
    }

    @Test
    fun `word and overlapping phrase count as one offense`() {
        assertEquals("***** *****", send("idiot jeden"))
        verify(exactly = 1) { swearCounter.incrementSwearCount(player, 1) }
    }

    @Test
    fun `separate banned words are counted separately`() {
        assertEquals("***** i *****", send("idiot i idiot"))
        verify(exactly = 1) { swearCounter.incrementSwearCount(player, 2) }
    }

    @Test
    fun `whitelisted phrase is neither censored nor counted`() {
        assertEquals("idiot roku", send("idiot roku"))
        verify(exactly = 0) { swearCounter.incrementSwearCount(any(), any()) }
    }

    @Test
    fun `native Paper chat censors a banned phrase and counts it once`() {
        every { plugin.messageHandler.getPlainText(any()) } returns "no kurwa mać dzis"
        val event = mockk<AsyncChatEvent>(relaxed = true)
        every { event.player } returns player
        CleanerXChat(plugin, WordFilter(plugin), true, swearCounter, false, false).onChat(event)
        verify(exactly = 1) { event.message(Component.text("no ***** *** dzis")) }
        verify(exactly = 1) { swearCounter.incrementSwearCount(player, 1) }
    }
}
