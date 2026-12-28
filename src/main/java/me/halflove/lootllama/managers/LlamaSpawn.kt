package me.halflove.lootllama.managers

import me.halflove.lootllama.Main
import me.halflove.lootllama.misc.HealthBar
import me.halflove.lootllama.misc.Storage
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.ChatColor.translateAlternateColorCodes
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.command.CommandSender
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

    val lootLlamaKey = NamespacedKey(Main.instance, "loot_llama")
    private var activeLlamaId: UUID? = null
    private var countdownTask: BukkitTask? = null

    var state: LlamaState = LlamaState.INACTIVE
        private set

    var spawningLlamaLevel = 1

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

    fun triggerLlamaSpawnOrUpgrade(sender: CommandSender) {
        if (Storage.data.get("spawn.x") == null) {
            sender.sendMessage("Spawn location not defined, try /llama setspawn")
            return
        }

        when (getCurrentState()) {
            LlamaState.SPAWNING -> {
                sender.sendMessage("${ChatColor.YELLOW}A Loot Llama is already spawning (countdown in progress)!")
                upgradeActiveLlama()
            }
            LlamaState.ACTIVE -> {
                sender.sendMessage("${ChatColor.YELLOW}A Loot Llama is already active in the arena!")
                upgradeActiveLlama()
            }
            LlamaState.INACTIVE -> {
                val countdownTime = Main.instance.config.getInt("countdown-time", 25)
                startCountdown(sender, countdownTime)
            }
        }
    }

    private fun upgradeActiveLlama() {
        if (getCurrentState() == LlamaState.SPAWNING) {
            val healthUpgradeIncrements = Main.instance.config.getInt("entity.health-per-powerup", 40)
            HealthBar.bonusHealthFromPowerup += healthUpgradeIncrements
            spawningLlamaLevel += 1
            Bukkit.broadcastMessage(translateAlternateColorCodes('&', "&6&lA Loot Llama powerup was activated! &r&eLarry will spawn with &f$healthUpgradeIncrements extra health &eand give &fmore completion rewards!"))
        } else {
            val activeLlama = getActiveLlama() ?: throw IllegalStateException("Could not find an active Llama not found")
            val healthUpgradeIncrements = Main.instance.config.getInt("entity.health-per-powerup", 40)
            val currentLlamaLevel = activeLlama.persistentDataContainer.get(lootLlamaKey, PersistentDataType.INTEGER) ?: 1
            val nextLlamaLevel = currentLlamaLevel + 1

            activeLlama.markAsLootLlama(nextLlamaLevel)

            val newHealth = HealthBar.calcMaxHealth() + (healthUpgradeIncrements * nextLlamaLevel)
            Utils.sendDebug(Main.instance, "Upgrading Llama to level $nextLlamaLevel")
            activeLlama.getAttribute(Attribute.MAX_HEALTH)?.baseValue = newHealth
            activeLlama.health = newHealth
            activeLlama.getAttribute(Attribute.SCALE)?.baseValue = ((spawningLlamaLevel - 1).toDouble() * 0.25) + 1
            Bukkit.broadcastMessage(translateAlternateColorCodes('&', "&6&lA Loot Llama powerup was activated! &r&eLarry now has &f$newHealth &ehealth &eand will give &fmore completion rewards!"))
        }
    }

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
            Utils.sendDebug(Main.instance, "New Llama spawning with level $spawningLlamaLevel")
            getAttribute(Attribute.SCALE)?.baseValue = ((spawningLlamaLevel - 1).toDouble() * 0.25) + 1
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

    private fun Llama.markAsLootLlama(llamaLevel: Int = 1) {
        var finalLlamaLevel = maxOf(llamaLevel, spawningLlamaLevel)
        persistentDataContainer.set(lootLlamaKey, PersistentDataType.INTEGER, finalLlamaLevel)
        spawningLlamaLevel = finalLlamaLevel
        Utils.sendDebug(Main.instance, "Marked the Loot Llama entity as level $finalLlamaLevel")
    }

    fun Entity.isLootLlama(): Boolean {
        return this is Llama && persistentDataContainer.has(lootLlamaKey, PersistentDataType.INTEGER)
    }

    private fun startCountdown(sender: CommandSender, seconds: Int) {
        val plugin = LlamaAbilities.plugin ?: Main.instance

        // Lock state immediately before scheduling so rapid commands cannot double-trigger
        if (!beginSpawning()) {
            when (getCurrentState()) {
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

        setCountdownTask(task)
    }

    private fun countdownComplete(sender: CommandSender) {
        if (Storage.data.get("spawn.x") == null) {
            sender.sendMessage("Spawn location not defined, try /llama setspawn")
            reset()
            return
        }

        val spawned = spawnLlama()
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
            player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_CHIME, 2.0f, 1f)
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_CHIME, 2.0f, 1f)
            }, 2L)
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_CHIME, 2.0f, 1f)
            }, 4L)
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_CHIME, 2.0f, 2f)
            }, 6L)
        }
    }
}