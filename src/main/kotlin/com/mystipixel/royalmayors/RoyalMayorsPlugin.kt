package com.mystipixel.royalmayors

import com.mystipixel.royalcommon.storage.DbExecutor
import com.mystipixel.royalcommon.storage.MainThread
import com.mystipixel.royalcommon.storage.ServerId
import com.mystipixel.royalmayors.command.Commands
import com.mystipixel.royalmayors.config.Content
import com.mystipixel.royalmayors.config.Settings
import com.mystipixel.royalmayors.election.ElectionService
import com.mystipixel.royalmayors.election.Office
import com.mystipixel.royalmayors.gui.Menus
import com.mystipixel.royalmayors.hooks.EconGuardBridge
import com.mystipixel.royalmayors.hooks.MayorsExpansion
import com.mystipixel.royalmayors.hooks.Placeholders
import com.mystipixel.royalmayors.integrity.AddressCheck
import com.mystipixel.royalmayors.integrity.Eligibility
import com.mystipixel.royalmayors.integrity.IpHasher
import com.mystipixel.royalmayors.perk.Elements
import com.mystipixel.royalmayors.perk.MinionHook
import com.mystipixel.royalmayors.perk.PerkLayer
import com.mystipixel.royalmayors.storage.Database
import com.mystipixel.royalmayors.storage.Store
import com.mystipixel.royalmayors.util.Durations
import com.mystipixel.royalmayors.util.Messages
import com.willfp.eco.core.placeholder.PlayerPlaceholder
import com.willfp.libreforge.loader.LibreforgePlugin
import com.willfp.libreforge.loader.configs.ConfigCategory
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File
import java.io.IOException
import java.nio.file.Path
import java.sql.SQLException
import java.time.Duration

/**
 * RoyalMayors entry point. Seasonal elections: players choose a mayor, whose perks apply to everyone
 * for the term. The election core is plain Java; this class and the perk package are the libreforge glue.
 */
class RoyalMayorsPlugin : LibreforgePlugin() {

    @Volatile
    private var settings: Settings? = null
    private val content by lazy { Content(logger) }
    private var messages: Messages? = null
    private var menus: Menus? = null
    private var controller: MayorController? = null
    private var database: Database? = null
    private var dbExecutor: DbExecutor? = null
    private var service: ElectionService? = null
    private val econGuard by lazy { EconGuardBridge(logger) }
    private val eligibility by lazy { Eligibility(econGuard, logger) }
    private val addressCheck by lazy { AddressCheck(logger) }
    private var papiRegistered = false

    override fun loadConfigCategories(): List<ConfigCategory> = emptyList()

    fun settings(): Settings = settings!!
    fun content(): Content = content
    fun messages(): Messages = messages!!
    fun menus(): Menus = menus!!
    fun controller(): MayorController? = controller

    override fun handleEnable() {
        copyDefaults()
        loadFiles()

        // elements first: perk files may use them and are compiled right after
        Elements.register()

        val storage = YamlConfiguration.loadConfiguration(File(dataFolder, "config.yml")).getConfigurationSection("storage")
        val serverId = try {
            ServerId.resolve(storage?.getString("server-id", "") ?: "", dataFolder.toPath())
        } catch (e: IOException) {
            logger.severe("Could not read or write the server id file: ${e.message}. Disabling RoyalMayors.")
            server.pluginManager.disablePlugin(this)
            return
        }
        val db = try {
            Database.open(dataFolder, storage, logger)
        } catch (e: SQLException) {
            logger.severe("Could not open the database: ${e.message}. Disabling RoyalMayors.")
            server.pluginManager.disablePlugin(this)
            return
        }
        this.database = db
        val executor = DbExecutor("RoyalMayors", MainThread.bukkit(this), logger)
        this.dbExecutor = executor
        val electionService = try {
            ElectionService(Store(db), executor, serverId, logger, { settings() }, { content },
                { name -> server.pluginManager.getPlugin(name) != null })
        } catch (e: SQLException) {
            logger.severe("Could not prepare the election tables: ${e.message}. Disabling RoyalMayors.")
            server.pluginManager.disablePlugin(this)
            return
        }
        this.service = electionService

        val menus = Menus(this)
        this.menus = menus
        menus.load()

        val controller = MayorController(this, electionService, executor, eligibility, addressCheck)
        this.controller = controller

        val commands = Commands(this)
        for (name in listOf("mayor", "election", "mayoradmin")) {
            getCommand(name)?.let {
                it.setExecutor(commands)
                it.tabCompleter = commands
            }
        }
        server.pluginManager.registerEvents(controller, this)
        server.pluginManager.registerEvents(menus, this)

        val placeholders = Placeholders(this)
        for (id in Placeholders.IDS) {
            PlayerPlaceholder(this, id) { player -> placeholders.resolve(player, id) ?: "" }.register()
        }
        if (server.pluginManager.isPluginEnabled("PlaceholderAPI")) {
            papiRegistered = MayorsExpansion(this, placeholders).register()
        }

        PerkLayer.register(this)
        // other plugins (EcoMinions) finish enabling after us; hook them a tick later
        server.scheduler.runTask(this, Runnable {
            MinionHook.init(logger)
            PerkLayer.compile(this, content)
            controller.start()
        })
        logger.info("RoyalMayors enabled with ${content.candidates().size} candidates and ${content.perks().size} perks.")
    }

    override fun handleReload() {
        // eco calls this from /<plugin> reload paths; keep it the same as /mayoradmin reload
        if (controller != null) {
            reloadAll()
        }
    }

    /** Re-reads every file. A broken file keeps its last good version. */
    fun reloadAll() {
        loadFiles()
        menus?.load()
        if (controller != null) {
            PerkLayer.compile(this, content)
            controller?.pollSoon()
        }
    }

    private fun loadFiles() {
        val file = File(dataFolder, "config.yml")
        val yaml = YamlConfiguration()
        try {
            yaml.load(file)
            settings = Settings(yaml, logger)
            logger.info("Election reminders: " + settings!!.reminders.joinToString(", ") { Durations.format(it) }
                .ifEmpty { "none" })
        } catch (e: Exception) {
            if (settings == null) {
                logger.severe("config.yml has an error (${e.message}); using the defaults until it is fixed.")
                settings = Settings(YamlConfiguration(), logger)
            } else {
                logger.severe("config.yml has an error (${e.message}); keeping the last good settings.")
            }
        }
        messages = Messages.load(this, logger)
        content.load(dataFolder) { name -> server.pluginManager.getPlugin(name) != null }
        eligibility.load(settings())
        loadKey()
    }

    private fun loadKey() {
        val name = settings().keyFile
        val path: Path = if (File(name).isAbsolute) File(name).toPath() else File(dataFolder, name).toPath()
        try {
            addressCheck.setHasher(IpHasher.fromFile(path))
        } catch (e: Exception) {
            addressCheck.setHasher(null)
            logger.severe("Could not read the address key file $path (${e.message}); the per-address cap is off.")
        }
    }

    // Writes the bundled files the first time. Never overwrites a file the server already has. The sample
    // candidates and perks are only written when their folders do not exist yet, so deleting one sticks.
    private fun copyDefaults() {
        for (path in listOf("config.yml", "messages.yml", "gui.yml")) {
            if (!File(dataFolder, path).exists()) {
                saveResource(path, false)
            }
        }
        val firstRun = !File(dataFolder, "candidates").exists() && !File(dataFolder, "perks").exists()
        if (!firstRun) {
            return
        }
        val index = getResource("bundled-content.txt") ?: return
        index.bufferedReader().useLines { lines ->
            for (line in lines.map { it.trim() }.filter { it.endsWith(".yml") }) {
                if (getResource(line) != null) {
                    saveResource(line, false)
                }
            }
        }
    }

    override fun handleDisable() {
        controller?.stop()
        PerkLayer.clear()
        Office.set(Office.EMPTY)
        dbExecutor?.let { executor ->
            val report = executor.shutdown(Duration.ofSeconds(10))
            if (!report.drained()) {
                logger.warning("Database work left at shutdown: ${report.leftOver()}")
            }
        }
        // after the queue drained, so a queued tick cannot take the lease again
        service?.releaseLease()
        database?.close()
        if (papiRegistered) {
            try {
                MayorsExpansion(this, Placeholders(this)).unregister()
            } catch (ignored: Exception) {
            }
        }
    }
}
