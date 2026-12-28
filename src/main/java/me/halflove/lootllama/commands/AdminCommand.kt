package me.halflove.lootllama.commands

import me.halflove.lootllama.Main
import me.halflove.lootllama.managers.LlamaSpawn
import me.halflove.lootllama.managers.LlamaSpawn.LlamaState
import me.halflove.lootllama.misc.Storage
import org.bukkit.ChatColor.translateAlternateColorCodes
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class AdminCommand : CommandExecutor {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("mcf.admin")) return true

        if (args.isEmpty()) {
            commandHelp(sender)
            return true
        }

        when (args[0].lowercase()) {
            "spawn" -> {
                LlamaSpawn.triggerLlamaSpawnOrUpgrade(sender)
                return true
            }
            "setspawn" -> {
                val player = sender as? Player ?: run {
                    sender.sendMessage("Only players can set the spawn location.")
                    return true
                }
                Storage.addDataToFile("spawn.world", player.world.name)
                Storage.addDataToFile("spawn.x", player.location.x)
                Storage.addDataToFile("spawn.y", player.location.y)
                Storage.addDataToFile("spawn.z", player.location.z)
                sender.sendMessage("Llama spawn set successfully")
            }
            "reload" -> {
                Main.instance.reloadPlugin()
                sender.sendMessage("Reloaded data files and configurations")
            }
            "checkactive" -> {
                when (LlamaSpawn.getCurrentState()) {
                    LlamaState.ACTIVE -> sender.sendMessage("The Llama is currently ACTIVE: ${LlamaSpawn.getActiveLlama()?.uniqueId}")
                    LlamaState.SPAWNING -> sender.sendMessage("The Llama is currently SPAWNING (countdown in progress)")
                    LlamaState.INACTIVE -> sender.sendMessage("The Llama is currently INACTIVE")
                }
            }
            "add" -> {
                if (args.size < 2) {
                    commandHelp(sender)
                    return true
                }
                val amount = args[1].toDoubleOrNull() ?: run {
                    sender.sendMessage(translateAlternateColorCodes('&', "&6Invalid arguments; Usage: /al add (number)"))
                    return true
                }
                Main.instance.communityPool.contributeToPool(amount, sender)
                val amountInPool = Main.instance.databaseService.getMoneyInPool()
                val poolLimit = Main.instance.config.getInt("community-pool-goal")
                val percentageProgress = "%.1f".format((amount / poolLimit.toFloat())*100)
                sender.sendMessage(translateAlternateColorCodes('&', "&aAdded &f$$amount &ato the community Llama fund."))
                sender.sendMessage(translateAlternateColorCodes('&', "&fThe pool is now at &f$$amountInPool&7/$poolLimit ($percentageProgress%)"))
                return true
            }
            "checkpool" -> {
                val amountInPool = Main.instance.databaseService.getMoneyInPool()
                val poolLimit = Main.instance.config.getInt("community-pool-goal")
                val percentageProgress = "%.1f".format((amountInPool / poolLimit.toFloat())*100)
                sender.sendMessage(translateAlternateColorCodes('&', "&eAmount in Pool: &f$amountInPool&7/$poolLimit ($percentageProgress%)"))
                return true
            }
            "cancel" -> {
                val activeLlama = LlamaSpawn.getActiveLlama()
                if (activeLlama == null) {
                    sender.sendMessage("There is no active llama to cancel!")
                    return true
                }
                LlamaSpawn.state = LlamaState.INACTIVE
                activeLlama.remove()
                Main.instance.events.playerHitCount.clear()
                sender.sendMessage("Removed the currently active Loot Llama")
            }
            else -> {
                commandHelp(sender)
            }
        }

        return true
    }

    private fun commandHelp(sender: CommandSender) {
        sender.sendMessage("Admin Llama valid commands are:")
        sender.sendMessage("/al Spawn - Spawn a Loot Llama")
        sender.sendMessage("/al SetSpawn - Set the Llama spawnpoint")
        sender.sendMessage("/al Reload - Reload the configs")
        sender.sendMessage("/al CheckActive - Check if a Llama is active")
        sender.sendMessage("/al Add (amount) - Add money to the Llama pool")
        sender.sendMessage("/al CheckPool - See how much money is in the pool")
        sender.sendMessage("/al Cancel - Remove and cancel the current Loot Llama")
    }
}