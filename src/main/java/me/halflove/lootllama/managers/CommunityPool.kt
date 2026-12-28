package me.halflove.lootllama.managers

import me.halflove.lootllama.Main
import org.bukkit.Bukkit
import org.bukkit.ChatColor.translateAlternateColorCodes
import org.bukkit.command.CommandSender

class CommunityPool(main: Main) {

    val plugin = main

    fun contributeToPool(amount: Double, sender: CommandSender) {
        val currentPoolAmount = plugin.databaseService.getMoneyInPool()
        val newAmount = currentPoolAmount + amount
        plugin.databaseService.setMoneyInPool(newAmount)

        val poolLimit = Main.instance.config.getInt("community-pool-goal")
        val percentageProgress = "%.1f".format((newAmount / poolLimit.toFloat())*100)
        if (amount >= (poolLimit * 0.1)) {
            Bukkit.broadcastMessage(
                translateAlternateColorCodes(
                    '&',
                    "&eThe Loot Llama community fund is now at &6$${"%.2f".format(newAmount)}&e/$poolLimit &7($percentageProgress%)"
                )
            )
        }

        checkIfPoolGoalReached()
    }

    private fun checkIfPoolGoalReached() {
        val currentPoolAmount = plugin.databaseService.getMoneyInPool()
        val configuredPoolLimit = plugin.config.getInt("community-pool-goal")
        if (currentPoolAmount >= configuredPoolLimit) {
            plugin.databaseService.setMoneyInPool(currentPoolAmount - configuredPoolLimit)
            LlamaSpawn.triggerLlamaSpawnOrUpgrade(Bukkit.getConsoleSender())
        }
    }

}