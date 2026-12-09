package com.salyvn.omnicombatcore

import com.salyvn.omnicombatcore.affinity.AffinityModule
import com.salyvn.omnicombatcore.config.AffinityDefinition
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CombatCoreDomainEdgeTest {

    @Test
    fun elementalMatchupIsAntisymmetricAcrossAdvantageAndDisadvantage() {
        val fire = AffinityDefinition("FIRE", "Fire", "&c", Material.BLAZE_POWDER, "FLAME", "AIR", "WATER")
        val air = AffinityDefinition("AIR", "Air", "&b", Material.FEATHER, "CLOUD", "EARTH", "FIRE")
        val water = AffinityDefinition("WATER", "Water", "&9", Material.HEART_OF_THE_SEA, "SPLASH", "FIRE", "EARTH")
        val earth = AffinityDefinition("EARTH", "Earth", "&2", Material.EMERALD, "HAPPY_VILLAGER", "WATER", "AIR")
        val neutral = AffinityDefinition("NEUTRAL", "Neutral", "&7", Material.IRON_INGOT, "CRIT", "", "")

        assertEquals(1.25, AffinityModule.matchupMultiplier(fire, air, 1.25, 0.80), 1e-6)
        assertEquals(0.80, AffinityModule.matchupMultiplier(air, fire, 1.25, 0.80), 1e-6)
        assertEquals(1.25, AffinityModule.matchupMultiplier(water, fire, 1.25, 0.80), 1e-6)
        assertEquals(1.25, AffinityModule.matchupMultiplier(earth, water, 1.25, 0.80), 1e-6)
        assertEquals(1.00, AffinityModule.matchupMultiplier(fire, fire, 1.25, 0.80), 1e-6)
        assertEquals(1.00, AffinityModule.matchupMultiplier(neutral, fire, 1.25, 0.80), 1e-6)
        assertEquals(1.00, AffinityModule.matchupMultiplier(fire, neutral, 1.25, 0.80), 1e-6)
    }
}
