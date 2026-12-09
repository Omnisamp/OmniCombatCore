package com.salyvn.omnicombatcore.update

import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.util.TextUtil
import org.bukkit.Bukkit
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.java.JavaPlugin
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

class UpdateChecker(
    private val plugin: JavaPlugin,
    private val config: CombatCoreConfig
) : Listener {

    @Volatile
    var latestVersion: String? = null
        private set

    val currentVersion: String = plugin.pluginMeta.version
    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build()
    private val versionNumberRegex = Regex("\"version_number\"\\s*:\\s*\"([^\"]+)\"")

    fun checkAsync() {
        if (!config.updateCheckerEnabled) return
        Bukkit.getAsyncScheduler().runNow(plugin) { _ ->
            val found = fetchModrinthLatest() ?: fetchSpigotLatest()
            if (found != null) {
                latestVersion = found
                if (found != currentVersion) {
                    plugin.logger.info("A new OmniCombatCore version is available: $found (current: $currentVersion).")
                }
            }
        }
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        if (!config.updateCheckerEnabled || !config.notifyOpsOnJoin) return
        val latest = latestVersion ?: return
        if (latest == currentVersion) return
        val player = event.player
        if (!player.hasPermission("omnicombatcore.admin")) return
        val msg = config.prefix() + config.message("update-available")
            .replace("%latest%", latest)
            .replace("%current%", currentVersion)
        player.sendMessage(TextUtil.colorize(msg))
    }

    private fun fetchModrinthLatest(): String? {
        val slug = config.modrinthSlug
        if (slug.isBlank()) return null
        return runCatching {
            val request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.modrinth.com/v2/project/$slug/version"))
                .timeout(Duration.ofSeconds(6))
                .header("User-Agent", "SalyVn/OmniCombatCore/$currentVersion")
                .GET()
                .build()
            val response = http.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) return null
            versionNumberRegex.find(response.body())?.groupValues?.get(1)
        }.getOrNull()
    }

    private fun fetchSpigotLatest(): String? {
        val resourceId = config.spigotResourceId
        if (resourceId <= 0) return null
        return runCatching {
            val request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.spigotmc.org/legacy/update.php?resource=$resourceId"))
                .timeout(Duration.ofSeconds(6))
                .GET()
                .build()
            val response = http.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) return null
            response.body().trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
