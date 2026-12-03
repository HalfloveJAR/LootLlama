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
        selectedRewardCommand = selectedRewardCommand.replace("%player%", attacker.name)
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), selectedRewardCommand)
        attacker.playSound(attacker.location, Sound.ENTITY_COW_HURT, 2.0F, 2.0F);
        attacker.sendMessage(ChatColor.translateAlternateColorCodes('&', rewardMessage))
    }

    fun grabWinnerAward(attacker: Player, mostHits: Int, playerCount: Int) {

        val randomNumber = (0..3).random()

        if (randomNumber == 0) {
            // TODO: Add legendary loot chance stuff here
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crazycrates give p RareCrate 1 ${attacker.name}")
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "essentials:broadcast &b${attacker.name}&f hit Larry the most times and earned a &l&6Rare Crate Key&r&f (${mostHits} total hits)!")
            for(player: Player in Bukkit.getOnlinePlayers()) {
                player.playSound(player.location, Sound.ENTITY_PLAYER_LEVELUP, 2.0F, 0.0F)
            }
        } else {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crazycrates give p RareCrate 1 ${attacker.name}")
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "essentials:broadcast &b${attacker.name}&f hit Larry the most times and earned a &l&6Rare Crate Key&r&f (${mostHits} total hits)!")
            for(player: Player in Bukkit.getOnlinePlayers()) {
                player.playSound(player.location, Sound.ENTITY_PLAYER_LEVELUP, 2.0F, 0.0F)
            }
        }
    }

    fun grabFinisherAward(player: Player, hits: Int, mostHits: Int) {

        val rareLootOnlineRequirement = Main.instance.config.getInt("rewards.winner.rare-loot-online-requirement", 21)

        when (hits) {
            mostHits -> {
                if (Bukkit.getOnlinePlayers().size >= rareLootOnlineRequirement) {
                    //grabLegendaryKey(player, hits)
                } else {
                    //grabRareKey(player, hits)
                }
            }
            in 35..Int.MAX_VALUE -> {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crazycrates give p VoteCrate 7 ${player.name}")
                player.sendMessage(
                    ChatColor.translateAlternateColorCodes(
                        '&',
                        "&6[&cLarry &7-> &c&lYou&r&6] &fYou hit me &l$hits &r&ftimes and earned &lx7 Vote Crate keys&r&f!"
                    )
                )
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_FLUTE, 2.0F, 2.0F)
            }
            in 15..34 -> {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crazycrates give p VoteCrate 5 ${player.name}")
                player.sendMessage(
                    ChatColor.translateAlternateColorCodes(
                        '&',
                        "&6[&cLarry &7-> &c&lYou&r&6] &fYou hit me &l$hits &r&ftimes and earned &lx5 Vote Crate keys&r&f!"
                    )
                )
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_FLUTE, 2.0F, 1.0F)

            }
            else -> {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crazycrates give p VoteCrate 3 ${player.name}")
                player.sendMessage(
                    ChatColor.translateAlternateColorCodes(
                        '&',
                        "&6[&cLarry &7-> &c&lYou&r&6] &fYou hit me &l$hits &r&ftimes and earned &lx3 Vote Crate key&r&f!"
                    )
                )
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_FLUTE, 2.0F, 0.0F)
            }
        }
    }

}