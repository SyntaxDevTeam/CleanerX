package pl.syntaxdevteam.cleanerx.common

import org.bukkit.configuration.file.YamlConfiguration
import java.io.File

/** Moves the update options used by the Spigot edition before 1.5.10 to the `update` section read by SyntaxCore. */
internal object LegacyUpdateSettings {
    private val RENAMED_KEYS = mapOf(
        "checkForUpdates" to "update.check-for-updates",
        "autoDownloadUpdates" to "update.auto-download",
    )

    /** Returns true if [configFile] was changed. Values already set in the `update` section are kept. */
    fun migrate(configFile: File): Boolean {
        val config = YamlConfiguration.loadConfiguration(configFile)
        val oldKeys = RENAMED_KEYS.filterKeys { config.contains(it) }
        if (oldKeys.isEmpty()) {
            return false
        }

        oldKeys.forEach { (oldKey, newKey) ->
            if (!config.contains(newKey)) {
                config.set(newKey, config.get(oldKey))
            }
            config.set(oldKey, null)
        }
        config.save(configFile)
        return true
    }
}
