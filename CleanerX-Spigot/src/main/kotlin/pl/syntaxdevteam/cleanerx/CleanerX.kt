package pl.syntaxdevteam.cleanerx

import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin
import pl.syntaxdevteam.cleanerx.api.CleanerXAPI
import pl.syntaxdevteam.cleanerx.base.SwearCounter
import pl.syntaxdevteam.cleanerx.base.WordFilter
import pl.syntaxdevteam.cleanerx.commands.CommandManager
import pl.syntaxdevteam.cleanerx.common.BannedWordsSynchronizer
import pl.syntaxdevteam.cleanerx.common.ConfigHandler
import pl.syntaxdevteam.cleanerx.common.LegacyUpdateSettings
import pl.syntaxdevteam.cleanerx.loader.LibraryLoader
import pl.syntaxdevteam.cleanerx.loader.PluginInitializer
import pl.syntaxdevteam.cleanerx.loader.VersionChecker
import pl.syntaxdevteam.core.SyntaxCore
import pl.syntaxdevteam.core.logging.Logger
import pl.syntaxdevteam.core.manager.PluginManagerX
import pl.syntaxdevteam.core.stats.StatsCollector
import pl.syntaxdevteam.core.update.GitHubSource
import pl.syntaxdevteam.core.update.ModrinthSource
import pl.syntaxdevteam.message.MessageHandler
import java.io.File
import java.util.Locale

class CleanerX : JavaPlugin(), Listener {
    private val fastStatsBridge: FastStatsBridge by lazy {
        FastStatsBridge(this, "f32783ff0554d455034d573bfef0e6c2")
    }

    private lateinit var pluginInitializer: PluginInitializer
    private lateinit var libraryLoader: LibraryLoader

    lateinit var logger: Logger
    lateinit var messageHandler: MessageHandler
    lateinit var pluginsManager: PluginManagerX

    lateinit var configHandler: ConfigHandler
    lateinit var pluginConfig: FileConfiguration
    lateinit var statsCollector: StatsCollector

    lateinit var versionChecker: VersionChecker
    lateinit var wordFilter: WordFilter
    lateinit var swearCounter: SwearCounter
    lateinit var commandManager: CommandManager
    lateinit var api: CleanerXAPI
    lateinit var bannedWordsSynchronizer: BannedWordsSynchronizer
    var punisherXApi: Any? = null
    var lpcMode: Boolean = false
    var flectonePulseMode: Boolean = false
    var flectonePulseFormattingHooked: Boolean = false

    override fun onLoad() {
        libraryLoader = LibraryLoader(this)
        try {
            libraryLoader.loadRuntimeLibraries()
        } catch (exception: Exception) {
            reportError(exception)
            throw exception
        }
    }

    /** roles.yml roles as cleanerx.role.<role> (SyntaxCore role bundles); null while disabled. */
    private var roleBundles: pl.syntaxdevteam.core.permission.RoleBundles? = null

    override fun onEnable() {
        try {
            // SyntaxCore reads the update settings during init, so the old keys must be moved first.
            saveDefaultConfig()
            if (LegacyUpdateSettings.migrate(File(dataFolder, "config.yml"))) {
                reloadConfig()
            }
            SyntaxCore.registerUpdateSources(
                GitHubSource("SyntaxDevTeam/CleanerX"),
                ModrinthSource("zJ4dsnYc")
            )
            SyntaxCore.init(this, versionType = "spigot")
            pluginInitializer = PluginInitializer(this)
            pluginInitializer.onEnable()
            fastStatsBridge.ready()
            roleBundles = pl.syntaxdevteam.core.permission.RoleBundles(this, "cleanerx").also { it.start() }
        } catch (exception: Exception) {
            reportError(exception)
            throw exception
        }
    }

    override fun onDisable() {
        roleBundles?.close()
        roleBundles = null
        fastStatsBridge.shutdown()
        pluginInitializer.onDisable()
    }

    fun reportError(throwable: Throwable) {
        fastStatsBridge.trackError(throwable)
    }

    fun restartMyTask() {
        roleBundles?.reload()
        try {
            messageHandler.reloadMessages()
        } catch (e: Exception) {
            logger.err("${messageHandler.stringMessageToComponent("error", "reload")} ${e.message}")
            reportError(e)
        }

        saveDefaultConfig()
        reloadConfig()
        configHandler = ConfigHandler(this)
        configHandler.verifyAndUpdateConfig()
        wordFilter.reloadFromFiles()
        swearCounter.reloadThresholds()

        try {
            HandlerList.unregisterAll(this as org.bukkit.plugin.Plugin)
            pluginInitializer.registerEvents()
        } catch (ee: Exception) {
            logger.err("An error occurred while reloading the configuration: " + ee.message)
            reportError(ee)
        }
    }

    fun placeholderFix() {
        val lang = config.getString("language")?.lowercase(Locale.getDefault()) ?: "en"
        val langDir = File(dataFolder, "lang")
        val candidates = listOf(
            File(langDir, "messages_$lang.yml"),
            File(langDir, "message_$lang.yml")
        )
        val langFile = candidates.firstOrNull { it.exists() }

        if (langFile == null) {
            logger.err("Language file for $lang not found.")
            return
        }
        try {
            val content = langFile.readText(Charsets.UTF_8)
            val updated = content.replace(Regex("\\{(\\w+)}"), "<$1>")
            langFile.writeText(updated, Charsets.UTF_8)

            logger.success("Converted placeholders in ${langFile.name}.")
        } catch (e: Exception) {
            logger.err("Failed to convert placeholders: ${e.message}")
            reportError(e)
        }
    }
}
