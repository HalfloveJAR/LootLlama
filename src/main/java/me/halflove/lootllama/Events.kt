package me.halflove.lootllama

import me.halflove.lootllama.managers.LlamaAbilities
import me.halflove.lootllama.managers.LlamaSpawn
import me.halflove.lootllama.managers.LlamaSpawn.isLootLlama
import org.bukkit.Bukkit
import org.bukkit.entity.EntityType
import org.bukkit.entity.Llama
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.persistence.PersistentDataType

/*
*
* @author Halflove
*
* https://Halflove.dev
* https://github.com/HalfloveJAR
*
*/

class Events: Listener {

    private var playerHitCount = hashMapOf<Player, Int>()

    @EventHandler(priority = EventPriority.HIGHEST)
    fun hitLlama(event: EntityDamageByEntityEvent) {
        if (event.entityType == EntityType.LLAMA && event.damager is Player) {
            if(LlamaSpawn.getActiveLlama() == event.entity && event.cause == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {

                val player = event.damager as Player
                val abilityChance: Int = Main.instance.config.getInt("events.ability-chance", 8)

                if (!playerHitCount.containsKey(player)) {
                    playerHitCount[player] = 1
                } else {
                    playerHitCount[player] = playerHitCount[player]!! + 1
                }

                // itemDrop function handles its own drop rate logic
                // DropItem.itemDrop(event.entity.location)

                val randomNumber = (0..abilityChance).random()
                if(randomNumber == 0) {
                    Main.instance.logger.info("Successful event roll")
                    val randomAbility = Main.instance.abilityTable.random()
                    when (randomAbility) {
                        "baby" -> LlamaAbilities.baby(event.entity as Llama)
                        "super-speed" -> LlamaAbilities.superSpeed(event.entity as Llama)
                        "knockback" -> LlamaAbilities.knockback(event.entity as Llama)
                        "warp" -> LlamaAbilities.warp(event.entity as Llama, event.damager as Player)
                        "grab-loot" -> LlamaAbilities.rollForReward(event.damager as Player)
                        "grab-key" -> return // Unused for now
                    }
                }
                event.damage = 1.0
            }
        }
    }

    @EventHandler
    fun damageLlama(event: EntityDamageEvent) {
        if (event.entityType == EntityType.LLAMA) {
            if(LlamaSpawn.getActiveLlama() == event.entity && event.cause != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
                event.isCancelled = true
            }
        }
    }

    @EventHandler
    fun clickLlama(event: PlayerInteractEntityEvent) {
        if(event.rightClicked.type == EntityType.LLAMA && event.player.location.world?.name == "world") {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun deathLlama(event: EntityDeathEvent) {
        val llama = event.entity as? Llama ?: return
        if (!llama.isLootLlama()) return

        val llamaLevel = llama.persistentDataContainer.get(LlamaSpawn.lootLlamaKey, PersistentDataType.INTEGER) ?: 1
        val result = playerHitCount.toList().sortedBy { (_, value) -> value}
        val playerWithMostHits = result[result.size-1].first
        val mostHits = result[result.size-1].second

        event.drops.clear()

        for(player: Player in Bukkit.getOnlinePlayers()) {
            if (playerHitCount.containsKey(player) && player != playerWithMostHits) {
                LlamaAbilities.grabFinisherAward(player, playerHitCount[player]!!, llamaLevel)
            }
        }

        LlamaAbilities.grabWinnerAward(playerWithMostHits, mostHits, Bukkit.getOnlinePlayers().size, llamaLevel)
        playerHitCount.clear()
    }

    @EventHandler
    fun hurtLlama(event: EntityDamageEvent) {
        if(event.entityType == EntityType.LLAMA && LlamaSpawn.getActiveLlama() == event.entity) {
            if (event.entity.location.y < LlamaSpawn.getSpawnLocation()!!.y - 38) {
                event.entity.teleport(LlamaSpawn.getSpawnLocation()!!)
            }
            if(event.cause == EntityDamageEvent.DamageCause.FIRE) {
                event.isCancelled = true
            }
        }
    }

}