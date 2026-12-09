package com.salyvn.omnicombatcore.config

import org.bukkit.Material
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.util.Locale

data class AffinityDefinition(
    val id: String,
    val displayName: String,
    val color: String,
    val icon: Material,
    val particleName: String,
    val strongAgainst: String,
    val weakAgainst: String
)

data class StanceDefinition(
    val id: String,
    val displayName: String,
    val color: String,
    val icon: Material,
    val description: String,
    val attackDamage: Double,
    val moveSpeed: Double,
    val damageReduction: Double,
    val knockbackResistance: Double
)

data class MomentumTier(
    val tier: Int,
    val minPoints: Int,
    val damageBonus: Double,
    val speedBonus: Double
)

data class CombatPowerWeights(
    val armorPoint: Double,
    val toughnessPoint: Double,
    val attackDamagePoint: Double,
    val enchantLevel: Double,
    val starLevelBonus: Double,
    val healthPoint: Double
)

data class KillStreakMilestone(
    val kills: Int,
    val title: String,
    val money: Double,
    val broadcast: String,
    val commands: List<String>
)

data class GuiButtonSpec(
    val slot: Int,
    val material: Material,
    val name: String,
    val lore: List<String>
)

data class ModuleButtonSpec(
    val slot: Int,
    val enabledMaterial: Material,
    val disabledMaterial: Material,
    val name: String,
    val lore: List<String>
)

class CombatCoreConfig(private val plugin: JavaPlugin) {

    @Volatile var affinityEnabled: Boolean = true; private set
    @Volatile var stancesEnabled: Boolean = true; private set
    @Volatile var momentumEnabled: Boolean = true; private set
    @Volatile var hexCursesEnabled: Boolean = true; private set
    @Volatile var combatPowerEnabled: Boolean = true; private set
    @Volatile var killstreakEnabled: Boolean = true; private set

    var updateCheckerEnabled: Boolean = true; private set
    var notifyOpsOnJoin: Boolean = true; private set
    var modrinthSlug: String = "omnicombatcore"; private set
    var spigotResourceId: Int = 0; private set

    var defaultElement: String = "NEUTRAL"; private set
    var affinityStrongMultiplier: Double = 1.25; private set
    var affinityWeakMultiplier: Double = 0.80; private set
    var affinities: Map<String, AffinityDefinition> = emptyMap(); private set

    var defaultStance: String = "BALANCED"; private set
    var stanceSwapCooldownSeconds: Int = 8; private set
    var stanceSwapSound: String = "item.armor.equip_iron"; private set
    var stances: Map<String, StanceDefinition> = emptyMap(); private set

    var momentumMaxPoints: Int = 100; private set
    var momentumGainPerHit: Int = 14; private set
    var momentumLossOnDamage: Int = 15; private set
    var momentumDecayPerSecond: Int = 6; private set
    var momentumIdleDelaySeconds: Int = 4; private set
    var momentumTickIntervalTicks: Long = 20L; private set
    var momentumActionbarEnabled: Boolean = true; private set
    var momentumActionbarFormat: String = "&8[&6%affinity% &8| &e%stance%&8] &fMomentum: &b%points%/%max% &7(Tier %tier%) &8| &aCP: %cp%"; private set
    var momentumTiers: List<MomentumTier> = emptyList(); private set

    var hexMaxStacks: Int = 5; private set
    var hexDurationSeconds: Int = 6; private set
    var hexApplyChance: Double = 0.30; private set
    var hexTickIntervalTicks: Long = 20L; private set
    var hexBleedDamagePerStack: Double = 0.8; private set
    var hexWeakenReductionPerStack: Double = 0.06; private set
    var hexMarkBonusPerStack: Double = 0.08; private set
    var hexCleanseSound: String = "entity.generic.drink"; private set
    var cleanseDraughtMaterial: Material = Material.MILK_BUCKET; private set
    var cleanseDraughtName: String = "&bCleanse Draught"; private set
    var cleanseDraughtLore: List<String> = emptyList(); private set

    var cpWeights: CombatPowerWeights = CombatPowerWeights(18.0, 22.0, 28.0, 14.0, 35.0, 12.0); private set

    var antiFarmCooldownSeconds: Int = 60; private set
    var resetStreakOnDeath: Boolean = true; private set
    var broadcastMilestones: Boolean = true; private set
    var killstreakMilestones: Map<Int, KillStreakMilestone> = emptyMap(); private set

    var fillerMaterial: Material = Material.GRAY_STAINED_GLASS_PANE; private set
    var accentMaterial: Material = Material.BLACK_STAINED_GLASS_PANE; private set
    var stateEnabledText: String = "&aENABLED"; private set
    var stateDisabledText: String = "&cDISABLED"; private set

    var hubTitle: String = "&8OmniCombatCore - Tactical Hub"; private set
    var hubSize: Int = 27; private set
    var hubButtons: Map<String, GuiButtonSpec> = emptyMap(); private set

    var affinityMenuTitle: String = "&8Select Elemental Affinity"; private set
    var affinityMenuSize: Int = 27; private set
    var affinityMenuSlots: List<Int> = listOf(10, 11, 13, 15, 16); private set
    var affinityBackSlot: Int = 22; private set
    var affinityBackMaterial: Material = Material.ARROW; private set
    var affinityBackName: String = "&7Back to Tactical Hub"; private set

    var stanceMenuTitle: String = "&8Select Combat Stance"; private set
    var stanceMenuSize: Int = 27; private set
    var stanceMenuSlots: List<Int> = listOf(10, 12, 14, 16); private set
    var stanceBackSlot: Int = 22; private set
    var stanceBackMaterial: Material = Material.ARROW; private set
    var stanceBackName: String = "&7Back to Tactical Hub"; private set

    var inspectorTitle: String = "&8Momentum and Hex Inspector"; private set
    var inspectorSize: Int = 27; private set
    var inspectorMomentumSlot: Int = 11; private set
    var inspectorHexSlot: Int = 15; private set
    var inspectorBackSlot: Int = 22; private set
    var inspectorMomentumMaterial: Material = Material.FIRE_CHARGE; private set
    var inspectorHexMaterial: Material = Material.DRAGON_BREATH; private set
    var inspectorBackMaterial: Material = Material.ARROW; private set
    var inspectorBackName: String = "&7Back to Tactical Hub"; private set

    var profileTitle: String = "&8Combat Power and Killstreak"; private set
    var profileSize: Int = 27; private set
    var profileCpSlot: Int = 11; private set
    var profileStreakSlot: Int = 15; private set
    var profileBackSlot: Int = 22; private set
    var profileCpMaterial: Material = Material.GOLDEN_SWORD; private set
    var profileStreakMaterial: Material = Material.EXPERIENCE_BOTTLE; private set
    var profileBackMaterial: Material = Material.ARROW; private set
    var profileBackName: String = "&7Back to Tactical Hub"; private set

    var adminTitle: String = "&8OmniCombatCore - Admin Panel"; private set
    var adminSize: Int = 36; private set
    var adminModuleButtons: Map<String, ModuleButtonSpec> = emptyMap(); private set
    var adminGiveDraughtButton: GuiButtonSpec = GuiButtonSpec(20, Material.MILK_BUCKET, "&bGive Cleanse Draught", emptyList()); private set
    var adminTestStreakButton: GuiButtonSpec = GuiButtonSpec(22, Material.REDSTONE, "&cSet Test Streak (+5)", emptyList()); private set
    var adminReloadButton: GuiButtonSpec = GuiButtonSpec(24, Material.LIME_CONCRETE, "&aReload Configuration", emptyList()); private set
    var adminBackButton: GuiButtonSpec = GuiButtonSpec(31, Material.ARROW, "&7Back to Tactical Hub", emptyList()); private set

    private var messages: Map<String, String> = emptyMap()

    fun load() {
        plugin.reloadConfig()
        val cfg = plugin.config

        affinityEnabled = cfg.getBoolean("modules.affinity", true)
        stancesEnabled = cfg.getBoolean("modules.stances", true)
        momentumEnabled = cfg.getBoolean("modules.momentum", true)
        hexCursesEnabled = cfg.getBoolean("modules.hex-curses", true)
        combatPowerEnabled = cfg.getBoolean("modules.combat-power", true)
        killstreakEnabled = cfg.getBoolean("modules.killstreak", true)

        updateCheckerEnabled = cfg.getBoolean("update-checker.enabled", true)
        notifyOpsOnJoin = cfg.getBoolean("update-checker.notify-ops-on-join", true)
        modrinthSlug = cfg.getString("update-checker.modrinth-slug", "omnicombatcore") ?: "omnicombatcore"
        spigotResourceId = cfg.getInt("update-checker.spigot-resource-id", 0)

        defaultElement = (cfg.getString("affinity.default-element", "NEUTRAL") ?: "NEUTRAL").uppercase(Locale.ROOT)
        affinityStrongMultiplier = cfg.getDouble("affinity.strong-multiplier", 1.25).coerceAtLeast(1.0)
        affinityWeakMultiplier = cfg.getDouble("affinity.weak-multiplier", 0.80).coerceIn(0.1, 1.0)

        val elMap = LinkedHashMap<String, AffinityDefinition>()
        val elSec = cfg.getConfigurationSection("affinity.elements")
        if (elSec != null) {
            for (rawId in elSec.getKeys(false)) {
                val id = rawId.uppercase(Locale.ROOT)
                elMap[id] = AffinityDefinition(
                    id = id,
                    displayName = elSec.getString("$rawId.display-name", id)!!,
                    color = elSec.getString("$rawId.color", "&7")!!,
                    icon = parseMaterial(elSec.getString("$rawId.icon"), Material.IRON_INGOT),
                    particleName = elSec.getString("$rawId.particle", "CRIT")!!,
                    strongAgainst = (elSec.getString("$rawId.strong-against", "") ?: "").uppercase(Locale.ROOT),
                    weakAgainst = (elSec.getString("$rawId.weak-against", "") ?: "").uppercase(Locale.ROOT)
                )
            }
        }
        affinities = elMap

        defaultStance = (cfg.getString("stances.default-stance", "BALANCED") ?: "BALANCED").uppercase(Locale.ROOT)
        stanceSwapCooldownSeconds = cfg.getInt("stances.swap-cooldown-seconds", 8).coerceAtLeast(0)
        stanceSwapSound = cfg.getString("stances.swap-sound", "item.armor.equip_iron")!!
        val stMap = LinkedHashMap<String, StanceDefinition>()
        val stSec = cfg.getConfigurationSection("stances.definitions")
        if (stSec != null) {
            for (rawId in stSec.getKeys(false)) {
                val id = rawId.uppercase(Locale.ROOT)
                stMap[id] = StanceDefinition(
                    id = id,
                    displayName = stSec.getString("$rawId.display-name", id)!!,
                    color = stSec.getString("$rawId.color", "&a")!!,
                    icon = parseMaterial(stSec.getString("$rawId.icon"), Material.IRON_SWORD),
                    description = stSec.getString("$rawId.description", "") ?: "",
                    attackDamage = stSec.getDouble("$rawId.attack-damage", 0.0),
                    moveSpeed = stSec.getDouble("$rawId.move-speed", 0.0),
                    damageReduction = stSec.getDouble("$rawId.damage-reduction", 0.0),
                    knockbackResistance = stSec.getDouble("$rawId.knockback-resistance", 0.0)
                )
            }
        }
        stances = stMap

        momentumMaxPoints = cfg.getInt("momentum.max-points", 100).coerceAtLeast(10)
        momentumGainPerHit = cfg.getInt("momentum.gain-per-hit", 14).coerceAtLeast(1)
        momentumLossOnDamage = cfg.getInt("momentum.loss-on-damage", 15).coerceAtLeast(0)
        momentumDecayPerSecond = cfg.getInt("momentum.decay-per-second", 6).coerceAtLeast(0)
        momentumIdleDelaySeconds = cfg.getInt("momentum.idle-delay-seconds", 4).coerceAtLeast(1)
        momentumTickIntervalTicks = cfg.getLong("momentum.tick-interval-ticks", 20L).coerceAtLeast(10L)
        momentumActionbarEnabled = cfg.getBoolean("momentum.actionbar-enabled", true)
        momentumActionbarFormat = cfg.getString(
            "momentum.actionbar-format",
            "&8[&6%affinity% &8| &e%stance%&8] &fMomentum: &b%points%/%max% &7(Tier %tier%) &8| &aCP: %cp%"
        )!!
        val tierList = mutableListOf<MomentumTier>()
        val tierSec = cfg.getConfigurationSection("momentum.tiers")
        if (tierSec != null) {
            for (key in tierSec.getKeys(false)) {
                val num = key.toIntOrNull() ?: continue
                tierList.add(
                    MomentumTier(
                        tier = num,
                        minPoints = tierSec.getInt("$key.min-points", num * 20),
                        damageBonus = tierSec.getDouble("$key.damage-bonus", 0.05 * num),
                        speedBonus = tierSec.getDouble("$key.speed-bonus", 0.005 * num)
                    )
                )
            }
        }
        momentumTiers = tierList.sortedBy { it.tier }

        hexMaxStacks = cfg.getInt("hex-curses.max-stacks", 5).coerceIn(1, 20)
        hexDurationSeconds = cfg.getInt("hex-curses.duration-seconds", 6).coerceAtLeast(1)
        hexApplyChance = cfg.getDouble("hex-curses.apply-chance", 0.30).coerceIn(0.0, 1.0)
        hexTickIntervalTicks = cfg.getLong("hex-curses.tick-interval-ticks", 20L).coerceAtLeast(10L)
        hexBleedDamagePerStack = cfg.getDouble("hex-curses.bleed-damage-per-stack", 0.8).coerceAtLeast(0.0)
        hexWeakenReductionPerStack = cfg.getDouble("hex-curses.weaken-reduction-per-stack", 0.06).coerceIn(0.0, 0.25)
        hexMarkBonusPerStack = cfg.getDouble("hex-curses.mark-bonus-per-stack", 0.08).coerceIn(0.0, 0.5)
        hexCleanseSound = cfg.getString("hex-curses.cleanse-sound", "entity.generic.drink")!!
        cleanseDraughtMaterial = parseMaterial(cfg.getString("hex-curses.cleanse-draught.material"), Material.MILK_BUCKET)
        cleanseDraughtName = cfg.getString("hex-curses.cleanse-draught.name", "&bCleanse Draught")!!
        cleanseDraughtLore = cfg.getStringList("hex-curses.cleanse-draught.lore")

        cpWeights = CombatPowerWeights(
            armorPoint = cfg.getDouble("combat-power.weights.armor-point", 18.0),
            toughnessPoint = cfg.getDouble("combat-power.weights.toughness-point", 22.0),
            attackDamagePoint = cfg.getDouble("combat-power.weights.attack-damage-point", 28.0),
            enchantLevel = cfg.getDouble("combat-power.weights.enchant-level", 14.0),
            starLevelBonus = cfg.getDouble("combat-power.weights.star-level-bonus", 35.0),
            healthPoint = cfg.getDouble("combat-power.weights.health-point", 12.0)
        )

        antiFarmCooldownSeconds = cfg.getInt("killstreak.anti-farm-cooldown-seconds", 60).coerceAtLeast(0)
        resetStreakOnDeath = cfg.getBoolean("killstreak.reset-on-death", true)
        broadcastMilestones = cfg.getBoolean("killstreak.broadcast-milestones", true)
        val msMap = LinkedHashMap<Int, KillStreakMilestone>()
        val msSec = cfg.getConfigurationSection("killstreak.milestones")
        if (msSec != null) {
            for (key in msSec.getKeys(false)) {
                val kills = key.toIntOrNull() ?: continue
                msMap[kills] = KillStreakMilestone(
                    kills = kills,
                    title = msSec.getString("$key.title", "Streak $kills")!!,
                    money = msSec.getDouble("$key.money", 0.0).coerceAtLeast(0.0),
                    broadcast = msSec.getString("$key.broadcast", "") ?: "",
                    commands = msSec.getStringList("$key.commands")
                )
            }
        }
        killstreakMilestones = msMap

        fillerMaterial = parseMaterial(cfg.getString("gui.filler-material"), Material.GRAY_STAINED_GLASS_PANE)
        accentMaterial = parseMaterial(cfg.getString("gui.accent-material"), Material.BLACK_STAINED_GLASS_PANE)
        stateEnabledText = cfg.getString("gui.state-enabled", "&aENABLED")!!
        stateDisabledText = cfg.getString("gui.state-disabled", "&cDISABLED")!!

        hubTitle = cfg.getString("gui.hub.title", "&8OmniCombatCore - Tactical Hub")!!
        hubSize = normalizeSize(cfg.getInt("gui.hub.size", 27))
        val hButtons = LinkedHashMap<String, GuiButtonSpec>()
        val hSec = cfg.getConfigurationSection("gui.hub.buttons")
        if (hSec != null) {
            for (key in hSec.getKeys(false)) {
                hButtons[key] = readButton(cfg, "gui.hub.buttons.$key", 0, Material.IRON_SWORD, key)
            }
        }
        hubButtons = hButtons

        affinityMenuTitle = cfg.getString("gui.affinity-menu.title", "&8Select Elemental Affinity")!!
        affinityMenuSize = normalizeSize(cfg.getInt("gui.affinity-menu.size", 27))
        affinityMenuSlots = cfg.getIntegerList("gui.affinity-menu.element-slots").ifEmpty { listOf(10, 11, 13, 15, 16) }
        affinityBackSlot = cfg.getInt("gui.affinity-menu.back-slot", 22)
        affinityBackMaterial = parseMaterial(cfg.getString("gui.affinity-menu.back-material"), Material.ARROW)
        affinityBackName = cfg.getString("gui.affinity-menu.back-name", "&7Back to Tactical Hub")!!

        stanceMenuTitle = cfg.getString("gui.stance-menu.title", "&8Select Combat Stance")!!
        stanceMenuSize = normalizeSize(cfg.getInt("gui.stance-menu.size", 27))
        stanceMenuSlots = cfg.getIntegerList("gui.stance-menu.stance-slots").ifEmpty { listOf(10, 12, 14, 16) }
        stanceBackSlot = cfg.getInt("gui.stance-menu.back-slot", 22)
        stanceBackMaterial = parseMaterial(cfg.getString("gui.stance-menu.back-material"), Material.ARROW)
        stanceBackName = cfg.getString("gui.stance-menu.back-name", "&7Back to Tactical Hub")!!

        inspectorTitle = cfg.getString("gui.inspector-menu.title", "&8Momentum and Hex Inspector")!!
        inspectorSize = normalizeSize(cfg.getInt("gui.inspector-menu.size", 27))
        inspectorMomentumSlot = cfg.getInt("gui.inspector-menu.momentum-slot", 11)
        inspectorHexSlot = cfg.getInt("gui.inspector-menu.hex-slot", 15)
        inspectorBackSlot = cfg.getInt("gui.inspector-menu.back-slot", 22)
        inspectorMomentumMaterial = parseMaterial(cfg.getString("gui.inspector-menu.momentum-material"), Material.FIRE_CHARGE)
        inspectorHexMaterial = parseMaterial(cfg.getString("gui.inspector-menu.hex-material"), Material.DRAGON_BREATH)
        inspectorBackMaterial = parseMaterial(cfg.getString("gui.inspector-menu.back-material"), Material.ARROW)
        inspectorBackName = cfg.getString("gui.inspector-menu.back-name", "&7Back to Tactical Hub")!!

        profileTitle = cfg.getString("gui.profile-menu.title", "&8Combat Power and Killstreak")!!
        profileSize = normalizeSize(cfg.getInt("gui.profile-menu.size", 27))
        profileCpSlot = cfg.getInt("gui.profile-menu.cp-slot", 11)
        profileStreakSlot = cfg.getInt("gui.profile-menu.streak-slot", 15)
        profileBackSlot = cfg.getInt("gui.profile-menu.back-slot", 22)
        profileCpMaterial = parseMaterial(cfg.getString("gui.profile-menu.cp-material"), Material.GOLDEN_SWORD)
        profileStreakMaterial = parseMaterial(cfg.getString("gui.profile-menu.streak-material"), Material.EXPERIENCE_BOTTLE)
        profileBackMaterial = parseMaterial(cfg.getString("gui.profile-menu.back-material"), Material.ARROW)
        profileBackName = cfg.getString("gui.profile-menu.back-name", "&7Back to Tactical Hub")!!

        adminTitle = cfg.getString("gui.admin.title", "&8OmniCombatCore - Admin Panel")!!
        adminSize = normalizeSize(cfg.getInt("gui.admin.size", 36))
        val modButtons = LinkedHashMap<String, ModuleButtonSpec>()
        val modSec = cfg.getConfigurationSection("gui.admin.modules")
        if (modSec != null) {
            for (key in modSec.getKeys(false)) {
                modButtons[key] = ModuleButtonSpec(
                    slot = modSec.getInt("$key.slot", 10),
                    enabledMaterial = parseMaterial(modSec.getString("$key.enabled-material"), Material.LIME_DYE),
                    disabledMaterial = parseMaterial(modSec.getString("$key.disabled-material"), Material.GRAY_DYE),
                    name = modSec.getString("$key.name", key)!!,
                    lore = modSec.getStringList("$key.lore")
                )
            }
        }
        adminModuleButtons = modButtons
        adminGiveDraughtButton = readButton(cfg, "gui.admin.give-draught", 20, Material.MILK_BUCKET, "&bGive Cleanse Draught")
        adminTestStreakButton = readButton(cfg, "gui.admin.test-streak", 22, Material.REDSTONE, "&cSet Test Streak (+5)")
        adminReloadButton = readButton(cfg, "gui.admin.reload", 24, Material.LIME_CONCRETE, "&aReload Configuration")
        adminBackButton = readButton(cfg, "gui.admin.back", 31, Material.ARROW, "&7Back to Tactical Hub")

        val msgMap = LinkedHashMap<String, String>()
        val msgSec = cfg.getConfigurationSection("messages")
        if (msgSec != null) {
            for (key in msgSec.getKeys(false)) {
                msgMap[key] = msgSec.getString(key, "") ?: ""
            }
        }
        messages = msgMap
    }

    fun isModuleEnabled(moduleKey: String): Boolean = when (moduleKey.lowercase(Locale.ROOT)) {
        "affinity" -> affinityEnabled
        "stances" -> stancesEnabled
        "momentum" -> momentumEnabled
        "hex-curses" -> hexCursesEnabled
        "combat-power" -> combatPowerEnabled
        "killstreak" -> killstreakEnabled
        else -> false
    }

    fun setModuleEnabled(moduleKey: String, enabled: Boolean) {
        val key = moduleKey.lowercase(Locale.ROOT)
        when (key) {
            "affinity" -> affinityEnabled = enabled
            "stances" -> stancesEnabled = enabled
            "momentum" -> momentumEnabled = enabled
            "hex-curses" -> hexCursesEnabled = enabled
            "combat-power" -> combatPowerEnabled = enabled
            "killstreak" -> killstreakEnabled = enabled
            else -> return
        }
        plugin.config.set("modules.$key", enabled)
        plugin.saveConfig()
    }

    fun affinity(id: String): AffinityDefinition? = affinities[id.uppercase(Locale.ROOT)]

    fun defaultAffinityDef(): AffinityDefinition =
        affinities[defaultElement] ?: affinities.values.firstOrNull() ?: AffinityDefinition("NEUTRAL", "Neutral", "&7", Material.IRON_INGOT, "CRIT", "", "")

    fun stance(id: String): StanceDefinition? = stances[id.uppercase(Locale.ROOT)]

    fun defaultStanceDef(): StanceDefinition =
        stances[defaultStance] ?: stances.values.firstOrNull() ?: StanceDefinition("BALANCED", "Balanced", "&a", Material.IRON_SWORD, "", 0.0, 0.0, 0.0, 0.0)

    fun prefix(): String = messages["prefix"] ?: "&8[&cOmniCombatCore&8] &r"

    fun message(key: String, fallback: String = ""): String = messages[key] ?: fallback

    fun parseMaterial(raw: String?, fallback: Material): Material {
        if (raw.isNullOrBlank()) return fallback
        return Material.matchMaterial(raw.trim().uppercase(Locale.ROOT)) ?: fallback
    }

    private fun normalizeSize(raw: Int): Int {
        val clamped = raw.coerceIn(9, 54)
        return ((clamped + 8) / 9) * 9
    }

    private fun readButton(cfg: FileConfiguration, path: String, defaultSlot: Int, defaultMat: Material, defaultName: String): GuiButtonSpec {
        return GuiButtonSpec(
            slot = cfg.getInt("$path.slot", defaultSlot),
            material = parseMaterial(cfg.getString("$path.material"), defaultMat),
            name = cfg.getString("$path.name", defaultName)!!,
            lore = cfg.getStringList("$path.lore")
        )
    }
}
