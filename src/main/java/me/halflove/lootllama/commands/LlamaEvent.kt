package me.halflove.lootllama.commands

import me.halflove.lootllama.Main
import me.halflove.lootllama.managers.LlamaAbilities
import me.halflove.lootllama.managers.LlamaSpawn
import me.halflove.lootllama.managers.LlamaSpawn.LlamaState
import me.halflove.lootllama.misc.Storage
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Sound
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitTask

class LlamaEvent : CommandExecutor {

    private fun startCountdown(sender: CommandSender, seconds: Int) {
        val plugin = LlamaAbilities.plugin ?: Main.instance

        // Lock state immediately before scheduling so rapid commands cannot double-trigger
        if (!LlamaSpawn.beginSpawning()) {
            when (LlamaSpawn.getCurrentState()) {
                LlamaState.SPAWNING -> sender.sendMessage("${ChatColor.RED}A Loot Llama countdown is already in progress!")
                LlamaState.ACTIVE -> sender.sendMessage("${ChatColor.RED}A Loot Llama is already active!")
                else -> Unit
            }
            return
        }

        var timeLeft = seconds
        for (player in Bukkit.getOnlinePlayers()) {
            player.playSound(player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 0.0f)
        }
        Bukkit.dispatchCommand(
            Bukkit.getConsoleSender(),
            "essentials:broadcast &fLarry the Loot Llama will spawn at &5/Warp Arena&f in &d$timeLeft seconds&r&f. &nMake some space in your inventory!&r"
        )
        timeLeft--

        var task: BukkitTask? = null
        task = Bukkit.getScheduler().runTaskTimer(plugin, Runnable {
            if (timeLeft > 0) {
                if (timeLeft <= 5 || timeLeft == 10) {
                    val pitch = if (timeLeft <= 5) 1.0f else 0.0f
                    for (player in Bukkit.getOnlinePlayers()) {
                        player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_BIT, 2.0f, pitch)
                    }
                    Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "essentials:broadcast &fA Loot Llama will spawn at &5/Warp Arena&f in &d$timeLeft seconds"
                    )
                }
                timeLeft--
            } else {
                task?.cancel()
                countdownComplete(sender)
            }
        }, 20L, 20L)

        LlamaSpawn.setCountdownTask(task)
    }

    private fun countdownComplete(sender: CommandSender) {
        if (Storage.data.get("spawn.x") == null) {
            sender.sendMessage("Spawn location not defined, try /llama setspawn")
            LlamaSpawn.reset()
            return
        }

        val spawned = LlamaSpawn.spawnLlama()
        if (spawned == null) {
            sender.sendMessage("${ChatColor.RED}Failed to spawn Loot Llama. Check spawn world configuration.")
            return
        }

        Bukkit.broadcastMessage("")
        Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&', "&c♫"))
        Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&', "  &b♫  &e♫  &fA &dLoot Llama &fhas spawned at &6/Warp Arena"))
        Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&', "&a♫   &c♫          &fCome fight him for valuable loot!"))
        Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&', "  &e♫ "))
        Bukkit.broadcastMessage("")

        val plugin = LlamaAbilities.plugin ?: Main.instance
        for (player in Bukkit.getOnlinePlayers()) {
            player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_BIT, 2.0f, 0.0f)
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_BIT, 2.0f, 1.0f)
            }, 2L)
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_BIT, 2.0f, 2.0f)
            }, 4L)
        }
    }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("mcf.admin")) return true

        if (args.isEmpty()) {
            if (Storage.data.get("spawn.x") == null) {
                sender.sendMessage("Spawn location not defined, try /llama setspawn")
                return true
            }

            when (LlamaSpawn.getCurrentState()) {
                LlamaState.SPAWNING -> {
                    sender.sendMessage("${ChatColor.YELLOW}A Loot Llama is already spawning (countdown in progress)!")
                    return true
                }
                LlamaState.ACTIVE -> {
                    sender.sendMessage("${ChatColor.YELLOW}A Loot Llama is already active in the arena!")
                    return true
                }
                LlamaState.INACTIVE -> {
                    val countdownTime = Main.instance.config.getInt("countdown-time", 25)
                    startCountdown(sender, countdownTime)
                    return true
                }
            }
        }

        when (args[0].lowercase()) {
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
                val amount = args[1].toIntOrNull() ?: run {
                    sender.sendMessage("&6Invalid arguments; Usage: /Llama add (number)")
                    return true
                }
                Main.instance.communityPool.contributeToPool(amount, sender)
            }
            else -> {
                commandHelp(sender)
            }
        }

        return true
    }

    private fun commandHelp(sender: CommandSender) {
        sender.sendMessage("Unknown command, valid commands are:")
        sender.sendMessage("/Llama - Spawn a Loot Llama")
        sender.sendMessage("/Llama SetSpawn - Set the Llama spawnpoint")
        sender.sendMessage("/Llama Reload - Reload the configs")
        sender.sendMessage("/Llama CheckActive - Check if a Llama is active")
    }
}