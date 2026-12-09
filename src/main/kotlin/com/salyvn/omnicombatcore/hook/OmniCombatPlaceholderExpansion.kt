package com.salyvn.omnicombatcore.hook

import com.salyvn.omnicombatcore.affinity.AffinityModule
import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.hex.HexModule
import com.salyvn.omnicombatcore.momentum.MomentumModule
import com.salyvn.omnicombatcore.power.CombatPowerModule
import com.salyvn.omnicombatcore.stance.StanceModule
import com.salyvn.omnicombatcore.streak.KillStreakModule
import com.salyvn.omnicombatcore.util.CombatUtil
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

class OmniCombatPlaceholderExpansion(
    private val pluginVersion: String,
    private val config: CombatCoreConfig,
    private val affinity: AffinityModule,
    private val stances: StanceModule,
    private val momentum: MomentumModule,
    private val hex: HexModule,
    private val combatPower: CombatPowerModule,
    private val killStreak: KillStreakModule
) : PlaceholderExpansion() {

    override fun getIdentifier(): String = "omnicombat"
    override fun getAuthor(): String = "SalyVn"
    override fun getVersion(): String = pluginVersion
    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        if (params.startsWith("module_", ignoreCase = true)) {
            val moduleKey = params.substring("module_".length).replace('_', '-')
            return if (config.isModuleEnabled(moduleKey)) "enabled" else "disabled"
        }
        val target = player ?: return null
        val online = target.player as? Player
        return when (params.lowercase()) {
            "cp" -> online?.let { CombatUtil.formatInt(combatPower.calculate(it).total) } ?: "0"
            "cp_raw" -> online?.let { combatPower.calculate(it).total.toString() } ?: "0"
            "affinity" -> affinity.elementOf(target.uniqueId).displayName
            "stance" -> stances.stanceOf(target.uniqueId).displayName
            "momentum" -> momentum.points(target.uniqueId).toString()
            "momentum_tier" -> (momentum.currentTier(target.uniqueId)?.tier ?: 0).toString()
            "streak" -> killStreak.currentStreak(target.uniqueId).toString()
            "best_streak" -> killStreak.bestStreak(target.uniqueId).toString()
            "hex_count" -> hex.totalStacks(target.uniqueId).toString()
            else -> null
        }
    }
}
