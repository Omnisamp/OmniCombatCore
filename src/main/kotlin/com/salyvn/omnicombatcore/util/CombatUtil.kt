package com.salyvn.omnicombatcore.util

import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.Registry
import org.bukkit.Sound
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import java.text.NumberFormat
import java.util.Locale

object CombatUtil {

    fun resolveAttacker(damager: Entity): LivingEntity? {
        return when (damager) {
            is LivingEntity -> damager
            is Projectile -> damager.shooter as? LivingEntity
            else -> null
        }
    }

    fun playSound(player: Player, soundKey: String, volume: Float = 1.0f, pitch: Float = 1.0f) {
        val normalized = soundKey.lowercase(Locale.ROOT).replace('_', '.')
        val key = NamespacedKey.fromString(normalized) ?: NamespacedKey.minecraft(normalized)
        val sound: Sound? = Registry.SOUNDS.get(key)
        if (sound != null) {
            player.playSound(player.location, sound, volume, pitch)
        }
    }

    fun parseParticle(name: String, fallback: Particle = Particle.CRIT): Particle {
        return runCatching { Particle.valueOf(name.trim().uppercase(Locale.ROOT)) }.getOrDefault(fallback)
    }

    fun formatInt(value: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

    fun formatPercent(fraction: Double): String {
        val pct = kotlin.math.round(fraction * 1000.0) / 10.0
        return if (pct == pct.toLong().toDouble()) "${pct.toLong()}%" else "${pct}%"
    }
}
