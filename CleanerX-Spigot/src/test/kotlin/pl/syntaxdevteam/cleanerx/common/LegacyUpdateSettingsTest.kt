package pl.syntaxdevteam.cleanerx.common

import org.bukkit.configuration.file.YamlConfiguration
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegacyUpdateSettingsTest {
    @TempDir
    lateinit var dir: File

    private fun configFile(text: String) = dir.resolve("config.yml").apply { writeText(text) }

    @Test
    fun `old keys are moved to the update section with their values`() {
        val file = configFile("checkForUpdates: false\nautoDownloadUpdates: true\nlanguage: PL\n")
        assertTrue(LegacyUpdateSettings.migrate(file))

        val config = YamlConfiguration.loadConfiguration(file)
        assertFalse(config.getBoolean("update.check-for-updates", true))
        assertTrue(config.getBoolean("update.auto-download", false))
        assertFalse(config.contains("checkForUpdates"))
        assertFalse(config.contains("autoDownloadUpdates"))
        assertEquals("PL", config.getString("language"))
    }

    @Test
    fun `existing update settings win over old keys`() {
        val file = configFile("checkForUpdates: false\nupdate:\n  check-for-updates: true\n")
        assertTrue(LegacyUpdateSettings.migrate(file))
        assertTrue(YamlConfiguration.loadConfiguration(file).getBoolean("update.check-for-updates", false))
    }

    @Test
    fun `config without old keys is left untouched`() {
        val text = "# comment\nupdate:\n    check-for-updates: true\n"
        val file = configFile(text)
        assertFalse(LegacyUpdateSettings.migrate(file))
        assertEquals(text, file.readText())
    }

    @Test
    fun `bundled config uses the keys read by SyntaxCore`() {
        val config = YamlConfiguration.loadConfiguration(File("src/main/resources/config.yml"))
        assertEquals(
            setOf("check-for-updates", "auto-download", "hangar", "github", "modrinth"),
            config.getConfigurationSection("update")?.getKeys(false)
        )
        assertFalse(config.contains("checkForUpdates"))
        assertFalse(config.contains("autoDownloadUpdates"))
    }
}
