package me.halflove.lootllama.managers

import me.halflove.lootllama.Main
import me.halflove.lootllama.misc.DropItem
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Sound
import org.bukkit.entity.Llama
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

/*
*
* @author Halflove
*
* https://Halflove.dev
* https://github.com/HalfloveJAR
*
*/

object LlamaAbilities {

    val plugin: Plugin? = Bukkit.getServer().pluginManager.getPlugin("LootLlama")
    var thisStuckCheckID: Int = -1

    fun baby(llama: Llama) {
        for(player: Player in Bukkit.getOnlinePlayers()) {
            if(player.location.world == llama.location.world) {
                if(player.location.distance(llama.location) < 10) {
                    player.playSound(player.location, Sound.ENTITY_WANDERING_TRADER_DRINK_POTION, 2.0F, 1.0F);
                }
            }
        }
        llama.setBaby()
        if (plugin != null) {
            Bukkit.getServer().scheduler.scheduleSyncDelayedTask(plugin, {
                llama.setAdult()
                for(player: Player in Bukkit.getOnlinePlayers()) {
                    if(player.location.world == llama.location.world) {
                        if(player.location.distance(llama.location) < 10) {
                            player.playSound(player.location, Sound.ENTITY_WANDERING_TRADER_DRINK_POTION, 2.0F, 1.0F);
                        }
                    }
                }
            }, 40)
        }
    }

    fun warp(llama: Llama, attacker: Player) {
        if (llama.isAdult) {
            llama.teleport(LlamaSpawn.getSpawnLocation()!!)
        }
        for(player: Player in Bukkit.getOnlinePlayers()) {
            if(player.location.world == llama.location.world) {
                if(player.location.distance(llama.location) < 10) {
                    if (llama.isAdult)
                        player.playSound(player.location, Sound.ENTITY_SHULKER_TELEPORT, 2.0F, 2.0F);
                }
            }
        }
    }

    fun knockback(llama: Llama) {
        for(player: Player in Bukkit.getOnlinePlayers()) {
            if(player.location.world == llama.location.world) {
                if(player.location.distance(llama.location) < 10) {
                    player.velocity = player.location.direction.multiply(-1.1);
                    player.playSound(player.location, Sound.ENTITY_BAT_TAKEOFF, 2.0F, 1.0F);
                }
            }
        }
    }

    fun superSpeed(llama: Llama) {
        for(player: Player in Bukkit.getOnlinePlayers()) {
            if(player.location.world == llama.location.world) {
                if(player.location.distance(llama.location) < 10) {
                    player.playSound(player.location, Sound.ENTITY_EVOKER_CELEBRATE, 2.0F, 2.0F);
                }
            }
        }
        llama.addPotionEffect(PotionEffect(PotionEffectType.SPEED, 150, 3))
    }

    fun rollForReward(attacker: Player) {
        Main.instance.logger.info("Rolling for reward")
        /*val rangeLimit = 3
        val randomNumber = (0..rangeLimit).random()
        if (randomNumber != rangeLimit) return*/
        var selectedRewardCommand = Main.instance.lootTable.random()
        val rewardMessage = Main.instance.config.getString("rewards.normal-loot.message") ?: "&7&oYou pull some loot from Larry's fur! Ouch!"
        selectedRewardCommand = Utils.replaceNumberRanges(selectedRewardCommand)
        selectedRewardCommand = selectedRewardCommand.replace("%player%", attacker.name)
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), selectedRewardCommand)
        attacker.playSound(attacker.location, Sound.ENTITY_COW_HURT, 2.0F, 2.0F);
        attacker.sendMessage(ChatColor.translateAlternateColorCodes('&', rewardMessage))
    }

    fun grabWinnerAward(attacker: Player, mostHits: Int, playerCount: Int, llamaLevel: Int = 1) {
        val playerCountTargetForRareReward = Main.instance.config.getInt("rewards.winner.players-required-for-rare", 21)
        var selectedRewardCommand = ""
        var rewardMessage = ""

        if (playerCount < playerCountTargetForRareReward) {
            selectedRewardCommand = Main.instance.winnerLootTable.random()
            rewardMessage = Main.instance.config.getString("rewards.winner.common-message") ?: "&b%player%&f hit Larry the most times and earned a &ewinner reward&r&f (%hits% total hits)!"
        } else {
            selectedRewardCommand = Main.instance.winnerLootTableRare.random()
            rewardMessage = Main.instance.config.getString("rewards.winner.rare-message") ?: "&b%player%&f hit Larry the most times, and there are 21+ players online- They earned a &6rare winner reward&r&f (%hits% total hits)!"
        }

        rewardMessage = rewardMessage.replace("%player%", attacker.name)
        rewardMessage = rewardMessage.replace("%hits%", mostHits.toString())
        selectedRewardCommand = Utils.replaceNumberRanges(selectedRewardCommand)
        selectedRewardCommand = selectedRewardCommand.replace("%player%", attacker.name)
        selectedRewardCommand = selectedRewardCommand.replace("%hits%", mostHits.toString())

        for (level in llamaLevel downTo 1) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), selectedRewardCommand)
        }
        for(player: Player in Bukkit.getOnlinePlayers()) {
            player.playSound(player.location, Sound.ENTITY_PLAYER_LEVELUP, 2.0F, 0.0F)
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', rewardMessage))
        }
    }

    fun grabFinisherAward(player: Player, hits: Int, llamaLevel: Int = 1) {

        val runnerUpFloor = Main.instance.config.getInt("rewards.runner-up.floor", 35)
        val participationFloor = Main.instance.config.getInt("rewards.participation.floor", 15)
        val participationCeil = Main.instance.config.getInt("rewards.participation.ceil", 34)

        when (hits) {
            in runnerUpFloor..Int.MAX_VALUE -> {
                var runnerUpMessage = Main.instance.config.getString("rewards.runner-up.message") ?: ""
                runnerUpMessage = runnerUpMessage.replace("%hits%", hits.toString())
                runnerUpMessage = runnerUpMessage.replace("%player%", player.name)
                var runnerUpLoot = Utils.replaceNumberRanges(Main.instance.config.getString("rewards.runner-up.loot") ?: "")
                runnerUpLoot = runnerUpLoot.replace("%hits%", hits.toString())
                runnerUpLoot = runnerUpLoot.replace("%player%", player.name)
                for (level in llamaLevel downTo 1) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), runnerUpLoot)
                }
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', runnerUpMessage))
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_FLUTE, 2.0F, 2.0F)
            }
            in participationFloor..participationCeil -> {
                var participationMessage = Main.instance.config.getString("rewards.participation.message") ?: ""
                participationMessage = participationMessage.replace("%hits%", hits.toString())
                participationMessage = participationMessage.replace("%player%", player.name)
                var participationLoot = Utils.replaceNumberRanges(Main.instance.config.getString("rewards.participation.loot") ?: "")
                participationLoot = participationLoot.replace("%hits%", hits.toString())
                participationLoot = participationLoot.replace("%player%", player.name)
                for (level in llamaLevel downTo 1) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), participationLoot)
                }
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', participationMessage))
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_FLUTE, 2.0F, 1.0F)

            }
            else -> {
                var lowEffortMessage = Main.instance.config.getString("rewards.low-effort.message") ?: ""
                lowEffortMessage = lowEffortMessage.replace("%hits%", hits.toString())
                lowEffortMessage = lowEffortMessage.replace("%player%", player.name)
                var lowEffortLoot = Utils.replaceNumberRanges(Main.instance.config.getString("rewards.low-effort.loot") ?: "")
                lowEffortLoot = lowEffortLoot.replace("%hits%", hits.toString())
                lowEffortLoot = lowEffortLoot.replace("%player%", player.name)
                for (level in llamaLevel downTo 1) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), lowEffortLoot)
                }
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', lowEffortMessage))
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_FLUTE, 2.0F, 0.0F)
            }
        }
    }

}