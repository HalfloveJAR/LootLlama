package me.halflove.lootllama.managers

import me.halflove.lootllama.Main
import me.halflove.lootllama.commands.LlamaEvent
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender

class CommunityPool(main: Main) {

    val plugin = main

    fun contributeToPool(amount: Int, sender: CommandSender) {
        val currentPoolAmount = plugin.databaseService.getMoneyInPool()
        plugin.databaseService.setMoneyInPool(currentPoolAmount + amount)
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