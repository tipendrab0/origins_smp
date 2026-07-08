package com.server.origins.commands;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles the {@code /origins} command and all its subcommands.
 *
 * <p>Subcommands:
 * <ul>
 *   <li><b>menu</b> — Opens the main Origins GUI (requires {@code origins.command})</li>
 *   <li><b>power set &lt;player&gt; &lt;power&gt;</b> — Sets a player's power (requires {@code origins.admin})</li>
 *   <li><b>power list</b> — Lists all registered powers (requires {@code origins.command})</li>
 *   <li><b>power info</b> — Shows the sender's power details (requires {@code origins.command})</li>
 *   <li><b>reload</b> — Reloads config (requires {@code origins.admin})</li>
 * </ul>
 */
public class OriginsCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_COMMAND = "origins.command";
    private static final String PERM_ADMIN = "origins.admin";

    private final Main plugin;

    public OriginsCommand(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    /** Register the executor and tab completer. */
    public void register() {
        var cmd = plugin.getCommand("origins");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "menu" -> handleMenu(sender);
            case "power" -> handlePower(sender, args);
            case "reload" -> handleReload(sender);
            default -> { sendHelp(sender, label); yield true; }
        };
    }

    // ──────────────────────────────────────────────
    //  Subcommand handlers
    // ──────────────────────────────────────────────

    private boolean handleMenu(@NotNull CommandSender sender) {
        if (!checkPerm(sender, PERM_COMMAND)) return true;
        if (!requirePlayer(sender)) return true;

        Player player = (Player) sender;
        PlayerData data = plugin.getPlayerDataManager().loadOrCreate(player);
        plugin.getUIManager().openMainMenu(player, data);
        return true;
    }

    private boolean handlePower(@NotNull CommandSender sender, @NotNull String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /origins power <set|list|info>");
            return true;
        }
        return switch (args[1].toLowerCase()) {
            case "set" -> handlePowerSet(sender, args);
            case "list" -> handlePowerList(sender);
            case "info" -> handlePowerInfo(sender);
            default -> { sender.sendMessage("§cUsage: /origins power <set|list|info>"); yield true; }
        };
    }

    /** /origins power set <player> <power> — admin only. */
    private boolean handlePowerSet(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /origins power set <player> <power>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found: " + args[2]);
            return true;
        }

        Power power = plugin.getPowerManager().getPower(args[3]);
        if (power == null) {
            sender.sendMessage("§cUnknown power: " + args[3]);
            sender.sendMessage("§7Available: " + String.join(", ",
                    plugin.getPowerManager().getAllPowers().stream()
                            .map(Power::getId).collect(Collectors.toList())));
            return true;
        }

        plugin.getPowerManager().setPlayerPower(target, power);
        PlayerData data = plugin.getPlayerDataManager().loadOrCreate(target);
        data.setPowerId(power.getId());
        data.setSelectedAbilityIndex(0);

        // Update Origin Core PDC
        var oc = plugin.getItemManager().getOriginCore();
        var mainHand = target.getInventory().getItemInMainHand();
        if (oc.isItem(mainHand)) {
            oc.setSelectedAbility(mainHand, 0);
        } else {
            var offHand = target.getInventory().getItemInOffHand();
            if (oc.isItem(offHand)) oc.setSelectedAbility(offHand, 0);
        }

        sender.sendMessage("§aSet §e" + target.getName() + "'s §apower to §e" + stripColor(power.getName()));
        target.sendMessage("§aYour power has been set to §e" + stripColor(power.getName()));
        return true;
    }

    /** /origins power list — shows all registered powers. */
    private boolean handlePowerList(@NotNull CommandSender sender) {
        if (!checkPerm(sender, PERM_COMMAND)) return true;

        var powers = plugin.getPowerManager().getAllPowers();
        sender.sendMessage("§d✦ §5Available Origins Powers §d✦");
        for (Power p : powers) {
            sender.sendMessage("  §e" + stripColor(p.getName()));
            sender.sendMessage("    §7" + p.getDescription());
            sender.sendMessage("    §8Abilities: " + p.getAbilities().size());
        }
        sender.sendMessage("§7Total: §f" + powers.size() + " §7powers registered.");
        return true;
    }

    /** /origins power info — shows the sender's power details. */
    private boolean handlePowerInfo(@NotNull CommandSender sender) {
        if (!checkPerm(sender, PERM_COMMAND)) return true;
        if (!requirePlayer(sender)) return true;

        Player p = (Player) sender;
        PlayerData data = plugin.getPlayerDataManager().getCached(p.getUniqueId());
        Power power = plugin.getPowerManager().getPlayerPower(p);

        if (data == null) {
            p.sendMessage("§cNo player data loaded. Try rejoining.");
            return true;
        }
        if (power == null) {
            p.sendMessage("§cYou don't have an origin power! Use an Awakening Shard to unlock one.");
            return true;
        }

        p.sendMessage("§d✦ §5Your Origin Power §d✦");
        p.sendMessage("  §e" + stripColor(power.getName()));
        p.sendMessage("    §7" + power.getDescription());
        p.sendMessage("");
        p.sendMessage(" §8├─ §bEnergy: §e" + String.format("%.0f", data.getEnergy())
                + "§8/§e" + String.format("%.0f", data.getMaxEnergy()));
        p.sendMessage(" §8├─ §dStrain: §e" + String.format("%.0f", data.getStrain()) + "%");
        p.sendMessage(" §8└─ §aAbilities:");

        var abilities = power.getAbilities();
        for (int i = 0; i < abilities.size(); i++) {
            var a = abilities.get(i);
            boolean active = (i == data.getSelectedAbilityIndex());
            p.sendMessage("     " + (active ? "§6▶" : "§8 ") + " "
                    + (active ? "§e" : "§7") + a.getName()
                    + " §8(" + (int) a.getEnergyCost() + "⚡, "
                    + (a.getCooldownMillis() / 1000) + "s cd)");
        }
        return true;
    }

    /** /origins reload — reloads config.yml from disk (live balancing). */
    private boolean handleReload(@NotNull CommandSender sender) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        plugin.getConfigManager().load();
        sender.sendMessage("§aOrigins configuration reloaded successfully. Ability values updated.");
        return true;
    }

    // ──────────────────────────────────────────────
    //  Tab completion
    // ──────────────────────────────────────────────

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                 @NotNull Command command,
                                                 @NotNull String alias,
                                                 @NotNull String[] args) {
        if (args.length == 1)
            return filter(args[0], "menu", "power", "reload");

        if (args.length == 2 && args[0].equalsIgnoreCase("power"))
            return filter(args[1], "set", "list", "info");

        if (args.length == 3 && args[0].equalsIgnoreCase("power") && args[1].equalsIgnoreCase("set"))
            return filter(args[2], Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName).toList());

        if (args.length == 4 && args[0].equalsIgnoreCase("power") && args[1].equalsIgnoreCase("set"))
            return filter(args[3], plugin.getPowerManager().getAllPowers().stream()
                    .map(Power::getId).toList());

        return List.of();
    }

    // ──────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────

    private void sendHelp(@NotNull CommandSender sender, @NotNull String label) {
        sender.sendMessage("§d✦ §5Origins Commands §d✦");
        sender.sendMessage("§d/" + label + " menu§7 — Open the Origins menu");
        sender.sendMessage("§d/" + label + " power info§7 — Show your power details");
        sender.sendMessage("§d/" + label + " power list§7 — List all powers");
        if (sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage("§d/" + label + " power set <player> <power>§7 — Set a player's power");
            sender.sendMessage("§d/" + label + " reload§7 — Reload config");
        }
    }

    private boolean checkPerm(@NotNull CommandSender sender, @NotNull String perm) {
        if (sender.hasPermission(perm)) return true;
        sender.sendMessage("§cYou don't have permission: " + perm);
        return false;
    }

    private boolean requirePlayer(@NotNull CommandSender sender) {
        if (sender instanceof Player) return true;
        sender.sendMessage("§cThis command can only be used by players.");
        return false;
    }

    private @NotNull List<String> filter(@NotNull String input, @NotNull List<String> options) {
        String lower = input.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(lower)).toList();
    }

    private @NotNull List<String> filter(@NotNull String input, @NotNull String... options) {
        return filter(input, List.of(options));
    }

    private @NotNull String stripColor(@NotNull String input) {
        // Remove both legacy § codes and MiniMessage tags
        return input.replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "")
                .trim();
    }
}
