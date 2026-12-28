package me.halflove.lootllama.database

import com.j256.ormlite.dao.Dao
import com.j256.ormlite.dao.DaoManager
import com.j256.ormlite.jdbc.DataSourceConnectionSource
import com.j256.ormlite.table.DatabaseTableConfig
import com.j256.ormlite.table.TableUtils
import me.halflove.lootllama.Main
import java.sql.SQLException

class DatabaseService(connectionSource: DataSourceConnectionSource, main: Main) {

    val plugin = main;
    val localConnectionSource = connectionSource;
    private lateinit var serverDataDao: Dao<ServerData, Int>;

    init {
        try {
            val config = DatabaseTableConfig<ServerData>()
            config.dataClass = ServerData::class.java
            config.tableName = plugin.config.getString("sql.server-data-table-name") ?: "loot_llama_server_data"
            TableUtils.createTableIfNotExists(connectionSource, config)
            serverDataDao = DaoManager.createDao(connectionSource, config)

            getOrCreateServerData()
        } catch (e: SQLException) {
            e.printStackTrace()
        }
    }

    // Close existing database connection
    fun close() {
        localConnectionSource.close()
        Utils.sendDebug(plugin, "Closed existing SQL database connection ($localConnectionSource)")
    }

    fun getOrCreateServerData(): ServerData? {
        return try {
            val existing = serverDataDao.queryForId(ServerData.DEFAULT_ID)
            if (existing != null) {
                existing
            } else {
                val defaults = ServerData().apply {
                    moneyInPool = 0.0
                    totalLlamaCompletions = 0
                }
                serverDataDao.createIfNotExists(defaults)
            }
        } catch (e: SQLException) {
            e.printStackTrace()
            null
        }
    }

    fun getMoneyInPool(): Double {
        try {
            val serverData = getOrCreateServerData() ?: return 0.0
            return serverData.moneyInPool
        } catch (e: SQLException) {
            e.printStackTrace()
            return 0.0
        }
    }

    fun setMoneyInPool(amount: Double) {
        try {
            val serverData = getOrCreateServerData() ?: return
            serverData.moneyInPool = amount
            serverDataDao.update(serverData)
        } catch (e: SQLException) {
            e.printStackTrace()
        }
    }


}