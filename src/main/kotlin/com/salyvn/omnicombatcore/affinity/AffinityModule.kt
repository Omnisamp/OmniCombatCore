package com.salyvn.omnicombatcore.affinity

import com.salyvn.omnicombatcore.config.AffinityDefinition
import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.util.CombatUtil
import com.salyvn.omnicombatcore.util.TextUtil
import org.bukkit.NamespacedKey
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class AffinityModule(
    private val plugin: JavaPlugin,
    private val config: CombatCoreConfig
) : Listener {

    private val affinityKey = NamespacedKey(plugin, "elemental_affinity")
    private val cache = ConcurrentHashMap<UUID, String>()

    fun elementOf(entity: LivingEntity): AffinityDefinition {
        if (entity is Player) {
            val cached = cache[entity.uniqueId]
            if (cached != null) return config.affinity(cached) ?: config.defaultAffinityDef()
        }
        val stored = entity.persistentDataContainer.get(affinityKey, PersistentDataType.STRING)
        if (!stored.isNullOrBlank()) {
            val def = config.affinity(stored)
            if (def != null) {
                if (entity is Player) cache[entity.uniqueId] = def.id
                return def
            }
        }
        return config.defaultAffinityDef()
    }

    fun elementOf(playerId: UUID): AffinityDefinition {
        val id = cache[playerId] ?: config.defaultElement
        return config.affinity(id) ?: config.defaultAffinityDef()
    }

    fun setAffinity(player: Player, elementId: String): Boolean {
        if (!config.affinityEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "affinity")
            return false
        }
        val def = config.affinity(elementId)
        if (def == null) {
            sendMsg(player, "unknown-affinity", "%affinity%" to elementId)
            return false
        }
        cache[player.uniqueId] = def.id
        player.persistentDataContainer.set(affinityKey, PersistentDataType.STRING, def.id)
        sendMsg(player, "affinity-set", "%color%" to def.color, "%affinity%" to def.displayName)
        return true
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val def = elementOf(event.player)
        cache[event.player.uniqueId] = def.id
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        cache.remove(event.player.uniqueId)
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    fun onDamage(event: EntityDamageByEntityEvent) {
        if (!config.affinityEnabled) return
        val attacker = CombatUtil.resolveAttacker(event.damager) ?: return
        val defender = event.entity as? LivingEntity ?: return

        val atkEl = elementOf(attacker)
        val defEl = elementOf(defender)
        val mult = matchupMultiplier(atkEl, defEl, config.affinityStrongMultiplier, config.affinityWeakMultiplier)
        if (mult != 1.0) {
            event.damage = (event.damage * mult).coerceAtLeast(0.0)
        }
        if (atkEl.id != "NEUTRAL") {
            val particle = CombatUtil.parseParticle(atkEl.particleName)
            val count = if (mult > 1.0) 14 else 6
            defender.world.spawnParticle(particle, defender.location.clone().add(0.0, 1.1, 0.0), count, 0.35, 0.35, 0.35, 0.04)
        }
    }

    private fun sendMsg(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun matchupMultiplier(
            attacker: AffinityDefinition,
            defender: AffinityDefinition,
            strongMult: Double,
            weakMult: Double
        ): Double {
            val defId = defender.id.uppercase(Locale.ROOT)
            if (attacker.strongAgainst.isNotBlank() && attacker.strongAgainst.equals(defId, ignoreCase = true)) {
                return strongMult
            }
            if (attacker.weakAgainst.isNotBlank() && attacker.weakAgainst.equals(defId, ignoreCase = true)) {
                return weakMult
            }
            return 1.0
        }
    }
}
