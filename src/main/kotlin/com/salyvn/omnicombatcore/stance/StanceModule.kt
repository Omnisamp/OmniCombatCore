package com.salyvn.omnicombatcore.stance

import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.config.StanceDefinition
import com.salyvn.omnicombatcore.util.CombatUtil
import com.salyvn.omnicombatcore.util.TextUtil
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class StanceModule(
    private val plugin: JavaPlugin,
    private val config: CombatCoreConfig
) : Listener {

    private val stancePdcKey = NamespacedKey(plugin, "combat_stance")
    private val attackKey = NamespacedKey(plugin, "stance_attack")
    private val speedKey = NamespacedKey(plugin, "stance_speed")
    private val kbKey = NamespacedKey(plugin, "stance_kb_resist")

    private val activeStances = ConcurrentHashMap<UUID, String>()
    private val swapCooldowns = ConcurrentHashMap<UUID, Long>()

    fun stanceOf(player: Player): StanceDefinition {
        val id = activeStances.computeIfAbsent(player.uniqueId) {
            player.persistentDataContainer.get(stancePdcKey, PersistentDataType.STRING) ?: config.defaultStance
        }
        return config.stance(id) ?: config.defaultStanceDef()
    }

    fun stanceOf(playerId: UUID): StanceDefinition {
        val id = activeStances[playerId] ?: config.defaultStance
        return config.stance(id) ?: config.defaultStanceDef()
    }

    fun swapStance(player: Player, stanceId: String, bypassCooldown: Boolean = false): Boolean {
        if (!config.stancesEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "stances")
            return false
        }
        val def = config.stance(stanceId)
        if (def == null) {
            sendMsg(player, "unknown-stance", "%stance%" to stanceId)
            return false
        }
        val now = System.currentTimeMillis()
        if (!bypassCooldown && !player.hasPermission("omnicombatcore.admin")) {
            val remaining = cooldownRemainingSeconds(swapCooldowns[player.uniqueId] ?: 0L, now)
            if (remaining > 0) {
                sendMsg(player, "stance-cooldown", "%seconds%" to remaining.toString())
                return false
            }
        }
        activeStances[player.uniqueId] = def.id
        swapCooldowns[player.uniqueId] = now + config.stanceSwapCooldownSeconds * 1000L
        player.persistentDataContainer.set(stancePdcKey, PersistentDataType.STRING, def.id)
        applyStanceAttributes(player, def)
        CombatUtil.playSound(player, config.stanceSwapSound, 0.9f, 1.1f)
        sendMsg(player, "stance-set", "%color%" to def.color, "%stance%" to def.displayName)
        return true
    }

    fun refreshAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            player.scheduler.run(plugin, { _ ->
                if (!player.isOnline) return@run
                if (config.stancesEnabled) {
                    applyStanceAttributes(player, stanceOf(player))
                } else {
                    clearModifiers(player)
                }
            }, null)
        }
    }

    fun clearAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            player.scheduler.run(plugin, { _ ->
                if (player.isOnline) clearModifiers(player)
            }, null)
        }
    }

    fun applyStanceAttributes(player: Player, def: StanceDefinition) {
        applyAttr(player, Attribute.ATTACK_DAMAGE, attackKey, def.attackDamage)
        applyAttr(player, Attribute.MOVEMENT_SPEED, speedKey, def.moveSpeed)
        applyAttr(player, Attribute.KNOCKBACK_RESISTANCE, kbKey, def.knockbackResistance)
    }

    fun clearModifiers(player: Player) {
        applyAttr(player, Attribute.ATTACK_DAMAGE, attackKey, 0.0)
        applyAttr(player, Attribute.MOVEMENT_SPEED, speedKey, 0.0)
        applyAttr(player, Attribute.KNOCKBACK_RESISTANCE, kbKey, 0.0)
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        val def = stanceOf(player)
        if (config.stancesEnabled) {
            player.scheduler.run(plugin, { _ ->
                if (player.isOnline) applyStanceAttributes(player, def)
            }, null)
        }
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        clearModifiers(event.player)
        activeStances.remove(event.player.uniqueId)
        swapCooldowns.remove(event.player.uniqueId)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onIncomingDamage(event: EntityDamageEvent) {
        if (!config.stancesEnabled) return
        val player = event.entity as? Player ?: return
        val def = stanceOf(player)
        if (def.damageReduction != 0.0) {
            event.damage = applyDamageReduction(event.damage, def.damageReduction)
        }
    }

    private fun applyAttr(player: Player, attribute: Attribute, key: NamespacedKey, value: Double) {
        val inst = player.getAttribute(attribute) ?: return
        inst.removeModifier(key)
        if (value != 0.0) {
            inst.addModifier(AttributeModifier(key, value, AttributeModifier.Operation.ADD_NUMBER))
        }
    }

    private fun sendMsg(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun cooldownRemainingSeconds(expiresAtMs: Long, nowMs: Long): Long {
            val diff = expiresAtMs - nowMs
            return if (diff <= 0L) 0L else (diff + 999L) / 1000L
        }

        fun applyDamageReduction(rawDamage: Double, reductionFraction: Double): Double {
            val clamped = reductionFraction.coerceIn(-0.5, 0.75)
            return (rawDamage * (1.0 - clamped)).coerceAtLeast(0.0)
        }
    }
}
