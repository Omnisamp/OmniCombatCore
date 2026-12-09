package com.salyvn.omnicombatcore.hook

import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.entity.Player

class VaultEconomyHook {

    private var economy: Economy? = null

    fun setup(): Boolean {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return false
        val rsp = Bukkit.getServicesManager().getRegistration(Economy::class.java) ?: return false
        economy = rsp.provider
        return economy != null
    }

    fun deposit(player: Player, amount: Double): Boolean {
        val eco = economy ?: return false
        if (amount <= 0.0) return false
        return runCatching { eco.depositPlayer(player, amount).transactionSuccess() }.getOrDefault(false)
    }
}
