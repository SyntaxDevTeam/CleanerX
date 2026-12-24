package pl.syntaxdevteam.cleanerx.base

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.bukkit.Bukkit
import org.bukkit.Server
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitScheduler
import pl.syntaxdevteam.cleanerx.CleanerX
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SwearCounterTest {
    private val commands = mutableListOf<String>()
    private val plugin = mockk<CleanerX>(relaxed = true)
    private val player = mockk<Player> {
        every { uniqueId } returns UUID.randomUUID()
        every { name } returns "Steve"
    }

    @BeforeTest
    fun setUp() {
        mockkStatic(Bukkit::class)
        val scheduler = mockk<BukkitScheduler>(relaxed = true)
        every { Bukkit.getScheduler() } returns scheduler
        every { scheduler.runTask(any<Plugin>(), any<Runnable>()) } answers {
            secondArg<Runnable>().run()
            mockk(relaxed = true)
        }
        val server = mockk<Server>(relaxed = true)
        every { plugin.server } returns server
        every { server.dispatchCommand(any(), capture(commands)) } returns true
        useThresholds("15" to "ban {player}", "5" to "warn {player}", "10" to "mute {player}")
    }

    @AfterTest
    fun tearDown() = unmockkStatic(Bukkit::class)

    private fun useThresholds(vararg thresholds: Pair<String, String>) {
        val config = YamlConfiguration()
        thresholds.forEach { (count, command) -> config.set("swear-word-thresholds.$count", command) }
        every { plugin.config } returns config
    }

    @Test
    fun `threshold jumped over by one message still runs its command`() {
        val counter = SwearCounter(plugin)
        counter.incrementSwearCount(player, 4)
        counter.incrementSwearCount(player, 2)
        assertEquals(listOf("warn Steve"), commands)
    }

    @Test
    fun `every threshold passed by one message runs in ascending order`() {
        SwearCounter(plugin).incrementSwearCount(player, 12)
        assertEquals(listOf("warn Steve", "mute Steve"), commands)
    }

    @Test
    fun `a passed threshold does not run again until the counter is reset`() {
        val counter = SwearCounter(plugin)
        counter.incrementSwearCount(player, 5)
        counter.incrementSwearCount(player, 1)
        assertEquals(listOf("warn Steve"), commands)

        counter.resetSwearCount(player)
        counter.incrementSwearCount(player, 5)
        assertEquals(listOf("warn Steve", "warn Steve"), commands)
    }

    @Test
    fun `reloadThresholds applies edited thresholds`() {
        val counter = SwearCounter(plugin)
        useThresholds("2" to "kick {player}")
        counter.reloadThresholds()
        counter.incrementSwearCount(player, 5)
        assertEquals(listOf("kick Steve"), commands)
    }

    @Test
    fun `threshold that is not a number is ignored`() {
        useThresholds("many" to "ban {player}", "1" to "warn {player}")
        SwearCounter(plugin).incrementSwearCount(player, 1)
        assertEquals(listOf("warn Steve"), commands)
    }
}
