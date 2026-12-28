package me.halflove.lootllama.commands

import me.halflove.lootllama.Main
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.ChatColor.translateAlternateColorCodes
import org.bukkit.OfflinePlayer
import org.bukkit.Sound
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class LlamaCommand : CommandExecutor {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("lootllama.use")) return true

        if (args.isEmpty()) {
            commandHelp(sender)
            return true
        }

        when(args[0].lowercase()) {
            "add" -> {
                if (args.size < 2) {
                    commandHelp(sender)
                    return true
                }
                val amount: Double = args[1].toDoubleOrNull() ?: run {
                    commandHelp(sender)
                    return true
                }

                if (sender !is Player) {
                    sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&4You must be a player to run this command!"))
                    return true
                }

                // Economy checks and balance withdrawal
                val playerBalance = Main.instance.econ!!.getBalance(sender as OfflinePlayer)
                if (playerBalance < amount) {
                    sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cYou don't have enough money to do that!"))
                    sender.playSound(sender.location, Sound.BLOCK_NOTE_BLOCK_BIT, 2.0f, 0.0f)
                    return true
                }
                Main.instance.econ?.withdrawPlayer(sender as OfflinePlayer, amount)

                Main.instance.communityPool.contributeToPool(amount, sender)
                val amountInPool = Main.instance.databaseService.getMoneyInPool()
                val poolLimit = Main.instance.config.getInt("community-pool-goal")
                val percentageProgress = "%.1f".format((amountInPool / poolLimit.toFloat())*100)
                sender.sendMessage(translateAlternateColorCodes('&', "&aAdded &f$$amount &ato the community Llama fund."))
                sender.sendMessage(translateAlternateColorCodes('&', "&fThe pool is now at &f$${"%.2f".format(amountInPool)}&7/$poolLimit ($percentageProgress%)"))
                sender.playSound(sender.location, Sound.BLOCK_CHAIN_PLACE, 2.0f, 2.0f)
                return true
            }
            else -> {
                commandHelp(sender)
                return true
            }
        }
    }

    private fun commandHelp(sender: CommandSender) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&eTry using, &6/Llama add (amount) &eto contribute to the community Llama fund."))
        if (sender is Player) sender.playSound(sender.location, Sound.BLOCK_NOTE_BLOCK_BIT, 2.0f, 0.0f)
    }

}