package me.halflove.lootllama.misc

import me.halflove.lootllama.Main
import org.bukkit.Bukkit

/*
*
* @author Halflove
*
* https://Halflove.dev
* https://github.com/HalfloveJAR
*
*/

object HealthBar {

    val healthPerPlayer = Main.instance.config.getDouble("entity.health-per-player", 15.0)
    val maxNaturalHealth = Main.instance.config.getDouble("entity.max-natural-health", 220.0)
    // Bonus health is only used when a llama spawn/upgrade is triggered while a llama is already in the spawning state
    // Otherwise bonus health is applied when the spawn/upgrade is triggered
    var bonusHealthFromPowerup: Int = 0

    // Get the current max health at a specific moment in time
    fun calcMaxHealth(): Double {
        var hp: Double = Bukkit.getOnlinePlayers().size * healthPerPlayer
        if (hp > maxNaturalHealth) return maxNaturalHealth;
        val finalHp = hp + bonusHealthFromPowerup
        bonusHealthFromPowerup = 0
        return finalHp
    }

}