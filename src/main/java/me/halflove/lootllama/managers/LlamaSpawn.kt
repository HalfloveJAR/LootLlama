package me.halflove.lootllama.managers

import me.halflove.lootllama.Main
import me.halflove.lootllama.misc.HealthBar
import me.halflove.lootllama.misc.Storage
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.Llama
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.scheduler.BukkitTask
import java.util.UUID

object LlamaSpawn {

    enum class LlamaState {
        INACTIVE,
        SPAWNING,
        ACTIVE
    }

    private val lootLlamaKey = NamespacedKey(Main.instance, "loot_llama")
    private var activeLlamaId: UUID? = null
    private var countdownTask: BukkitTask? = null

    var state: LlamaState = LlamaState.INACTIVE
        private set

    private val llamaColors = listOf(
        Llama.Color.CREAMY,
        Llama.Color.BROWN,
        Llama.Color.GRAY,
        Llama.Color.WHITE
    )

    private val carpets = listOf(
        Material.CYAN_CARPET,
        Material.MAGENTA_CARPET,
        Material.RED_CARPET,
        Material.BLUE_CARPET,
        Material.BROWN_CARPET,
        Material.GREEN_CARPET,
        Material.LIGHT_BLUE_CARPET,
        Material.LIME_CARPET,
        Material.ORANGE_CARPET,
        Material.PINK_CARPET,
        Material.PURPLE_CARPET,
        Material.YELLOW_CARPET,
        Material.WHITE_CARPET,
        Material.GRAY_CARPET,
        Material.BLACK_CARPET
    )

    /**
     * Marks the llama as SPAWNING (semi-active) when a countdown starts.
     * Returns false if a countdown is already running or a llama is already active.
     */
    fun beginSpawning(task: BukkitTask? = null): Boolean {
        if (getCurrentState() != LlamaState.INACTIVE) {
            return false
        }
        countdownTask = task
        state = LlamaState.SPAWNING
        return true
    }

    fun setCountdownTask(task: BukkitTask) {
        countdownTask = task
    }

    /**
     * Syncs and returns the true current state (handles reboots and dead entities).
     */
    fun getCurrentState(): LlamaState {
        if (getActiveLlama() != null) {
            state = LlamaState.ACTIVE
            return LlamaState.ACTIVE
        }
        if (state == LlamaState.SPAWNING && countdownTask != null && !countdownTask!!.isCancelled) {
            return LlamaState.SPAWNING
        }
        state = LlamaState.INACTIVE
        return LlamaState.INACTIVE
    }

    fun getActiveLlama(): Llama? {
        activeLlamaId?.let { id ->
            val entity = Main.instance.server.getEntity(id) as? Llama
            if (entity != null && entity.isValid && !entity.isDead && entity.isLootLlama()) {
                state = LlamaState.ACTIVE
                return entity
            }
            activeLlamaId = null
        }

        val recovered = Main.instance.server.worlds
            .asSequence()
            .flatMap { it.entities.asSequence() }
            .filterIsInstance<Llama>()
            .firstOrNull { it.isValid && !it.isDead && it.isLootLlama() }

        if (recovered != null) {
            activeLlamaId = recovered.uniqueId
            state = LlamaState.ACTIVE
            return recovered
        }

        if (state == LlamaState.ACTIVE) {
            state = LlamaState.INACTIVE
        }
        return null
    }

    fun reset() {
        countdownTask?.cancel()
        countdownTask = null
        activeLlamaId = null
        state = LlamaState.INACTIVE
    }

    fun spawnLlama(): Llama? {
        val existing = getActiveLlama()
        if (existing != null) {
            Main.instance.logger.info("Loot llama already active (${existing.uniqueId}); skipping spawn.")
            return existing
        }

        val location = getSpawnLocation() ?: run {
            Main.instance.logger.warning("Cannot spawn loot llama: configured spawn world is not loaded.")
            reset()
            return null
        }

        val world = location.world ?: run {
            reset()
            return null
        }

        val maxHealth = HealthBar.calcMaxHealth()
        val rawName = Main.instance.config.getString("entity.name") ?: "&c&lL&6&la&e&lr&a&lr&b&ly"

        val llama = (world.spawnEntity(location, EntityType.LLAMA) as Llama).apply {
            markAsLootLlama()
            addPotionEffect(PotionEffect(PotionEffectType.GLOWING, PotionEffect.INFINITE_DURATION, 1, false, false))
            this.maxHealth = maxHealth
            health = maxHealth
            customName = ChatColor.translateAlternateColorCodes('&', rawName)
            isCustomNameVisible = true
            color = llamaColors.random()
            isCarryingChest = true
            isTamed = true
            inventory.decor = ItemStack(carpets.random())
        }

        countdownTask?.cancel()
        countdownTask = null
        activeLlamaId = llama.uniqueId
        state = LlamaState.ACTIVE
        return llama
    }

    fun getSpawnLocation(): Location? {
        val worldName = Storage.data.get("spawn.world")?.toString() ?: return null
        val world = Main.instance.server.getWorld(worldName) ?: return null
        val x = (Storage.data.get("spawn.x") as? Number)?.toDouble() ?: return null
        val y = (Storage.data.get("spawn.y") as? Number)?.toDouble() ?: return null
        val z = (Storage.data.get("spawn.z") as? Number)?.toDouble() ?: return null
        return Location(world, x, y, z)
    }

    private fun Llama.markAsLootLlama() {
        persistentDataContainer.set(lootLlamaKey, PersistentDataType.BYTE, 1)
    }

    fun Entity.isLootLlama(): Boolean {
        return this is Llama && persistentDataContainer.has(lootLlamaKey, PersistentDataType.BYTE)
    }
}