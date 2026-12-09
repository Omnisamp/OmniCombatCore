package com.salyvn.omnicombatcore.momentum

import com.salyvn.omnicombatcore.affinity.AffinityModule
import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.config.MomentumTier
import com.salyvn.omnicombatcore.power.CombatPowerModule
import com.salyvn.omnicombatcore.stance.StanceModule
import com.salyvn.omnicombatcore.util.CombatUtil
import com.salyvn.omnicombatcore.util.TextUtil
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

data class MomentumState(
    var points: Int = 0,
    var lastHitAtMs: Long = 0L
)

class MomentumModule(
    private val plugin: JavaPlugin,
    private val config: CombatCoreConfig,
    private val affinity: AffinityModule,
    private val stances: StanceModule,
    private val combatPower: CombatPowerModule
) : Listener {

    private val speedKey = NamespacedKey(plugin, "momentum_speed")
    private val states = ConcurrentHashMap<UUID, MomentumState>()
    private val tickTask = AtomicReference<ScheduledTask?>(null)

    fun start() {
        stop()
        val interval = config.momentumTickIntervalTicks
        val task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, { _ ->
            val now = System.currentTimeMillis()
            val decayStep = ((config.momentumDecayPerSecond * interval) / 20L).toInt().coerceAtLeast(1)
            val idleDelayMs = config.momentumIdleDelaySeconds * 1000L
            for (player in Bukkit.getOnlinePlayers()) {
                player.scheduler.run(plugin, { _ ->
                    if (!player.isOnline) return@run
                    if (!config.momentumEnabled) {
                        applySpeed(player, 0.0)
                        return@run
                    }
                    val state = states[player.uniqueId]
                    if (state != null && state.points > 0) {
                        if (now - state.lastHitAtMs >= idleDelayMs) {
                            state.points = (state.points - decayStep).coerceAtLeast(0)
                        }
                        val tier = tierFor(state.points, config.momentumTiers)
                        applySpeed(player, tier?.speedBonus ?: 0.0)
                        if (config.momentumActionbarEnabled) {
                            sendActionBar(player, state.points, tier?.tier ?: 0)
                        }
                    } else {
                        applySpeed(player, 0.0)
                    }
                }, null)
            }
        }, interval, interval)
        tickTask.set(task)
    }

    fun stop() {
        tickTask.getAndSet(null)?.cancel()
    }

    fun clearAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            player.scheduler.run(plugin, { _ ->
                if (player.isOnline) applySpeed(player, 0.0)
            }, null)
        }
        states.clear()
    }

    fun points(playerId: UUID): Int = states[playerId]?.points ?: 0

    fun currentTier(playerId: UUID): MomentumTier? = tierFor(points(playerId), config.momentumTiers)

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    fun onAttack(event: EntityDamageByEntityEvent) {
        if (!config.momentumEnabled) return
        val attacker = CombatUtil.resolveAttacker(event.damager) as? Player ?: return
        if (event.entity.uniqueId == attacker.uniqueId) return

        val state = states.computeIfAbsent(attacker.uniqueId) { MomentumState() }
        val priorTier = tierFor(state.points, config.momentumTiers)
        if (priorTier != null && priorTier.damageBonus > 0.0) {
            event.damage *= (1.0 + priorTier.damageBonus)
        }

        state.points = (state.points + config.momentumGainPerHit).coerceAtMost(config.momentumMaxPoints)
        state.lastHitAtMs = System.currentTimeMillis()
        val newTier = tierFor(state.points, config.momentumTiers)
        applySpeed(attacker, newTier?.speedBonus ?: 0.0)
        if (config.momentumActionbarEnabled) {
            sendActionBar(attacker, state.points, newTier?.tier ?: 0)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onDamaged(event: EntityDamageEvent) {
        if (!config.momentumEnabled || config.momentumLossOnDamage <= 0) return
        val player = event.entity as? Player ?: return
        val state = states[player.uniqueId] ?: return
        if (state.points <= 0) return
        state.points = (state.points - config.momentumLossOnDamage).coerceAtLeast(0)
        val tier = tierFor(state.points, config.momentumTiers)
        applySpeed(player, tier?.speedBonus ?: 0.0)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        applySpeed(event.player, 0.0)
        states.remove(event.player.uniqueId)
    }

    private fun applySpeed(player: Player, bonus: Double) {
        val inst = player.getAttribute(Attribute.MOVEMENT_SPEED) ?: return
        inst.removeModifier(speedKey)
        if (bonus > 0.0) {
            inst.addModifier(AttributeModifier(speedKey, bonus, AttributeModifier.Operation.ADD_NUMBER))
        }
    }

    private fun sendActionBar(player: Player, points: Int, tierNum: Int) {
        val aff = affinity.elementOf(player).id
        val st = stances.stanceOf(player).id
        val cp = CombatUtil.formatInt(combatPower.calculate(player).total)
        val formatted = formatActionBar(
            config.momentumActionbarFormat,
            aff,
            st,
            points,
            config.momentumMaxPoints,
            tierNum,
            cp
        )
        player.sendActionBar(TextUtil.colorize(formatted))
    }

    companion object {
        fun tierFor(points: Int, tiers: List<MomentumTier>): MomentumTier? {
            var matched: MomentumTier? = null
            for (t in tiers) {
                if (points >= t.minPoints) matched = t
            }
            return matched
        }

        fun formatActionBar(
            template: String,
            affinityId: String,
            stanceId: String,
            points: Int,
            maxPoints: Int,
            tier: Int,
            cpFormatted: String
        ): String {
            return template
                .replace("%affinity%", affinityId)
                .replace("%stance%", stanceId)
                .replace("%points%", points.toString())
                .replace("%max%", maxPoints.toString())
                .replace("%tier%", tier.toString())
                .replace("%cp%", cpFormatted)
        }
    }
}
