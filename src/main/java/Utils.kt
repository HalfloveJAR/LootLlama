import me.halflove.lootllama.Main
import kotlin.random.Random

object Utils {

    fun sendDebug(plugin: Main, message: String) {
        if (plugin.config.getBoolean("debug-log", true))
            plugin.logger.info("[DEBUG] $message")
    }

    fun replaceNumberRanges(input: String, random: Random = Random.Default): String {
        val rangeRegex = Regex("""(?<!\S)(\d+)-(\d+)(?!\S)""")
        return rangeRegex.replace(input) { match ->
            val start = match.groupValues[1].toInt()
            val end = match.groupValues[2].toInt()
            if (start <= end) {
                random.nextInt(start, end + 1).toString()
            } else {
                random.nextInt(end, start + 1).toString()
            }
        }
    }

}