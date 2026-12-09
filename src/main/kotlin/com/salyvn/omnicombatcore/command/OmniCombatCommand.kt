package com.salyvn.omnicombatcore.command

import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.salyvn.omnicombatcore.OmniCombatCorePlugin
import com.salyvn.omnicombatcore.util.CombatUtil
import com.salyvn.omnicombatcore.util.TextUtil
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import java.util.Locale

class OmniCombatCommand(private val plugin: OmniCombatCorePlugin) {

    private val validModules = listOf("affinity", "stances", "momentum", "hex-curses", "combat-power", "killstreak")

    @Suppress("UnstableApiUsage")
    fun register() {
        plugin.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val root = Commands.literal("combat")
                .requires { it.sender.hasPermission("omnicombatcore.use") || it.sender.hasPermission("omnicombatcore.admin") }
                .executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.guiModule.openHub(player)
                    1
                }
                .then(
                    Commands.literal("admin")
                        .requires { it.sender.hasPermission("omnicombatcore.admin") }
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.guiModule.openAdminGui(player)
                            1
                        }
                )
                .then(
                    Commands.literal("affinity")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.guiModule.openAffinityMenu(player)
                            1
                        }
                        .then(
                            Commands.argument("element", StringArgumentType.word())
                                .suggests { _, builder ->
                                    for (id in plugin.suiteConfig.affinities.keys) builder.suggest(id)
                                    builder.buildFuture()
                                }
                                .executes { ctx ->
                                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                                    val el = StringArgumentType.getString(ctx, "element")
                                    plugin.affinity.setAffinity(player, el)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("stance")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.guiModule.openStanceMenu(player)
                            1
                        }
                        .then(
                            Commands.argument("stance", StringArgumentType.word())
                                .suggests { _, builder ->
                                    for (id in plugin.suiteConfig.stances.keys) builder.suggest(id)
                                    builder.buildFuture()
                                }
                                .executes { ctx ->
                                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                                    val st = StringArgumentType.getString(ctx, "stance")
                                    plugin.stances.swapStance(player, st)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("cp")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            reportCp(player, player)
                            1
                        }
                        .then(
                            Commands.argument("player", StringArgumentType.word())
                                .executes { ctx ->
                                    val sender = ctx.source.sender
                                    val name = StringArgumentType.getString(ctx, "player")
                                    val target = Bukkit.getPlayerExact(name)
                                    if (target == null) {
                                        sendMsg(sender, "player-offline", "%player%" to name)
                                        return@executes 1
                                    }
                                    reportCp(sender, target)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("streak")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            reportStreak(player, player)
                            1
                        }
                        .then(
                            Commands.argument("player", StringArgumentType.word())
                                .executes { ctx ->
                                    val sender = ctx.source.sender
                                    val name = StringArgumentType.getString(ctx, "player")
                                    val target = Bukkit.getPlayerExact(name)
                                    if (target == null) {
                                        sendMsg(sender, "player-offline", "%player%" to name)
                                        return@executes 1
                                    }
                                    reportStreak(sender, target)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("cleanse")
                        .requires { it.sender.hasPermission("omnicombatcore.admin") }
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.hex.cleanse(player)
                            1
                        }
                )
                .then(
                    Commands.literal("give")
                        .requires { it.sender.hasPermission("omnicombatcore.admin") }
                        .then(
                            Commands.literal("draught")
                                .executes { ctx ->
                                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                                    val item = plugin.hex.createCleanseDraught(1)
                                    val rem = player.inventory.addItem(item)
                                    for (drop in rem.values) player.world.dropItemNaturally(player.location, drop)
                                    sendMsg(player, "draught-given")
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("setstreak")
                        .requires { it.sender.hasPermission("omnicombatcore.admin") }
                        .then(
                            Commands.argument("player", StringArgumentType.word())
                                .then(
                                    Commands.argument("count", IntegerArgumentType.integer(0, 1000))
                                        .executes { ctx ->
                                            val sender = ctx.source.sender
                                            val name = StringArgumentType.getString(ctx, "player")
                                            val count = IntegerArgumentType.getInteger(ctx, "count")
                                            val target = Bukkit.getPlayerExact(name)
                                            if (target == null) {
                                                sendMsg(sender, "player-offline", "%player%" to name)
                                                return@executes 1
                                            }
                                            plugin.killStreak.setStreak(target, count)
                                            sendMsg(sender, "streak-set", "%player%" to target.name, "%count%" to count.toString())
                                            1
                                        }
                                )
                        )
                )
                .then(
                    Commands.literal("toggle")
                        .requires { it.sender.hasPermission("omnicombatcore.admin") }
                        .then(
                            Commands.argument("module", StringArgumentType.word())
                                .suggests { _, builder ->
                                    for (m in validModules) builder.suggest(m)
                                    builder.buildFuture()
                                }
                                .executes { ctx ->
                                    val sender = ctx.source.sender
                                    val key = StringArgumentType.getString(ctx, "module").lowercase(Locale.ROOT)
                                    if (key !in validModules) {
                                        sendMsg(sender, "unknown-module", "%module%" to key)
                                        return@executes 1
                                    }
                                    val next = !plugin.suiteConfig.isModuleEnabled(key)
                                    plugin.toggleModule(key, next)
                                    val state = if (next) plugin.suiteConfig.stateEnabledText else plugin.suiteConfig.stateDisabledText
                                    sendMsg(sender, "module-toggled", "%module%" to key, "%state%" to state)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("reload")
                        .requires { it.sender.hasPermission("omnicombatcore.admin") }
                        .executes { ctx ->
                            plugin.reload()
                            sendMsg(ctx.source.sender, "reloaded")
                            1
                        }
                )
                .then(
                    Commands.literal("version")
                        .executes { ctx ->
                            val latest = plugin.updateChecker.latestVersion ?: plugin.updateChecker.currentVersion
                            sendMsg(
                                ctx.source.sender,
                                "version-info",
                                "%current%" to plugin.updateChecker.currentVersion,
                                "%latest%" to latest
                            )
                            1
                        }
                )
                .build()

            event.registrar().register(root, "OmniCombatCore unified tactical combat commands", listOf("oc", "omnicombat", "stance", "affinity"))
        }
    }

    private fun reportCp(sender: CommandSender, target: Player) {
        val bd = plugin.combatPower.calculate(target)
        sendMsg(
            sender,
            "cp-report",
            "%player%" to target.name,
            "%cp%" to CombatUtil.formatInt(bd.total),
            "%armor%" to bd.armorScore.toString(),
            "%weapon%" to bd.weaponScore.toString(),
            "%enchants%" to bd.enchantScore.toString(),
            "%health%" to bd.healthScore.toString()
        )
    }

    private fun reportStreak(sender: CommandSender, target: Player) {
        sendMsg(
            sender,
            "streak-report",
            "%player%" to target.name,
            "%current%" to plugin.killStreak.currentStreak(target.uniqueId).toString(),
            "%best%" to plugin.killStreak.bestStreak(target.uniqueId).toString()
        )
    }

    private fun requirePlayer(sender: CommandSender): Player? {
        val player = sender as? Player
        if (player == null) sendMsg(sender, "player-only")
        return player
    }

    private fun sendMsg(sender: CommandSender, key: String, vararg replacements: Pair<String, String>) {
        var text = plugin.suiteConfig.prefix() + plugin.suiteConfig.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        sender.sendMessage(TextUtil.colorize(text))
    }
}
