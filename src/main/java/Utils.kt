import me.halflove.lootllama.Main

object Utils {

    fun sendDebug(plugin: Main, message: String) {
        if (plugin.config.getBoolean("debug-log", true))
            plugin.logger.info("[DEBUG] $message")
    }

}