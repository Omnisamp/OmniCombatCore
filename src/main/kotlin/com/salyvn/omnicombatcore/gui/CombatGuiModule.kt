package com.salyvn.omnicombatcore.gui

import com.salyvn.omnicombatcore.OmniCombatCorePlugin
import com.salyvn.omnicombatcore.config.CombatCoreConfig
import com.salyvn.omnicombatcore.config.GuiButtonSpec
import com.salyvn.omnicombatcore.hex.HexType
import com.salyvn.omnicombatcore.util.CombatUtil
import com.salyvn.omnicombatcore.util.TextUtil
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class CombatGuiModule(
    private val plugin: OmniCombatCorePlugin,
    private val config: CombatCoreConfig
) : Listener {

    private sealed class CombatHolder : InventoryHolder {
        lateinit var backing: Inventory
        override fun getInventory(): Inventory = backing
    }

    private class HubHolder : CombatHolder()
    private class AffinityHolder(val slotToElement: Map<Int, String>) : CombatHolder()
    private class StanceHolder(val slotToStance: Map<Int, String>) : CombatHolder()
    private class InspectorHolder : CombatHolder()
    private class ProfileHolder : CombatHolder()
    private class AdminHolder : CombatHolder()

    fun openHub(player: Player) {
        val holder = HubHolder()
        val inv = Bukkit.createInventory(holder, config.hubSize, TextUtil.colorize(config.hubTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        val aff = plugin.affinity.elementOf(player)
        val st = plugin.stances.stanceOf(player)
        val momPts = plugin.momentum.points(player.uniqueId)
        val momTier = plugin.momentum.currentTier(player.uniqueId)?.tier ?: 0
        val hexes = plugin.hex.totalStacks(player.uniqueId)
        val cp = CombatUtil.formatInt(plugin.combatPower.calculate(player).total)
        val streak = plugin.killStreak.currentStreak(player.uniqueId)
        val best = plugin.killStreak.bestStreak(player.uniqueId)

        placeHubButton(inv, "affinity", mapOf("%affinity%" to "${aff.color}${aff.displayName}", "%state%" to stateText(config.affinityEnabled)))
        placeHubButton(inv, "stance", mapOf("%stance%" to "${st.color}${st.displayName}", "%state%" to stateText(config.stancesEnabled)))
        placeHubButton(
            inv,
            "momentum-hex",
            mapOf(
                "%momentum%" to momPts.toString(),
                "%max%" to config.momentumMaxPoints.toString(),
                "%tier%" to momTier.toString(),
                "%hexes%" to hexes.toString(),
                "%momentum_state%" to stateText(config.momentumEnabled),
                "%hex_state%" to stateText(config.hexCursesEnabled)
            )
        )
        placeHubButton(
            inv,
            "profile",
            mapOf(
                "%cp%" to cp,
                "%streak%" to streak.toString(),
                "%best%" to best.toString(),
                "%cp_state%" to stateText(config.combatPowerEnabled),
                "%streak_state%" to stateText(config.killstreakEnabled)
            )
        )
        if (player.hasPermission("omnicombatcore.admin")) {
            placeHubButton(inv, "admin-shortcut", emptyMap())
        }
        placeHubButton(inv, "close", emptyMap())

        player.openInventory(inv)
    }

    fun openAffinityMenu(player: Player) {
        if (!config.affinityEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "affinity")
            return
        }
        val mapping = LinkedHashMap<Int, String>()
        val holder = AffinityHolder(mapping)
        val inv = Bukkit.createInventory(holder, config.affinityMenuSize, TextUtil.colorize(config.affinityMenuTitle))
        holder.backing = inv
        fillBackground(inv, config.accentMaterial)

        val current = plugin.affinity.elementOf(player).id
        val list = config.affinities.values.toList()
        for ((index, def) in list.withIndex()) {
            val slot = config.affinityMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            mapping[slot] = def.id
            val selectedTag = if (def.id == current) "&a[SELECTED]" else "&eClick to select"
            val strong = def.strongAgainst.ifBlank { "None" }
            val weak = def.weakAgainst.ifBlank { "None" }
            val lore = listOf(
                "&7Strong vs: &a$strong &8(${CombatUtil.formatPercent(config.affinityStrongMultiplier)})",
                "&7Weak vs: &c$weak &8(${CombatUtil.formatPercent(config.affinityWeakMultiplier)})",
                selectedTag
            )
            inv.setItem(slot, buildItem(def.icon, "${def.color}${def.displayName}", lore))
        }
        placeSimple(inv, config.affinityBackSlot, config.affinityBackMaterial, config.affinityBackName)
        player.openInventory(inv)
    }

    fun openStanceMenu(player: Player) {
        if (!config.stancesEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "stances")
            return
        }
        val mapping = LinkedHashMap<Int, String>()
        val holder = StanceHolder(mapping)
        val inv = Bukkit.createInventory(holder, config.stanceMenuSize, TextUtil.colorize(config.stanceMenuTitle))
        holder.backing = inv
        fillBackground(inv, config.accentMaterial)

        val current = plugin.stances.stanceOf(player).id
        val list = config.stances.values.toList()
        for ((index, def) in list.withIndex()) {
            val slot = config.stanceMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            mapping[slot] = def.id
            val selectedTag = if (def.id == current) "&a[ACTIVE]" else "&eClick to switch"
            val lore = listOf(
                "&7${def.description}",
                "&7Swap Cooldown: &f${config.stanceSwapCooldownSeconds}s",
                selectedTag
            )
            inv.setItem(slot, buildItem(def.icon, "${def.color}${def.displayName}", lore))
        }
        placeSimple(inv, config.stanceBackSlot, config.stanceBackMaterial, config.stanceBackName)
        player.openInventory(inv)
    }

    fun openInspectorMenu(player: Player) {
        val holder = InspectorHolder()
        val inv = Bukkit.createInventory(holder, config.inspectorSize, TextUtil.colorize(config.inspectorTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        val pts = plugin.momentum.points(player.uniqueId)
        val activeTier = plugin.momentum.currentTier(player.uniqueId)?.tier ?: 0
        val momLore = mutableListOf(
            "&7Current Momentum: &b$pts / ${config.momentumMaxPoints} &7(Tier $activeTier)",
            "&7Gain per hit: &a+${config.momentumGainPerHit} &7| Loss on hit: &c-${config.momentumLossOnDamage}"
        )
        for (t in config.momentumTiers) {
            val mark = if (activeTier >= t.tier) "&a*" else "&8-"
            momLore.add("$mark &fTier ${t.tier} &7(${t.minPoints}+): &e+${CombatUtil.formatPercent(t.damageBonus)} DMG")
        }
        if (config.inspectorMomentumSlot in 0 until inv.size) {
            inv.setItem(config.inspectorMomentumSlot, buildItem(config.inspectorMomentumMaterial, "&bMomentum Tiers", momLore))
        }

        val hexMap = plugin.hex.activeMapFor(player.uniqueId)
        val now = System.currentTimeMillis()
        val hexLore = mutableListOf(
            "&7Max Stacks per Curse: &f${config.hexMaxStacks}",
            "&7Apply Chance: &e${CombatUtil.formatPercent(config.hexApplyChance)}"
        )
        for (type in HexType.entries) {
            val stack = hexMap[type]
            if (stack != null && stack.expiresAtMs > now) {
                val secs = ((stack.expiresAtMs - now + 999L) / 1000L)
                hexLore.add("&c${type.displayName}: &f${stack.stacks} stack(s) &7(${secs}s)")
            } else {
                hexLore.add("&7${type.displayName}: &aNone")
            }
        }
        if (config.inspectorHexSlot in 0 until inv.size) {
            inv.setItem(config.inspectorHexSlot, buildItem(config.inspectorHexMaterial, "&5Active Hex Curses", hexLore))
        }

        placeSimple(inv, config.inspectorBackSlot, config.inspectorBackMaterial, config.inspectorBackName)
        player.openInventory(inv)
    }

    fun openProfileMenu(player: Player) {
        val holder = ProfileHolder()
        val inv = Bukkit.createInventory(holder, config.profileSize, TextUtil.colorize(config.profileTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        val bd = plugin.combatPower.calculate(player)
        val cpLore = listOf(
            "&7Total Combat Power: &a${CombatUtil.formatInt(bd.total)}",
            "&7Armor & Toughness: &f${bd.armorScore}",
            "&7Weapon Score: &f${bd.weaponScore}",
            "&7Enchantment Score: &f${bd.enchantScore}",
            "&7Health Score: &f${bd.healthScore}",
            "&7Star-Force Bonus: &f${bd.starScore}"
        )
        if (config.profileCpSlot in 0 until inv.size) {
            inv.setItem(config.profileCpSlot, buildItem(config.profileCpMaterial, "&aCombat Power Breakdown", cpLore))
        }

        val current = plugin.killStreak.currentStreak(player.uniqueId)
        val best = plugin.killStreak.bestStreak(player.uniqueId)
        val streakLore = mutableListOf(
            "&7Current Killstreak: &e$current",
            "&7Best Killstreak: &f$best",
            "&7Anti-Farm Window: &f${config.antiFarmCooldownSeconds}s"
        )
        for ((kills, ms) in config.killstreakMilestones) {
            val tag = if (best >= kills) "&a[UNLOCKED]" else "&7[LOCKED]"
            streakLore.add("&7- &e$kills Kills &8(${ms.title}) $tag")
        }
        if (config.profileStreakSlot in 0 until inv.size) {
            inv.setItem(config.profileStreakSlot, buildItem(config.profileStreakMaterial, "&eKillstreak Profile", streakLore))
        }

        placeSimple(inv, config.profileBackSlot, config.profileBackMaterial, config.profileBackName)
        player.openInventory(inv)
    }

    fun openAdminGui(player: Player) {
        val holder = AdminHolder()
        val inv = Bukkit.createInventory(holder, config.adminSize, TextUtil.colorize(config.adminTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (spec.slot !in 0 until inv.size) continue
            val enabled = config.isModuleEnabled(moduleKey)
            val mat = if (enabled) spec.enabledMaterial else spec.disabledMaterial
            val lore = spec.lore.map { it.replace("%state%", stateText(enabled)) }
            inv.setItem(spec.slot, buildItem(mat, spec.name, lore))
        }
        placeButton(inv, config.adminGiveDraughtButton)
        placeButton(inv, config.adminTestStreakButton)
        placeButton(inv, config.adminReloadButton)
        placeButton(inv, config.adminBackButton)
        player.openInventory(inv)
    }

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val holder = event.view.topInventory.holder as? CombatHolder ?: return
        event.isCancelled = true
        val player = event.whoClicked as? Player ?: return
        if (event.clickedInventory != event.view.topInventory) return
        val slot = event.slot

        when (holder) {
            is HubHolder -> {
                when (slot) {
                    config.hubButtons["affinity"]?.slot -> openAffinityMenu(player)
                    config.hubButtons["stance"]?.slot -> openStanceMenu(player)
                    config.hubButtons["momentum-hex"]?.slot -> openInspectorMenu(player)
                    config.hubButtons["profile"]?.slot -> openProfileMenu(player)
                    config.hubButtons["admin-shortcut"]?.slot -> {
                        if (player.hasPermission("omnicombatcore.admin")) openAdminGui(player)
                    }
                    config.hubButtons["close"]?.slot -> player.closeInventory()
                }
            }
            is AffinityHolder -> {
                if (slot == config.affinityBackSlot) {
                    openHub(player)
                    return
                }
                val elId = holder.slotToElement[slot] ?: return
                if (plugin.affinity.setAffinity(player, elId)) {
                    openAffinityMenu(player)
                }
            }
            is StanceHolder -> {
                if (slot == config.stanceBackSlot) {
                    openHub(player)
                    return
                }
                val stId = holder.slotToStance[slot] ?: return
                if (plugin.stances.swapStance(player, stId)) {
                    openStanceMenu(player)
                }
            }
            is InspectorHolder -> {
                if (slot == config.inspectorBackSlot) openHub(player)
            }
            is ProfileHolder -> {
                if (slot == config.profileBackSlot) openHub(player)
            }
            is AdminHolder -> handleAdminClick(player, slot)
        }
    }

    private fun handleAdminClick(player: Player, slot: Int) {
        if (!player.hasPermission("omnicombatcore.admin")) {
            player.closeInventory()
            sendMsg(player, "no-permission")
            return
        }
        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (slot == spec.slot) {
                val next = !config.isModuleEnabled(moduleKey)
                plugin.toggleModule(moduleKey, next)
                sendMsg(player, "module-toggled", "%module%" to moduleKey, "%state%" to stateText(next))
                openAdminGui(player)
                return
            }
        }
        when (slot) {
            config.adminGiveDraughtButton.slot -> {
                val draught = plugin.hex.createCleanseDraught(1)
                val rem = player.inventory.addItem(draught)
                for (drop in rem.values) player.world.dropItemNaturally(player.location, drop)
                sendMsg(player, "draught-given")
            }
            config.adminTestStreakButton.slot -> {
                plugin.killStreak.setStreak(player, 5)
                sendMsg(player, "streak-set", "%player%" to player.name, "%count%" to "5")
            }
            config.adminReloadButton.slot -> {
                plugin.reload()
                sendMsg(player, "reloaded")
                openAdminGui(player)
            }
            config.adminBackButton.slot -> openHub(player)
        }
    }

    private fun placeHubButton(inv: Inventory, key: String, replacements: Map<String, String>) {
        val spec = config.hubButtons[key] ?: return
        if (spec.slot !in 0 until inv.size) return
        val lore = spec.lore.map { line ->
            var out = line
            for ((k, v) in replacements) out = out.replace(k, v)
            out
        }
        inv.setItem(spec.slot, buildItem(spec.material, spec.name, lore))
    }

    private fun placeButton(inv: Inventory, spec: GuiButtonSpec) {
        if (spec.slot !in 0 until inv.size) return
        inv.setItem(spec.slot, buildItem(spec.material, spec.name, spec.lore))
    }

    private fun placeSimple(inv: Inventory, slot: Int, material: Material, name: String) {
        if (slot !in 0 until inv.size) return
        inv.setItem(slot, buildItem(material, name, emptyList()))
    }

    private fun fillBackground(inv: Inventory, mat: Material) {
        val filler = ItemStack(mat)
        val meta = filler.itemMeta
        if (meta != null) {
            meta.displayName(Component.empty())
            filler.itemMeta = meta
        }
        for (i in 0 until inv.size) inv.setItem(i, filler)
    }

    private fun buildItem(material: Material, name: String, lore: List<String>): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(name))
        if (lore.isNotEmpty()) meta.lore(TextUtil.guiLore(lore))
        item.itemMeta = meta
        return item
    }

    private fun stateText(enabled: Boolean): String =
        if (enabled) config.stateEnabledText else config.stateDisabledText

    private fun sendMsg(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }
}
