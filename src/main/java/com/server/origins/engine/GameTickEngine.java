package com.server.origins.engine;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * Core game loop — runs every second (20 ticks) on the main thread.
 *
 * <p>Per-tick operations:
 * <ol>
 *   <li>Regenerate energy for all online players (+2/sec, doubled at Pristine soul)</li>
 *   <li>Decay strain for all online players</li>
 *   <li>Apply drawback penalties for players with strain > max</li>
 *   <li>Tick power passives (potions, particles, etc.)</li>
 *   <li>Send action bar with power name, energy, strain info</li>
 * </ol>
 *
 * <h3>Performance Notes</h3>
 * <ul>
 *   <li>Uses configurable tick interval (default 20 ticks = 1 second)</li>
 *   <li>Player iteration uses array snapshot for safe concurrent modification</li>
 *   <li>BossBar updates are skipped if energy hasn't changed (reduces packet spam)</li>
 *   <li>Power passives only tick if player has a power assigned</li>
 *   <li>Cooldown indicator only builds when at least one ability is on cooldown</li>
 *   <li>Reusable StringBuilder with setLength(0) avoids allocation per tick</li>
 * </ul>
 */
public class GameTickEngine extends BukkitRunnable {

    private static final double MAX_ENERGY = 100.0;
    private static final double DEFAULT_ENERGY_REGEN = 2.0;
    private static final double DEFAULT_STRAIN_DECAY = 1.5;
    private static final long DEFAULT_PERIOD = 20L;

    private static final Pattern COLOR_PATTERN = Pattern.compile("§[0-9a-fk-or]");

    private final Main plugin;
    private final double baseRegen;
    private final double strainDecay;
    private final long period;
    private final StringBuilder actionBarBuilder = new StringBuilder(120);
    private final StringBuilder cooldownBuilder = new StringBuilder(60);

    // ── Last-energy cache: skip BossBar update if unchanged ──
    // Null means we always send the first update. Avoids per-player Map allocation
    // by using a simple object reference comparison on the cached value.
    private double lastEnergy = -1;

    public GameTickEngine(@NotNull Main plugin) {
        this.plugin = plugin;
        this.baseRegen = plugin.getConfig().getDouble("settings.energy-regen-rate", DEFAULT_ENERGY_REGEN);
        this.strainDecay = plugin.getConfig().getDouble("settings.strain-decay-rate", DEFAULT_STRAIN_DECAY);
        long configuredPeriod = plugin.getConfig().getLong("settings.tick-interval-ticks", DEFAULT_PERIOD);
        if (configuredPeriod < 1) configuredPeriod = DEFAULT_PERIOD;
        this.period = configuredPeriod;
    }

    /** Start the repeating task. Call during {@code onEnable()}. */
    public void start() {
        this.runTaskTimer(plugin, period, period);
    }

    /**
     * The period in ticks this engine runs at.
     * Exposed so other systems can reference the effective tick rate.
     */
    public long getPeriod() {
        return period;
    }

    @Override
    public void run() {
        // Use toArray() snapshot for safe iteration during player joins/quits
        Player[] players = Bukkit.getOnlinePlayers().toArray(new Player[0]);

        for (Player player : players) {
            PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
            if (data == null) continue;

            // ── 1. Regenerate energy (doubled if Pristine soul) ──
            double energy = data.getEnergy();
            if (energy < MAX_ENERGY) {
                double regen = baseRegen;
                if (data.isSoulPristine()) {
                    regen *= 2.0;
                }
                data.setEnergy(Math.min(MAX_ENERGY, energy + regen));
            }

            // ── 2. Decay strain ──
            double strain = data.getStrain();
            if (strain > 0) {
                data.setStrain(Math.max(0, strain - strainDecay));
            }

            // ── 3. Apply drawback penalties ──
            if (data.getStrain() >= 100.0) {
                Power power = plugin.getPowerManager().getPlayerPower(player);
                if (power != null) {
                    for (var ability : power.getAbilities()) {
                        if (ability instanceof AbilityDrawback drawback) {
                            drawback.applyPenalty(player, data.getStrain());
                        }
                    }
                }
            }

            // ── 4. Tick power passives (only if player has a power) ──
            Power power = plugin.getPowerManager().getPlayerPower(player);
            if (power != null) {
                power.onTick(player);
            }

            // ── 4b. Nullification Shackles — Resistance I while worn ──
            // Resistance expires naturally in 6 seconds after unequipping
            var offHand = player.getInventory().getItemInOffHand();
            if (offHand != null && plugin.getItemManager().isItem(offHand, "shackles")) {
                var existingResist = player.getPotionEffect(org.bukkit.potion.PotionEffectType.RESISTANCE);
                if (existingResist == null || existingResist.getDuration() < 100) {
                    player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                            org.bukkit.potion.PotionEffectType.RESISTANCE, 120, 0, false, false, true
                    ));
                }
            }

            // ── 5. Send action bar (with cooldowns) ──
            sendActionBar(player, data, power);

            // ── 6. Update BossBar (skip if energy unchanged to reduce packets) ──
            double currentEnergy = data.getEnergy();
            if (currentEnergy != lastEnergy) {
                plugin.getEnergyManager().updateBossBar(player, data);
                lastEnergy = currentEnergy;
            }
        }
    }

    private void sendActionBar(@NotNull Player player, @NotNull PlayerData data, @Nullable Power power) {
        actionBarBuilder.setLength(0);

        // Power name (pre-stripped once)
        String powerName = power != null ? stripColor(power.getName()) : "No Power";
        actionBarBuilder.append(powerName);

        // Soul indicator (int comparison chain is fast)
        double soul = data.getSoulEnergy();
        if (soul <= -5.0) {
            actionBarBuilder.append(" §c☠☠");
        } else if (soul >= 5.0) {
            actionBarBuilder.append(" §b✦✦");
        } else if (soul < -2.0) {
            actionBarBuilder.append(" §c☠");
        } else if (soul > 2.0) {
            actionBarBuilder.append(" §a✦");
        }

        // Energy
        double energy = data.getEnergy();
        actionBarBuilder.append(" §8| §bEnergy: §e")
                .append((int) energy)
                .append("§8/§e")
                .append((int) MAX_ENERGY);

        // Strain bar (only if > 0)
        double strain = data.getStrain();
        if (strain > 0) {
            int segments = strain >= 100 ? 10 : (int) (strain / 10);
            actionBarBuilder.append(" §8| §dStrain: ");
            int greenSegments = segments <= 5 ? segments : 5;
            for (int i = 0; i < greenSegments; i++) actionBarBuilder.append('█');
            int redSegments = segments - 5;
            if (redSegments > 0) {
                actionBarBuilder.append("§c");
                for (int i = 0; i < redSegments; i++) actionBarBuilder.append('█');
            }
            actionBarBuilder.append("§8[").append((int) strain).append("%]");
        }

        // ── Cooldown indicators ──
        if (power != null && !power.getAbilities().isEmpty()) {
            cooldownBuilder.setLength(0);
            boolean hasCooldown = false;

            var abilities = power.getAbilities();
            for (int i = 0; i < abilities.size(); i++) {
                var ability = abilities.get(i);
                int remaining = plugin.getCooldownManager()
                        .getRemainingSeconds(player, ability.getName());
                if (remaining > 0) {
                    if (hasCooldown) {
                        cooldownBuilder.append(" §8|");
                    }
                    cooldownBuilder.append(" §c⚡")
                            .append(ability.getName())
                            .append(" §7")
                            .append(remaining)
                            .append('s');
                    hasCooldown = true;
                }
            }

            if (hasCooldown) {
                actionBarBuilder.append(" §8|").append(cooldownBuilder);
            }
        }

        player.sendActionBar(Component.text(actionBarBuilder.toString()));
    }

    /** Strip Minecraft colour codes for clean display. */
    private static @NotNull String stripColor(@NotNull String input) {
        return COLOR_PATTERN.matcher(input).replaceAll("").trim();
    }
}
