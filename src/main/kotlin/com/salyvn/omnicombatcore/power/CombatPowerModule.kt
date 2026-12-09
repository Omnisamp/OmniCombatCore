package com.salyvn.omnicombatcore.power

import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.config.CombatPowerWeights
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import java.util.Locale
import kotlin.math.roundToInt

data class CombatPowerBreakdown(
    val armorScore: Int,
    val weaponScore: Int,
    val enchantScore: Int,
    val healthScore: Int,
    val starScore: Int
) {
    val total: Int
        get() = armorScore + weaponScore + enchantScore + healthScore + starScore
}

class CombatPowerModule(
    private val config: CombatCoreConfig
) {

    private val blacksmithStarKey = NamespacedKey.fromString("omniblacksmith:star_level")

    fun calculate(player: Player): CombatPowerBreakdown {
        if (!config.combatPowerEnabled) return CombatPowerBreakdown(0, 0, 0, 0, 0)

        val inv = player.inventory
        val equipped = listOfNotNull(inv.helmet, inv.chestplate, inv.leggings, inv.boots, inv.itemInMainHand)
            .filter { !it.type.isAir }

        val armorAttr = player.getAttribute(Attribute.ARMOR)?.value ?: 0.0
        val toughnessAttr = player.getAttribute(Attribute.ARMOR_TOUGHNESS)?.value ?: 0.0
        val maxHealth = player.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0

        val mainHand = inv.itemInMainHand
        val weaponDamage = if (!mainHand.type.isAir) {
            baseWeaponDamage(mainHand.type) + extraItemAttackDamage(mainHand)
        } else {
            1.0
        }

        var enchantLevels = 0
        var starLevels = 0
        for (item in equipped) {
            for (lvl in item.enchantments.values) {
                enchantLevels += lvl
            }
            val meta = item.itemMeta
            if (meta != null && blacksmithStarKey != null) {
                starLevels += meta.persistentDataContainer.get(blacksmithStarKey, PersistentDataType.INTEGER) ?: 0
            }
        }

        return computeScore(
            armorPoints = armorAttr,
            toughnessPoints = toughnessAttr,
            weaponDamage = weaponDamage,
            totalEnchantLevels = enchantLevels,
            totalStarLevels = starLevels,
            maxHealth = maxHealth,
            weights = config.cpWeights
        )
    }

    private fun extraItemAttackDamage(item: ItemStack): Double {
        val meta = item.itemMeta ?: return 0.0
        val mods = meta.getAttributeModifiers(Attribute.ATTACK_DAMAGE) ?: return 0.0
        return mods.sumOf { it.amount }
    }

    companion object {
        fun computeScore(
            armorPoints: Double,
            toughnessPoints: Double,
            weaponDamage: Double,
            totalEnchantLevels: Int,
            totalStarLevels: Int,
            maxHealth: Double,
            weights: CombatPowerWeights
        ): CombatPowerBreakdown {
            val armorScore = (armorPoints * weights.armorPoint + toughnessPoints * weights.toughnessPoint).roundToInt().coerceAtLeast(0)
            val weaponScore = (weaponDamage * weights.attackDamagePoint).roundToInt().coerceAtLeast(0)
            val enchantScore = (totalEnchantLevels * weights.enchantLevel).roundToInt().coerceAtLeast(0)
            val healthScore = (maxHealth * weights.healthPoint).roundToInt().coerceAtLeast(0)
            val starScore = (totalStarLevels * weights.starLevelBonus).roundToInt().coerceAtLeast(0)
            return CombatPowerBreakdown(armorScore, weaponScore, enchantScore, healthScore, starScore)
        }

        fun baseWeaponDamage(material: Material): Double {
            val name = material.name.uppercase(Locale.ROOT)
            return when (name) {
                "NETHERITE_SWORD" -> 8.0
                "DIAMOND_SWORD" -> 7.0
                "IRON_SWORD" -> 6.0
                "STONE_SWORD" -> 5.0
                "WOODEN_SWORD", "GOLDEN_SWORD" -> 4.0
                "NETHERITE_AXE" -> 10.0
                "DIAMOND_AXE", "IRON_AXE", "STONE_AXE" -> 9.0
                "TRIDENT" -> 9.0
                "MACE" -> 8.5
                "BOW", "CROSSBOW" -> 7.5
                else -> 1.0
            }
        }
    }
}
