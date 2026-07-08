package com.server.origins.commands;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import com.server.origins.powers.PowerTier;
import com.server.origins.utils.EffectUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles the {@code /origin} command with the following subcommands:
 *
 * <p><b>Player commands</b> (default permission):
 * <ul>
 *   <li>{@code /origin menu} — Opens the GUI Selector/Reroll Menu</li>
 *   <li>{@code /origin info} — Shows power details, traits, and Soul Energy</li>
 * </ul>
 *
 * <p><b>Admin commands</b> ({@code origins.admin}):
 * <ul>
 *   <li>{@code /origin stats [player]} — Show player stats (kills, history, soul extremes)</li>
 *   <li>{@code /origin set <player> <power>} — Force-assign a power</li>
 *   <li>{@code /origin energy <player> <add|remove|set> <amount>} — Modify Soul Energy</li>
 *   <li>{@code /origin shard <player> <amount>} — Give Awakening Shards</li>
 *   <li>{@code /origin reset <player>} — Wipe data, reset energy, return to pool</li>
 * </ul>
 */
public class OriginCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_ADMIN = "origins.admin";

    private final Main plugin;

    public OriginCommand(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        var cmd = plugin.getCommand("origin");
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
            case "info" -> handleInfo(sender);
            case "list" -> handleList(sender);
            case "howto" -> handleHowto(sender);
            case "rarity" -> handleRarity(sender);
            case "stats" -> handleStats(sender, args);
            case "set" -> handleSet(sender, args);
            case "energy" -> handleEnergy(sender, args);
            case "shard" -> handleShard(sender, args);
            case "reset" -> handleReset(sender, args);
            case "reload" -> handleReload(sender);
            default -> { sendHelp(sender, label); yield true; }
        };
    }

    // ──────────────────────────────────────────────
    //  Player Commands
    // ──────────────────────────────────────────────

    /**
     * /origin menu — opens the main Origins GUI.
     */
    private boolean handleMenu(@NotNull CommandSender sender) {
        if (!requirePlayer(sender)) return true;

        Player player = (Player) sender;
        PlayerData data = plugin.getPlayerDataManager().loadOrCreate(player);
        plugin.getUIManager().openMainMenu(player, data);
        return true;
    }

    /**
     * /origin info — prints formatted details about the player's power.
     */
    private boolean handleInfo(@NotNull CommandSender sender) {
        if (!requirePlayer(sender)) return true;

        Player player = (Player) sender;
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        Power power = plugin.getPowerManager().getPlayerPower(player);

        if (data == null) {
            player.sendMessage("§cNo player data loaded. Try rejoining.");
            return true;
        }

        player.sendMessage("§d✦ §5Your Origin Profile §d✦");

        if (power == null) {
            player.sendMessage("  §cNo power assigned. Use an Awakening Shard to unlock one.");
            return true;
        }

        player.sendMessage("  §e" + stripColor(power.getName()) + " " + power.getTier().getDisplay());
        player.sendMessage("    §7" + power.getDescription());
        player.sendMessage("");

        // Energy
        player.sendMessage(" §8├─ §bEnergy: §e" + String.format("%.0f", data.getEnergy())
                + "§8/§e" + String.format("%.0f", data.getMaxEnergy()));

        // Soul Energy with indicator
        String soulStr = formatSoulEnergy(data.getSoulEnergy());
        player.sendMessage(" §8├─ §5Soul Energy: " + soulStr);

        // Strain
        player.sendMessage(" §8├─ §dStrain: §e" + String.format("%.0f", data.getStrain()) + "%");

        // Current ability
        var abilities = power.getAbilities();
        int selected = data.getSelectedAbilityIndex();
        if (selected >= 0 && selected < abilities.size()) {
            player.sendMessage(" §8├─ §aSelected: §e" + abilities.get(selected).getName());
        }

        // Soul state warning
        if (data.isSoulPristine()) {
            player.sendMessage(" §8└─ §a✦ Pristine Soul — Double energy regeneration!");
        } else if (data.isSoulBroken()) {
            player.sendMessage(" §8└─ §c☠ Broken Soul — Abilities locked!");
        } else {
            player.sendMessage(" §8└─ §7" + power.getAbilities().size() + " abilities available");
        }

        // List abilities
        if (!abilities.isEmpty()) {
            player.sendMessage("");
            player.sendMessage("  §dAbilities:");
            for (int i = 0; i < abilities.size(); i++) {
                var a = abilities.get(i);
                boolean active = (i == selected);
                player.sendMessage("    " + (active ? "§6▶" : "§8 ") + " "
                        + (active ? "§e" : "§7") + a.getName()
                        + " §8(" + (int) a.getEnergyCost() + "⚡, "
                        + (a.getCooldownMillis() / 1000) + "s cd)");
            }
        }
        return true;
    }

    // ──────────────────────────────────────────────
    //  Admin Commands
    // ──────────────────────────────────────────────

    /**
     * /origin set <player> <power> — force-assign a power.
     */
    private boolean handleSet(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /origin set <player> <power>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found: " + args[1]);
            return true;
        }

        Power power = plugin.getPowerManager().getPower(args[2]);
        if (power == null) {
            sender.sendMessage("§cUnknown power: " + args[2]);
            sender.sendMessage("§7Available: " + String.join(", ",
                    plugin.getPowerManager().getAllPowers().stream()
                            .map(Power::getId).collect(Collectors.toList())));
            return true;
        }

        applyPower(target, power);
        sender.sendMessage("§aSet §e" + target.getName() + "'s §apower to §e" + stripColor(power.getName()));
        target.sendMessage("§aYour power has been set to §e" + stripColor(power.getName()));

        // Celebration fireworks for the target
        spawnCelebrationFireworks(target);
        return true;
    }

    /**
     * /origin energy <player> <add|remove|set> <amount> — modify Soul Energy.
     */
    private boolean handleEnergy(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /origin energy <player> <add|remove|set> <amount>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found: " + args[1]);
            return true;
        }

        PlayerData data = plugin.getPlayerDataManager().loadOrCreate(target);
        if (data == null) {
            sender.sendMessage("§cCould not load data for " + target.getName());
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount: " + args[3]);
            return true;
        }

        switch (args[2].toLowerCase()) {
            case "add" -> data.addSoulEnergy(amount);
            case "remove" -> data.addSoulEnergy(-amount);
            case "set" -> data.setSoulEnergy(amount);
            default -> {
                sender.sendMessage("§cUsage: /origin energy <player> <add|remove|set> <amount>");
                return true;
            }
        }

        plugin.getVitalityManager().updatePlayerState(target, data);
        sender.sendMessage("§a" + args[2].substring(0, 1).toUpperCase()
                + args[2].substring(1) + " §e" + amount + " §aSoul Energy for §e" + target.getName());
        target.sendMessage("§aYour Soul Energy has been modified.");

        double soul = data.getSoulEnergy();
        String indicator = formatSoulEnergy(soul);
        target.sendMessage("§5Soul Energy: " + indicator);
        return true;
    }

    /**
     * /origin shard <player> <amount> — give Awakening Shards.
     */
    private boolean handleShard(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /origin shard <player> <amount>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found: " + args[1]);
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount: " + args[2]);
            return true;
        }

        if (amount <= 0 || amount > 64) {
            sender.sendMessage("§cAmount must be between 1 and 64.");
            return true;
        }

        ItemStack shard = plugin.getItemManager().createAwakeningShard();
        shard.setAmount(amount);

        var remaining = target.getInventory().addItem(shard);
        if (!remaining.isEmpty()) {
            target.getWorld().dropItem(target.getLocation(), remaining.get(0));
            sender.sendMessage("§e" + target.getName() + "'s §ainventory was full — shards dropped on ground.");
        }

        sender.sendMessage("§aGave §e" + amount + " §aAwakening Shard(s) to §e" + target.getName());
        target.sendMessage("§aYou received §e" + amount + " §aAwakening Shard(s).");
        return true;
    }

    /**
     * /origin reset <player> — wipe data, reset energy to 0, return to pool.
     */
    private boolean handleReset(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /origin reset <player>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found: " + args[1]);
            return true;
        }

        PlayerData data = plugin.getPlayerDataManager().getCached(target.getUniqueId());
        if (data != null) {
            data.setPowerId("none");
            data.setSoulEnergy(0.0);
            data.setEnergy(100.0);
            data.setStrain(0.0);
            data.setSelectedAbilityIndex(0);
        }

        // Remove power assignment
        plugin.getPowerManager().removePlayerPower(target);
        plugin.getCooldownManager().clearPlayer(target);

        // Save and re-cache
        if (data != null) {
            plugin.getPlayerDataManager().save(data);
        }

        sender.sendMessage("§aReset §e" + target.getName() + "'s §aorigin data. They are now in the player pool.");
        target.sendMessage("§cYour origin has been reset by an admin.");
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
            return filter(args[0], "menu", "info", "list", "howto", "rarity", "stats", "set", "energy", "shard", "reset", "reload");

        if (args.length == 2) {
            return switch (args[0].toLowerCase()) {
                case "stats", "set", "energy", "shard", "reset" -> filter(args[1],
                        Bukkit.getOnlinePlayers().stream()
                                .map(Player::getName).toList());
                default -> List.of();
            };
        }

        if (args.length == 3) {
            return switch (args[0].toLowerCase()) {
                case "set" -> filter(args[2], plugin.getPowerManager().getAllPowers().stream()
                        .map(Power::getId).toList());
                case "energy" -> filter(args[2], "add", "remove", "set");
                default -> List.of();
            };
        }

        return List.of();
    }

    // ──────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────

    // ──────────────────────────────────────────────
    //  How to play guide
    // ──────────────────────────────────────────────

    /**
     * /origin howto — explains the Origin Core controls: how to cycle
     * abilities, cast them, and understand the UI elements.
     */
    private boolean handleHowto(@NotNull CommandSender sender) {
        sender.sendMessage("§d✦ §5How to Use the Origin Core §d✦");
        sender.sendMessage("");
        sender.sendMessage(" §eYour Origin Core §7(Nether Star in hotbar slot 9)");
        sender.sendMessage(" §7is the key to using your powers.");
        sender.sendMessage("");
        sender.sendMessage(" §b▶ §3Left-Click §7(air/block): §fCycle to the next ability");
        sender.sendMessage(" §7  Each cycle shows the ability name in your action bar.");
        sender.sendMessage("");
        sender.sendMessage(" §b▶ §3Right-Click §7(air/block): §fCast the selected ability");
        sender.sendMessage(" §7  Uses energy (⚡) and triggers a cooldown (⏳).");
        sender.sendMessage("");
        sender.sendMessage(" §b▶ §3Shift + Right-Click: §fCast Ability 2 (Ultimate)");
        sender.sendMessage(" §7  Skips the selected ability and directly casts");
        sender.sendMessage(" §7  the second ability in your power's kit.");
        sender.sendMessage("");
        sender.sendMessage(" §d✦ Tips:");
        sender.sendMessage(" §7  • Check your §e/origin info§7 to see stats and cooldowns");
        sender.sendMessage(" §7  • The §bBossBar§7 at the top shows your energy");
        sender.sendMessage(" §7  • The §7action bar shows power name, cooldowns & strain");
        sender.sendMessage(" §7  • §8§lSoul Energy§7 (Blessing) determines your power");
        sender.sendMessage(" §7  • If your soul breaks, use an §dAwakening Shard§7 to recover");
        sender.sendMessage(" §7  • §cNullification Shackles§7 in offhand suppress all powers");
        return true;
    }

    // ──────────────────────────────────────────────
    //  Player stats
    // ──────────────────────────────────────────────

    /**
     * /origin stats [player] — displays player stats: kills, deaths, K/D,
     * power history, pristine/broken counts, and soul energy extremes.
     * Without arguments, shows your own stats.
     * With a player name, shows that player's stats.
     *
     * <p>Requires {@code origins.admin} permission.</p>
     */
    private boolean handleStats(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;

        Player target;
        String targetName;

        if (args.length >= 2) {
            // Specific player lookup
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found: " + args[1]);
                return true;
            }
            targetName = target.getName();
        } else {
            // Own stats — require player
            if (!requirePlayer(sender)) return true;
            target = (Player) sender;
            targetName = "Your";
        }

        PlayerData data = plugin.getPlayerDataManager().getCached(target.getUniqueId());
        if (data == null) {
            sender.sendMessage("§cNo stats data found for " + target.getName());
            return true;
        }

        Power power = plugin.getPowerManager().getPlayerPower(target);
        String powerName = power != null ? stripColor(power.getName()) : "§7None";

        // ── Header ──
        String header = args.length >= 2
                ? "§d✦ §5Stats: §e" + targetName
                : "§d✦ §5Your Origin Stats §d✦";
        sender.sendMessage(header);
        sender.sendMessage("");

        // ── Combat ──
        sender.sendMessage(" §8┌─ §cCombat §8");
        sender.sendMessage(" §8├─ §6Kills: §e" + data.getTotalKills());
        sender.sendMessage(" §8├─ §7Deaths: §e" + data.getTotalDeaths());
        sender.sendMessage(" §8├─ §bK/D Ratio: §e" + String.format("%.2f", data.getKDRatio()));
        sender.sendMessage(" §8└─ §5Current Power: §e" + powerName);
        sender.sendMessage("");

        // ── Soul Energy ──
        String soulStr = formatSoulEnergy(data.getSoulEnergy());
        sender.sendMessage(" §8┌─ §5Soul Energy §8");
        sender.sendMessage(" §8├─ §dCurrent: " + soulStr);
        sender.sendMessage(" §8├─ §aHighest: §e" + String.format("%.1f", data.getHighestSoulEnergy()));
        sender.sendMessage(" §8├─ §cLowest: §e" + String.format("%.1f", data.getLowestSoulEnergy()));
        sender.sendMessage(" §8├─ §bPristine times: §e" + data.getPristineCount());
        sender.sendMessage(" §8└─ §cBroken times: §e" + data.getBrokenCount());
        sender.sendMessage("");

        // ── Power History ──
        var history = data.getPowerHistory();
        if (history.isEmpty()) {
            sender.sendMessage(" §8└─ §7Power History: §8None yet");
        } else {
            sender.sendMessage(" §8└─ §dPower History: §8" + history.size() + " total");
            // Show last 5 powers (most recent first)
            int start = Math.max(0, history.size() - 5);
            for (int i = history.size() - 1; i >= start; i--) {
                String hPower = history.get(i);
                var hPowerObj = plugin.getPowerManager().getPower(hPower);
                String formatted = hPowerObj != null
                        ? stripColor(hPowerObj.getName())
                        : hPower;
                boolean isCurrent = power != null && power.getId().equals(hPower);
                sender.sendMessage("    " + (isCurrent ? "§6▶ " : "§8  ") + "§7" + formatted);
            }
        }

        return true;
    }

    // ──────────────────────────────────────────────
    //  List all powers
    // ──────────────────────────────────────────────

    /**
     * /origin list — displays all assignable powers (excluding Sovereign)
     * with their abilities, energy costs, cooldowns, and damage values.
     */
    private boolean handleList(@NotNull CommandSender sender) {
        var powers = plugin.getPowerManager().getAssignablePowers();

        if (powers.isEmpty()) {
            sender.sendMessage("§cNo powers are currently registered.");
            return true;
        }

        sender.sendMessage("§d✦ §5Available Powers §d✦");
        sender.sendMessage("§8" + powers.size() + " total");

        boolean first = true;
        for (var power : powers) {
            if (!first) {
                sender.sendMessage("");
            }
            first = false;

            // Power header line
            sender.sendMessage(" §e" + stripColor(power.getName()) + " §8(§7" + power.getId() + "§8)");

            // Abilities
            var abilities = power.getAbilities();
            if (abilities.isEmpty()) {
                sender.sendMessage("   §7No abilities");
            } else {
                for (int i = 0; i < abilities.size(); i++) {
                    var a = abilities.get(i);
                    StringBuilder line = new StringBuilder();
                    line.append("   §8└─ §" + (i == 0 ? 'b' : 'a'));
                    line.append(a.getName());
                    line.append(" §8(§e" + (int) a.getEnergyCost() + "⚡§8, §7");
                    line.append(a.getCooldownMillis() / 1000 + "s cd§8");
                    if (a.getDamage() > 0) {
                        line.append(", §c" + (int) (a.getDamage() / 2) + "❤ dmg§8");
                    }
                    line.append(")");
                    sender.sendMessage(line.toString());
                }
            }
        }

        return true;
    }

    // ──────────────────────────────────────────────
    //  Rarity information
    // ──────────────────────────────────────────────

    /**
     * /origin rarity — shows the drop rate / pool distribution of each tier.
     */
    private boolean handleRarity(@NotNull CommandSender sender) {
        var powers = plugin.getPowerManager().getAssignablePowers();
        if (powers.isEmpty()) {
            sender.sendMessage("§cNo powers are registered. The pool is empty.");
            return true;
        }

        int totalPool = plugin.getPowerManager().getActivePool().size();
        int totalPowers = powers.size();

        if (totalPool == 0) {
            sender.sendMessage("§cThe draft pool hasn't been initialized yet. Try again after the server finishes loading.");
            return true;
        }

        sender.sendMessage("§d✦ §5Power Rarity & Pool Distribution §d✦");
        sender.sendMessage("");

        sender.sendMessage(" §8┌─ §7Pool: §e" + totalPool + " §7entries across §e" + totalPowers + " §7powers");
        sender.sendMessage(" §8└─ §7Sovereign (Mythic) is admin-only and excluded from the pool");
        sender.sendMessage("");

        for (PowerTier tier : PowerTier.values()) {
            if (tier == PowerTier.MYTHIC) {
                // Mythic is special — show separately
                sender.sendMessage(" §8┌─ " + tier.getDisplay());
                sender.sendMessage(" §8├─ §70 copies — Admin only via /origin set");
                sender.sendMessage(" §8└─ §7In-game effects: " + formatTierEffects(tier));
                continue;
            }

            // Count powers at this tier
            long count = powers.stream().filter(p -> p.getTier() == tier).count();
            if (count == 0) continue;

            // Calculate copies
            int copiesPerPower = Math.max(1, tier.getPoolWeight() / 5);
            int tierCopies = (int) count * copiesPerPower;
            double pct = totalPool > 0 ? (tierCopies * 100.0 / totalPool) : 0;

            // Individual power odds
            double eachPct = totalPool > 0 ? (copiesPerPower * 100.0 / totalPool) : 0;

            sender.sendMessage(" §8┌─ " + tier.getDisplay());
            sender.sendMessage(" §8├─ §7" + count + " powers × " + copiesPerPower + " copies each = §e" + tierCopies + " §7entries (§e" + String.format("%.1f", pct) + "%§7 of pool)");
            sender.sendMessage(" §8├─ §7Each power: §e" + String.format("%.1f", eachPct) + "%§7 chance per draft");
            sender.sendMessage(" §8├─ §7Reroll cost: §e" + getRerollCostForTier(tier) + " §7shards (guaranteed)");
            sender.sendMessage(" §8└─ §7Effects: " + formatTierEffects(tier));
            sender.sendMessage("");
        }

        sender.sendMessage("§7Tip: Use §e/origin set <player> <power>§7 to assign any power directly.");
        return true;
    }

    private int getRerollCostForTier(@NotNull PowerTier tier) {
        return switch (tier) {
            case COMMON -> 5;
            case UNCOMMON -> 8;
            case RARE -> 15;
            case EPIC -> 25;
            case LEGENDARY -> 50;
            case MYTHIC -> 999; // Not available via reroll
        };
    }

    private @NotNull String formatTierEffects(@NotNull PowerTier tier) {
        var effects = tier.getSelfEffects();
        if (effects.isEmpty()) return "§7None";
        return effects.stream()
                .map(e -> {
                    String name = switch (e.getType().getName().toLowerCase()) {
                        case "speed" -> "Speed";
                        case "strength" -> "Strength";
                        case "resistance" -> "Resistance";
                        case "regeneration" -> "Regen";
                        default -> e.getType().getName();
                    };
                    int amp = e.getAmplifier() + 1;
                    return "§a" + name + " " + toRoman(amp) + " §7(" + (e.getDuration() / 20) + "s)";
                })
                .collect(java.util.stream.Collectors.joining("§8, "));
    }

    private static @NotNull String toRoman(int num) {
        return switch (num) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> String.valueOf(num);
        };
    }

    // ──────────────────────────────────────────────
    //  Reload config
    // ──────────────────────────────────────────────

    /**
     * /origin reload — reloads config.yml from disk, applying ability
     * balancing changes without a server restart.
     */
    private boolean handleReload(@NotNull CommandSender sender) {
        if (!checkPerm(sender, PERM_ADMIN)) return true;
        plugin.getConfigManager().load();
        sender.sendMessage("§aOrigins configuration reloaded successfully. Ability values updated.");
        return true;
    }

    private void sendHelp(@NotNull CommandSender sender, @NotNull String label) {
        sender.sendMessage("§d✦ §5Origin Commands §d✦");
        sender.sendMessage("§d/" + label + " menu§7 — Open the Origin menu");
        sender.sendMessage("§d/" + label + " info§7 — Show your origin profile");
        sender.sendMessage("§d/" + label + " list§7 — List all available powers with their abilities");
        sender.sendMessage("§d/" + label + " howto§7 — Learn how to use the Origin Core and cast abilities");
        sender.sendMessage("§d/" + label + " rarity§7 — Show tier rarity rates and pool distribution");
        if (sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage("§d/" + label + " stats [player]§7 — Show player stats (kills, history, soul extremes)");
            sender.sendMessage("§d/" + label + " set <player> <power>§7 — Force-assign a power");
            sender.sendMessage("§d/" + label + " energy <player> <add|remove|set> <amount>§7 — Modify Soul Energy");
            sender.sendMessage("§d/" + label + " shard <player> <amount>§7 — Give Awakening Shards");
            sender.sendMessage("§d/" + label + " reset <player>§7 — Wipe origin data");
            sender.sendMessage("§d/" + label + " reload§7 — Reload config from disk (live balancing)");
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

    private void applyPower(@NotNull Player target, @NotNull Power power) {
        plugin.getPowerManager().setPlayerPower(target, power);
        PlayerData data = plugin.getPlayerDataManager().loadOrCreate(target);
        data.setPowerId(power.getId());
        data.setSelectedAbilityIndex(0);

        var oc = plugin.getItemManager().getOriginCore();
        var mainHand = target.getInventory().getItemInMainHand();
        if (oc.isItem(mainHand)) {
            oc.setSelectedAbility(mainHand, 0);
        } else {
            var offHand = target.getInventory().getItemInOffHand();
            if (oc.isItem(offHand)) oc.setSelectedAbility(offHand, 0);
        }
    }

    private void spawnCelebrationFireworks(@NotNull Player player) {
        EffectUtil.spawnCelebrationFireworks(player, plugin);
    }

    private @NotNull List<String> filter(@NotNull String input, @NotNull List<String> options) {
        String lower = input.toLowerCase();
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(lower))
                .collect(Collectors.toList());
    }

    private @NotNull List<String> filter(@NotNull String input, @NotNull String... options) {
        return filter(input, List.of(options));
    }

    private @NotNull String stripColor(@NotNull String input) {
        return input.replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "")
                .trim();
    }

    private @NotNull String formatSoulEnergy(double soul) {
        String formatted = String.format("%.1f", soul);
        if (soul >= 5.0) return "§b✦✦ +" + formatted + " (Pristine)";
        if (soul <= -5.0) return "§c☠☠ " + formatted + " (Broken)";
        if (soul > 2.0) return "§a✦ +" + formatted;
        if (soul < -2.0) return "§c☠ " + formatted;
        if (soul >= 0) return "§7+" + formatted;
        return "§7" + formatted;
    }
}
