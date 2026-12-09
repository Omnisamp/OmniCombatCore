package com.salyvn.omnicombatcore.streak

import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.config.KillStreakMilestone
import com.salyvn.omnicombatcore.hook.VaultEconomyHook
import com.salyvn.omnicombatcore.util.TextUtil
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class StreakRecord(
    var current: Int = 0,
    var best: Int = 0
)

class KillStreakModule(
    private val plugin: JavaPlugin,
    private val config: CombatCoreConfig,
    private val economyHook: VaultEconomyHook
) : Listener {

    private val records = ConcurrentHashMap<UUID, StreakRecord>()
    private val recentKills = ConcurrentHashMap<String, Long>()
    private val dataFile = File(plugin.dataFolder, "data/killstreaks.yml")
    private val ioLock = Any()

    fun loadAsync() {
        Bukkit.getAsyncScheduler().runNow(plugin) { _ ->
            synchronized(ioLock) {
                if (!dataFile.exists()) return@synchronized
                val yml = YamlConfiguration.loadConfiguration(dataFile)
                val sec = yml.getConfigurationSection("players") ?: return@synchronized
                for (rawUuid in sec.getKeys(false)) {
                    val uuid = runCatching { UUID.fromString(rawUuid) }.getOrNull() ?: continue
                    val current = sec.getInt("$rawUuid.current", 0).coerceAtLeast(0)
                    val best = sec.getInt("$rawUuid.best", current).coerceAtLeast(current)
                    records[uuid] = StreakRecord(current, best)
                }
            }
        }
    }

    fun saveAsync() {
        val snapshot = records.entries.associate { it.key.toString() to (it.value.current to it.value.best) }
        Bukkit.getAsyncScheduler().runNow(plugin) { _ ->
            writeSnapshot(snapshot)
        }
    }

    fun shutdown() {
        val snapshot = records.entries.associate { it.key.toString() to (it.value.current to it.value.best) }
        writeSnapshot(snapshot)
    }

    fun currentStreak(playerId: UUID): Int = records[playerId]?.current ?: 0

    fun bestStreak(playerId: UUID): Int = records[playerId]?.best ?: 0

    fun setStreak(player: Player, count: Int) {
        val clamped = count.coerceAtLeast(0)
        val rec = records.computeIfAbsent(player.uniqueId) { StreakRecord() }
        rec.current = clamped
        if (clamped > rec.best) rec.best = clamped
        saveAsync()
        val milestone = config.killstreakMilestones[clamped]
        if (milestone != null) {
            triggerMilestone(player, milestone)
        }
    }

    @EventHandler
    fun onPlayerDeath(event: PlayerDeathEvent) {
        if (!config.killstreakEnabled) return
        val victim = event.player

        if (config.resetStreakOnDeath) {
            val victimRec = records[victim.uniqueId]
            if (victimRec != null && victimRec.current > 0) {
                val ended = victimRec.current
                victimRec.current = 0
                saveAsync()
                val msg = config.prefix() + config.message("streak-ended").replace("%count%", ended.toString())
                victim.sendMessage(TextUtil.colorize(msg))
            }
        }

        val killer = victim.killer ?: return
        if (killer.uniqueId == victim.uniqueId) return

        val now = System.currentTimeMillis()
        val pairKey = "${killer.uniqueId}:${victim.uniqueId}"
        val lastKillAt = recentKills[pairKey] ?: 0L
        if (!canCountKill(lastKillAt, now, config.antiFarmCooldownSeconds * 1000L)) {
            return
        }
        recentKills[pairKey] = now

        val rec = records.computeIfAbsent(killer.uniqueId) { StreakRecord() }
        rec.current += 1
        if (rec.current > rec.best) rec.best = rec.current
        saveAsync()

        val milestone = config.killstreakMilestones[rec.current]
        if (milestone != null) {
            triggerMilestone(killer, milestone)
        }
    }

    private fun triggerMilestone(player: Player, milestone: KillStreakMilestone) {
        if (milestone.money > 0.0) {
            economyHook.deposit(player, milestone.money)
        }
        if (config.broadcastMilestones && milestone.broadcast.isNotBlank()) {
            val line = config.prefix() + milestone.broadcast
                .replace("%player%", player.name)
                .replace("%kills%", milestone.kills.toString())
                .replace("%title%", milestone.title)
            val comp = TextUtil.colorize(line)
            for (online in Bukkit.getOnlinePlayers()) {
                online.sendMessage(comp)
            }
        }
        if (milestone.commands.isNotEmpty()) {
            val playerName = player.name
            Bukkit.getGlobalRegionScheduler().run(plugin) { _ ->
                for (raw in milestone.commands) {
                    val cmd = raw.replace("%player%", playerName).replace("%kills%", milestone.kills.toString())
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd)
                }
            }
        }
    }

    private fun writeSnapshot(snapshot: Map<String, Pair<Int, Int>>) {
        synchronized(ioLock) {
            runCatching {
                dataFile.parentFile?.mkdirs()
                val yml = YamlConfiguration()
                for ((uuid, pair) in snapshot) {
                    yml.set("players.$uuid.current", pair.first)
                    yml.set("players.$uuid.best", pair.second)
                }
                val tmp = File(dataFile.parentFile, dataFile.name + ".tmp")
                yml.save(tmp)
                try {
                    Files.move(tmp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(tmp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            }.onFailure {
                plugin.logger.warning("Failed to save killstreak data: ${it.message}")
            }
        }
    }

    companion object {
        fun canCountKill(lastKillAtMs: Long, nowMs: Long, antiFarmWindowMs: Long): Boolean {
            if (antiFarmWindowMs <= 0L || lastKillAtMs <= 0L) return true
            return (nowMs - lastKillAtMs) >= antiFarmWindowMs
        }
    }
}
