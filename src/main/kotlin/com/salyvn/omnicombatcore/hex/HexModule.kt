package com.salyvn.omnicombatcore.hex

import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.util.CombatUtil
import com.salyvn.omnicombatcore.util.TextUtil
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.lang.ref.WeakReference
import java.util.EnumMap
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.atomic.AtomicReference

enum class HexType(val displayName: String) {
    BLEED("Bleed"),
    WEAKEN("Weaken"),
    MARK("Mark")
}

data class HexStack(
    val type: HexType,
    val stacks: Int,
    val expiresAtMs: Long
)

class HexModule(
    private val plugin: JavaPlugin,
    private val config: CombatCoreConfig
) : Listener {

    val draughtKey = NamespacedKey(plugin, "cleanse_draught")
    private val activeHexes = ConcurrentHashMap<UUID, ConcurrentHashMap<HexType, HexStack>>()
    private val trackedEntities = ConcurrentHashMap<UUID, WeakReference<LivingEntity>>()
    private val tickTask = AtomicReference<ScheduledTask?>(null)

    fun start() {
        stop()
        val interval = config.hexTickIntervalTicks
        val task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, { _ ->
            if (!config.hexCursesEnabled) {
                activeHexes.clear()
                trackedEntities.clear()
                return@runAtFixedRate
            }
            val now = System.currentTimeMillis()
            val ids = activeHexes.keys.toList()
            for (entityId in ids) {
                val map = activeHexes[entityId] ?: continue
                map.entries.removeIf { it.value.expiresAtMs <= now }
                if (map.isEmpty()) {
                    activeHexes.remove(entityId)
                    trackedEntities.remove(entityId)
                    continue
                }
                val bleed = map[HexType.BLEED] ?: continue
                val entity = trackedEntities[entityId]?.get()
                if (entity == null || !entity.isValid || entity.isDead) {
                    activeHexes.remove(entityId)
                    trackedEntities.remove(entityId)
                    continue
                }
                val bleedDamage = bleed.stacks * config.hexBleedDamagePerStack
                if (bleedDamage > 0.0) {
                    entity.scheduler.run(plugin, { _ ->
                        if (entity.isValid && !entity.isDead) {
                            entity.damage(bleedDamage)
                            entity.world.spawnParticle(Particle.DAMAGE_INDICATOR, entity.location.clone().add(0.0, 1.0, 0.0), 4, 0.25, 0.25, 0.25, 0.02)
                        }
                    }, null)
                }
            }
        }, interval, interval)
        tickTask.set(task)
    }

    fun stop() {
        tickTask.getAndSet(null)?.cancel()
    }

    fun clearAll() {
        activeHexes.clear()
        trackedEntities.clear()
    }

    fun createCleanseDraught(amount: Int = 1): ItemStack {
        val item = ItemStack(config.cleanseDraughtMaterial, amount.coerceAtLeast(1))
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(config.cleanseDraughtName))
        if (config.cleanseDraughtLore.isNotEmpty()) {
            meta.lore(TextUtil.guiLore(config.cleanseDraughtLore))
        }
        meta.persistentDataContainer.set(draughtKey, PersistentDataType.BYTE, 1.toByte())
        item.itemMeta = meta
        return item
    }

    fun isCleanseDraught(item: ItemStack?): Boolean {
        val meta = item?.itemMeta ?: return false
        return meta.persistentDataContainer.get(draughtKey, PersistentDataType.BYTE) == 1.toByte()
    }

    fun activeMapFor(entityId: UUID): Map<HexType, HexStack> {
        val now = System.currentTimeMillis()
        val raw = activeHexes[entityId] ?: return emptyMap()
        raw.entries.removeIf { it.value.expiresAtMs <= now }
        if (raw.isEmpty()) {
            activeHexes.remove(entityId)
            return emptyMap()
        }
        val out = EnumMap<HexType, HexStack>(HexType::class.java)
        out.putAll(raw)
        return out
    }

    fun totalStacks(entityId: UUID): Int = activeMapFor(entityId).values.sumOf { it.stacks }

    fun applyHex(target: LivingEntity, type: HexType, stacksToAdd: Int = 1) {
        val now = System.currentTimeMillis()
        val map = activeHexes.computeIfAbsent(target.uniqueId) { ConcurrentHashMap() }
        val updated = nextStack(map[type], type, stacksToAdd, config.hexMaxStacks, now, config.hexDurationSeconds * 1000L)
        map[type] = updated
        trackedEntities[target.uniqueId] = WeakReference(target)
    }

    fun cleanse(player: Player): Int {
        val map = activeHexes.remove(player.uniqueId)
        trackedEntities.remove(player.uniqueId)
        val count = map?.values?.sumOf { it.stacks } ?: 0
        if (count > 0) {
            CombatUtil.playSound(player, config.hexCleanseSound, 1.0f, 1.2f)
            player.world.spawnParticle(Particle.HAPPY_VILLAGER, player.location.clone().add(0.0, 1.1, 0.0), 14, 0.4, 0.4, 0.4, 0.04)
            sendMsg(player, "hex-cleansed", "%count%" to count.toString())
        } else {
            sendMsg(player, "hex-none")
        }
        return count
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onCombatDamage(event: EntityDamageByEntityEvent) {
        if (!config.hexCursesEnabled) return
        val attacker = CombatUtil.resolveAttacker(event.damager) ?: return
        val defender = event.entity as? LivingEntity ?: return

        val weakenStacks = activeMapFor(attacker.uniqueId)[HexType.WEAKEN]?.stacks ?: 0
        val markStacks = activeMapFor(defender.uniqueId)[HexType.MARK]?.stacks ?: 0
        val mult = damageMultiplier(weakenStacks, markStacks, config.hexWeakenReductionPerStack, config.hexMarkBonusPerStack)
        if (mult != 1.0) {
            event.damage = (event.damage * mult).coerceAtLeast(0.0)
        }

        if (attacker is Player && ThreadLocalRandom.current().nextDouble() < config.hexApplyChance) {
            val all = HexType.entries
            val chosen = all[ThreadLocalRandom.current().nextInt(all.size)]
            applyHex(defender, chosen, 1)
        }
    }

    @EventHandler
    fun onUseDraught(event: PlayerInteractEvent) {
        if (!config.hexCursesEnabled) return
        if (event.hand != EquipmentSlot.HAND) return
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return
        val item = event.item ?: return
        if (!isCleanseDraught(item)) return

        event.isCancelled = true
        val player = event.player
        val cleared = cleanse(player)
        if (cleared > 0) {
            if (item.amount > 1) {
                item.amount -= 1
            } else {
                player.inventory.setItemInMainHand(null)
            }
        }
    }

    @EventHandler
    fun onDeath(event: EntityDeathEvent) {
        activeHexes.remove(event.entity.uniqueId)
        trackedEntities.remove(event.entity.uniqueId)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        activeHexes.remove(event.player.uniqueId)
        trackedEntities.remove(event.player.uniqueId)
    }

    private fun sendMsg(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun nextStack(
            existing: HexStack?,
            type: HexType,
            add: Int,
            maxStacks: Int,
            nowMs: Long,
            durationMs: Long
        ): HexStack {
            val base = if (existing != null && existing.expiresAtMs > nowMs) existing.stacks else 0
            val next = (base + add.coerceAtLeast(1)).coerceAtMost(maxStacks.coerceAtLeast(1))
            return HexStack(type, next, nowMs + durationMs)
        }

        fun damageMultiplier(
            attackerWeakenStacks: Int,
            defenderMarkStacks: Int,
            weakenPerStack: Double,
            markPerStack: Double
        ): Double {
            val weakenMult = (1.0 - attackerWeakenStacks * weakenPerStack).coerceAtLeast(0.25)
            val markMult = 1.0 + defenderMarkStacks * markPerStack
            return weakenMult * markMult
        }
    }
}
