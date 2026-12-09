package com.salyvn.omnicombatcore

import com.salyvn.omnicombatcore.affinity.AffinityModule
import com.salyvn.omnicombatcore.command.OmniCombatCommand
import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.gui.CombatGuiModule
import com.salyvn.omnicombatcore.hex.HexModule
import com.salyvn.omnicombatcore.hook.OmniCombatPlaceholderExpansion
import com.salyvn.omnicombatcore.hook.VaultEconomyHook
import com.salyvn.omnicombatcore.momentum.MomentumModule
import com.salyvn.omnicombatcore.power.CombatPowerModule
import com.salyvn.omnicombatcore.stance.StanceModule
import com.salyvn.omnicombatcore.streak.KillStreakModule
import com.salyvn.omnicombatcore.update.UpdateChecker
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin

class OmniCombatCorePlugin : JavaPlugin() {

    lateinit var suiteConfig: CombatCoreConfig
        private set
    lateinit var economyHook: VaultEconomyHook
        private set
    lateinit var affinity: AffinityModule
        private set
    lateinit var stances: StanceModule
        private set
    lateinit var combatPower: CombatPowerModule
        private set
    lateinit var momentum: MomentumModule
        private set
    lateinit var hex: HexModule
        private set
    lateinit var killStreak: KillStreakModule
        private set
    lateinit var guiModule: CombatGuiModule
        private set
    lateinit var updateChecker: UpdateChecker
        private set

    override fun onEnable() {
        saveDefaultConfig()
        suiteConfig = CombatCoreConfig(this)
        suiteConfig.load()

        economyHook = VaultEconomyHook()
        economyHook.setup()

        affinity = AffinityModule(this, suiteConfig)
        stances = StanceModule(this, suiteConfig)
        combatPower = CombatPowerModule(suiteConfig)
        momentum = MomentumModule(this, suiteConfig, affinity, stances, combatPower)
        hex = HexModule(this, suiteConfig)
        killStreak = KillStreakModule(this, suiteConfig, economyHook)
        guiModule = CombatGuiModule(this, suiteConfig)
        updateChecker = UpdateChecker(this, suiteConfig)

        killStreak.loadAsync()
        momentum.start()
        hex.start()
        stances.refreshAllOnline()

        val pm = server.pluginManager
        pm.registerEvents(affinity, this)
        pm.registerEvents(stances, this)
        pm.registerEvents(momentum, this)
        pm.registerEvents(hex, this)
        pm.registerEvents(killStreak, this)
        pm.registerEvents(guiModule, this)
        pm.registerEvents(updateChecker, this)

        registerPlaceholders()
        OmniCombatCommand(this).register()
        updateChecker.checkAsync()

        logger.info(
            "OmniCombatCore v${pluginMeta.version} enabled: " +
                "${suiteConfig.affinities.size} elements, " +
                "${suiteConfig.stances.size} stances, " +
                "${suiteConfig.momentumTiers.size} momentum tiers, " +
                "${suiteConfig.killstreakMilestones.size} streak milestones."
        )
    }

    override fun onDisable() {
        if (::momentum.isInitialized) {
            momentum.stop()
            momentum.clearAllOnline()
        }
        if (::hex.isInitialized) {
            hex.stop()
            hex.clearAll()
        }
        if (::stances.isInitialized) {
            stances.clearAllOnline()
        }
        if (::killStreak.isInitialized) {
            killStreak.shutdown()
        }
        logger.info("OmniCombatCore disabled.")
    }

    fun reload() {
        suiteConfig.load()
        momentum.start()
        hex.start()
        stances.refreshAllOnline()
        logger.info("OmniCombatCore reloaded.")
    }

    fun toggleModule(moduleKey: String, enabled: Boolean) {
        suiteConfig.setModuleEnabled(moduleKey, enabled)
        when (moduleKey.lowercase()) {
            "stances" -> stances.refreshAllOnline()
            "momentum" -> if (!enabled) momentum.clearAllOnline()
            "hex-curses" -> if (!enabled) hex.clearAll()
        }
    }

    private fun registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) return
        runCatching {
            OmniCombatPlaceholderExpansion(
                pluginMeta.version,
                suiteConfig,
                affinity,
                stances,
                momentum,
                hex,
                combatPower,
                killStreak
            ).register()
            logger.info("Registered PlaceholderAPI expansion 'omnicombat'.")
        }.onFailure {
            logger.warning("Failed to register PlaceholderAPI expansion: ${it.message}")
        }
    }
}
