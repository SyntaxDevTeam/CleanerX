package pl.syntaxdevteam.cleanerx

import dev.faststats.ErrorTracker
import dev.faststats.Metrics
import dev.faststats.bukkit.BukkitContext
import org.bukkit.plugin.java.JavaPlugin

/** FastStats statistics and error reports. Without the library the plugin works as usual. */
class FastStatsBridge(
    private val plugin: JavaPlugin,
    private val token: String
) {
    private val session = lazy(::start)

    fun ready() {
        session.value?.ready()
    }

    fun shutdown() {
        if (session.isInitialized()) session.value?.shutdown()
    }

    fun trackError(throwable: Throwable) {
        session.value?.trackError(throwable)
    }

    private fun start(): Session? {
        val cause = try {
            return Session(plugin, token)
        } catch (exception: Exception) {
            exception
        } catch (error: LinkageError) {
            // The library is missing or its API is different.
            error
        }
        plugin.logger.warning("FastStats is unavailable, metrics disabled: ${cause::class.java.simpleName}: ${cause.message}")
        return null
    }

    /** The only class that uses the library, so a missing library cannot stop the plugin. */
    private class Session(plugin: JavaPlugin, token: String) {
        private val tracker: ErrorTracker = ErrorTracker.contextAware()
        private val context: BukkitContext = BukkitContext.Factory(plugin, token)
            .errorTrackerService(tracker)
            .metrics(Metrics.Factory::create)
            .create()

        fun ready() = context.ready()

        fun shutdown() = context.shutdown()

        fun trackError(throwable: Throwable) {
            tracker.trackError(throwable)
        }
    }
}
