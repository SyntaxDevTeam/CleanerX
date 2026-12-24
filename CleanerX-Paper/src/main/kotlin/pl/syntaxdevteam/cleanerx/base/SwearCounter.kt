package pl.syntaxdevteam.cleanerx.base

import org.bukkit.entity.Player
import pl.syntaxdevteam.cleanerx.CleanerX
import pl.syntaxdevteam.cleanerx.util.SchedulerAdapter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * SwearCounter is responsible for tracking the number of swear words used by players
 * and executing configured commands when certain thresholds are reached.
 *
 * @property plugin The instance of the CleanerX plugin.
 * @constructor Creates an instance of SwearCounter.
 */
class SwearCounter(private val plugin: CleanerX) {
    private val playerSwearCounts = ConcurrentHashMap<UUID, Int>()

    /** Commands by swear count, in ascending order. */
    @Volatile
    private var thresholds: List<Pair<Int, String>> = loadThresholds()

    /**
     * Increments the swear count for a given player by the specified amount.
     * The command of every threshold reached or passed by this increment is executed, lowest first.
     *
     * @param player The player whose swear count is to be incremented.
     * @param swearCount The number of swear words to add to the player's count.
     */
    fun incrementSwearCount(player: Player, swearCount: Int) {
        val playerId = player.uniqueId
        val count = playerSwearCounts.compute(playerId) { _, currentCount ->
            (currentCount ?: 0) + swearCount
        } ?: swearCount

        val previousCount = count - swearCount
        thresholds.forEach { (threshold, command) ->
            if (threshold in (previousCount + 1)..count) {
                val formattedCommand = command.replace("{player}", player.name)
                SchedulerAdapter.runSync(plugin) {
                    plugin.logger.debug("Attempting to send command: $formattedCommand")
                    plugin.server.dispatchCommand(plugin.server.consoleSender, formattedCommand)
                }

            }
        }
    }

    /**
     * Resets the swear count for a given player.
     *
     * @param player The player whose swear count is to be reset.
     */
    fun resetSwearCount(player: Player) {
        plugin.logger.debug("The words counted have been reset")
        playerSwearCounts.remove(player.uniqueId)
    }

    /** Reads the thresholds from the current configuration again. */
    fun reloadThresholds() {
        thresholds = loadThresholds()
    }

    private fun loadThresholds(): List<Pair<Int, String>> {
        val section = plugin.config.getConfigurationSection("swear-word-thresholds") ?: return emptyList()
        return section.getKeys(false).mapNotNull { key ->
            val threshold = key.toIntOrNull()
            val command = section.getString(key)
            if (threshold == null || command == null) {
                plugin.logger.warning("Ignoring invalid entry in swear-word-thresholds: $key")
                null
            } else {
                threshold to command
            }
        }.sortedBy { it.first }
    }
}
