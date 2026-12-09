package com.salyvn.omnicombatcore

import com.salyvn.omnicombatcore.affinity.AffinityModule
import com.salyvn.omnicombatcore.config.AffinityDefinition
import com.salyvn.omnicombatcore.config.CombatPowerWeights
import com.salyvn.omnicombatcore.config.MomentumTier
import com.salyvn.omnicombatcore.hex.HexModule
import com.salyvn.omnicombatcore.hex.HexType
import com.salyvn.omnicombatcore.momentum.MomentumModule
import com.salyvn.omnicombatcore.power.CombatPowerModule
import com.salyvn.omnicombatcore.stance.StanceModule
import com.salyvn.omnicombatcore.streak.KillStreakModule
import com.salyvn.omnicombatcore.util.CombatUtil
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OmniCombatCoreTest {

    @Test
    fun affinityMatrixScalesAdvantageDisadvantageAndNeutral() {
        val fire = AffinityDefinition("FIRE", "Fire", "&c", Material.BLAZE_POWDER, "FLAME", "AIR", "WATER")
        val air = AffinityDefinition("AIR", "Air", "&b", Material.FEATHER, "CLOUD", "EARTH", "FIRE")
        val water = AffinityDefinition("WATER", "Water", "&9", Material.HEART_OF_THE_SEA, "SPLASH", "FIRE", "EARTH")
        val neutral = AffinityDefinition("NEUTRAL", "Neutral", "&7", Material.IRON_INGOT, "CRIT", "", "")

        assertEquals(1.25, AffinityModule.matchupMultiplier(fire, air, 1.25, 0.80), 1e-6)
        assertEquals(0.80, AffinityModule.matchupMultiplier(fire, water, 1.25, 0.80), 1e-6)
        assertEquals(1.00, AffinityModule.matchupMultiplier(fire, neutral, 1.25, 0.80), 1e-6)
        assertEquals(1.00, AffinityModule.matchupMultiplier(neutral, fire, 1.25, 0.80), 1e-6)
    }

    @Test
    fun stanceCooldownAndDamageReductionClampProperly() {
        assertEquals(5L, StanceModule.cooldownRemainingSeconds(15_000L, 10_500L))
        assertEquals(0L, StanceModule.cooldownRemainingSeconds(10_000L, 10_000L))

        assertEquals(7.8, StanceModule.applyDamageReduction(10.0, 0.22), 1e-6)
        assertEquals(11.0, StanceModule.applyDamageReduction(10.0, -0.10), 1e-6)
        assertEquals(2.5, StanceModule.applyDamageReduction(10.0, 0.99), 1e-6)
    }

    @Test
    fun momentumTierSelectionAndActionBarFormattingWork() {
        val tiers = listOf(
            MomentumTier(1, 20, 0.05, 0.005),
            MomentumTier(2, 40, 0.10, 0.010),
            MomentumTier(3, 60, 0.16, 0.016),
            MomentumTier(4, 80, 0.22, 0.022),
            MomentumTier(5, 95, 0.30, 0.030)
        )

        assertNull(MomentumModule.tierFor(15, tiers))
        assertEquals(1, MomentumModule.tierFor(20, tiers)?.tier)
        assertEquals(3, MomentumModule.tierFor(75, tiers)?.tier)
        assertEquals(5, MomentumModule.tierFor(100, tiers)?.tier)

        val hud = MomentumModule.formatActionBar(
            "[%affinity% | %stance%] Momentum: %points%/%max% (Tier %tier%) | CP: %cp%",
            "FIRE",
            "BERSERKER",
            85,
            100,
            4,
            "1,420"
        )
        assertEquals("[FIRE | BERSERKER] Momentum: 85/100 (Tier 4) | CP: 1,420", hud)
    }

    @Test
    fun hexStackingExpiryAndDamageMultipliersCalculateAccurately() {
        val t0 = 1_000L
        val first = HexModule.nextStack(null, HexType.BLEED, 2, 5, t0, 6_000L)
        assertEquals(2, first.stacks)
        assertEquals(7_000L, first.expiresAtMs)

        val stacked = HexModule.nextStack(first, HexType.BLEED, 4, 5, 3_000L, 6_000L)
        assertEquals(5, stacked.stacks)
        assertEquals(9_000L, stacked.expiresAtMs)

        val expired = HexModule.nextStack(stacked, HexType.BLEED, 1, 5, 10_000L, 6_000L)
        assertEquals(1, expired.stacks)

        // Attacker with 2 Weaken (-12%) hitting target with 3 Mark (+24%) -> 0.88 * 1.24 = 1.0912
        assertEquals(0.88 * 1.24, HexModule.damageMultiplier(2, 3, 0.06, 0.08), 1e-6)
    }

    @Test
    fun combatPowerWeightedScoreAndKillStreakAntiFarmWork() {
        val weights = CombatPowerWeights(18.0, 22.0, 28.0, 14.0, 35.0, 12.0)
        val breakdown = CombatPowerModule.computeScore(
            armorPoints = 20.0,
            toughnessPoints = 12.0,
            weaponDamage = 8.0,
            totalEnchantLevels = 10,
            totalStarLevels = 4,
            maxHealth = 20.0,
            weights = weights
        )
        assertEquals(624, breakdown.armorScore)
        assertEquals(224, breakdown.weaponScore)
        assertEquals(140, breakdown.enchantScore)
        assertEquals(240, breakdown.healthScore)
        assertEquals(140, breakdown.starScore)
        assertEquals(1368, breakdown.total)
        assertEquals("1,368", CombatUtil.formatInt(breakdown.total))
        assertEquals(8.0, CombatPowerModule.baseWeaponDamage(Material.NETHERITE_SWORD), 1e-6)

        assertTrue(KillStreakModule.canCountKill(0L, 10_000L, 60_000L))
        assertFalse(KillStreakModule.canCountKill(10_000L, 45_000L, 60_000L))
        assertTrue(KillStreakModule.canCountKill(10_000L, 70_000L, 60_000L))
    }
}
