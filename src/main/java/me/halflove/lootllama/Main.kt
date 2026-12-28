package me.halflove.lootllama

import com.j256.ormlite.jdbc.DataSourceConnectionSource
import com.zaxxer.hikari.HikariDataSource
import me.halflove.lootllama.commands.AdminCommand
import me.halflove.lootllama.commands.LlamaCommand
import me.halflove.lootllama.database.DatabaseService
import me.halflove.lootllama.managers.CommunityPool
import me.halflove.lootllama.managers.PapiExpansion
import me.halflove.lootllama.misc.DropItem
import me.halflove.lootllama.misc.Storage
import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import java.sql.SQLException

/*
*
* @author Halflove
*
* https://Halflove.dev
* https://github.com/HalfloveJAR
*
*/

class Main: JavaPlugin() {

    val abilityTable: ArrayList<String> = arrayListOf(); // List of string keys
    val lootTable: ArrayList<String> = arrayListOf(); // List of command strings
    val winnerLootTable: ArrayList<String> = arrayListOf();
    val winnerLootTableRare: ArrayList<String> = arrayListOf();
    lateinit var communityPool: CommunityPool
    lateinit var databaseService: DatabaseService
    lateinit var events: Events
    var econ: Economy? = null
    var papiLoaded: Boolean = false

    override fun onEnable(){
        events = Events()
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            Utils.sendDebug(this, "PlaceholderAPI detected, attempting to setup PAPI placeholders")
            papiLoaded = PapiExpansion(this).register()
        }
        getCommand("adminllama")?.setExecutor(AdminCommand())
        getCommand("lootllama")?.setExecutor(LlamaCommand())
        Bukkit.getPluginManager().registerEvents(events, this)

        saveDefaultConfig()
        Storage.createDataFile(this)

        setupEconomy()
        setupDatabase()
        communityPool = CommunityPool(this);

        DropItem.generateLootTable()
        generateAbilityTable()
        generateLootTable()
        generateWinnerLootTable()
    }

    companion object {
        @JvmStatic lateinit var instance: Main
    }

    init {
        instance = this
    }

    fun reloadPlugin() {
        abilityTable.clear()
        lootTable.clear()
        winnerLootTable.clear()
        winnerLootTableRare.clear()

        instance = this
        reloadConfig()
        Storage.reloadDataFile()
        generateAbilityTable()
        generateLootTable()
        DropItem.generateLootTable()
        generateWinnerLootTable()
    }

    private fun generateAbilityTable() {
        val abilityConfigKeys = config.getConfigurationSection("events.ability-weight")?.getKeys(false).orEmpty()
        for (key in abilityConfigKeys) {
            var abilityWeight = config.getInt("events.ability-weight.$key", 0)
            while (abilityWeight > 0) {
                abilityWeight -= 1
                abilityTable.add(key)
            }
        }
    }

    private fun generateLootTable() {
        val configuredLootCommands = config.getStringList("rewards.normal-loot.loot")
        for (reward in configuredLootCommands) {
            var command = reward.split(";")[0]
            var weight: Int = reward.split(";")[1].toInt()
            while(weight > 0) {
                weight -= 1
                lootTable.add(command)
            }
        }
    }

    private fun generateWinnerLootTable() {
        val configuredCommonLootCommands = config.getStringList("rewards.winner.common-loot")
        for (reward in configuredCommonLootCommands) {
            var command = reward.split(";")[0]
            var weight: Int = reward.split(";")[1].toInt()
            while(weight > 0) {
                weight -= 1
                winnerLootTable.add(command)
            }
        }
        val configuredRareLootCommands = config.getStringList("rewards.winner.rare-loot")
        for (reward in configuredRareLootCommands) {
            var command = reward.split(";")[0]
            var weight: Int = reward.split(";")[1].toInt()
            while(weight > 0) {
                weight -= 1
                winnerLootTableRare.add(command)
            }
        }
    }

    private fun setupDatabase() {
        try {
            if (!dataFolder.exists())
                dataFolder.mkdirs()

            val connectionSource: DataSourceConnectionSource
            val jdbcUrl = "jdbc:sqlite:" + dataFolder.absolutePath + "/lootllama.db"
            val hikariDataSource = HikariDataSource()

            hikariDataSource.jdbcUrl = jdbcUrl
            connectionSource = DataSourceConnectionSource(hikariDataSource, jdbcUrl)
            databaseService = DatabaseService(connectionSource, this)
        } catch (ex: SQLException) {
            ex.printStackTrace()
            logger.severe("Critical Failure! Failed to connect to the database! " + ex.message)
            logger.severe(ex.stackTrace.contentToString())
            logger.severe("Loot Llama cannot run without a database; Shutting down...")
            Bukkit.getPluginManager().disablePlugin(this)
        }
    }

    private fun setupEconomy(): Boolean {
        if (server.pluginManager.getPlugin("Vault") == null) {
            return false
        }
        val rsp = server.servicesManager.getRegistration(
            Economy::class.java
        ) ?: return false
        econ = rsp.provider
        return true
    }

}