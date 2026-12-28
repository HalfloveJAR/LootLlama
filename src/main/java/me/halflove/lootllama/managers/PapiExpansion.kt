package me.halflove.lootllama.managers

import me.clip.placeholderapi.expansion.PlaceholderExpansion
import me.halflove.lootllama.Main
import org.bukkit.OfflinePlayer

class PapiExpansion(main: Main) : PlaceholderExpansion() {

    private val plugin = main

    override fun getIdentifier(): String {
        return plugin.description.name
    }

    override fun getAuthor(): String {
        return "Halflove"
    }

    override fun getVersion(): String {
        return plugin.description.version
    }

    override fun persist(): Boolean {
        return true // This is required or else PlaceholderAPI will unregister the Expansion on reload
    }

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        return if (params.equals("current_pool", ignoreCase = true)) {
            "%.2f".format(plugin.databaseService.getMoneyInPool())
        } else if (params.equals("pool_limit", ignoreCase = true)) {
            "${plugin.config.getInt("community-pool-goal")}"
        } else if (params.equals("percentage", ignoreCase = true)) {
            val goal = plugin.config.getInt("community-pool-goal")
            val moneyInPool = plugin.databaseService.getMoneyInPool()
            val percentageProgress = "%.1f".format((moneyInPool / goal.toFloat())*100)
            percentageProgress
        } else null
    }
}