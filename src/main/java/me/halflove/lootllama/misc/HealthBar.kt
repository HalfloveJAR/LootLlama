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

    // Get the current max health at a specific moment in time
    fun calcMaxHealth(): Double {
        var hp: Double = 0.0
        for(player in Bukkit.getOnlinePlayers()){
            hp += healthPerPlayer
        }
        if (hp > maxNaturalHealth) return maxNaturalHealth;
        return hp
    }

}