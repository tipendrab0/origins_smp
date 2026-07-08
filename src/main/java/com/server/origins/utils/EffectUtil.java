package com.server.origins.utils;

import com.server.origins.Main;
import com.server.origins.powers.Power;
import com.server.origins.powers.PowerTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/**
 * Reusable visual-effect helpers.
 *
 * <p>Consolidates particle, title animation, and firework logic that was
 * previously duplicated across commands and menus.
 */
public final class EffectUtil {

    private static final Random RANDOM = new Random();

    private EffectUtil() {
        // utility class
    }

    // ──────────────────────────────────────────────
    //  Rolling Origin Animation
    // ──────────────────────────────────────────────

    /**
     * Play a "rolling" title animation that cycles through random power names
     * before revealing the final power. Ends with a player-only firework burst.
     *
     * <p>The animation runs for ~1.5 seconds:
     * <ol>
     *   <li>Cycles 6 random power names in the title (every 4 ticks = 0.2s)</li>
     *   <li>Shows the final power name with its tier color in the title</li>
     *   <li>Shows "✦ Power Awakened!" in the subtitle</li>
     *   <li>Spawns player-only firework particles</li>
     * </ol>
     *
     * @param player     the player to show the animation to
     * @param finalPower the power that was assigned (shown at the end)
     * @param powers     list of all assignable powers (to pick random names from)
     * @param plugin     the main plugin (for scheduling)
     */
    public static void playRollingAnimation(@NotNull Player player, @NotNull Power finalPower,
                                             @NotNull Collection<Power> powers, @NotNull Main plugin) {
        List<Power> shuffled = new ArrayList<>(powers);
        shuffled.remove(finalPower); // Don't show the final power during rolling
        if (shuffled.isEmpty()) {
            // Edge case: only 1 power registered — just show it directly
            showFinalPower(player, finalPower);
            return;
        }

        new BukkitRunnable() {
            int ticks = 0;
            static final int ROLL_STEPS = 6;
            static final int TICK_INTERVAL = 4; // 4 ticks = 0.2 seconds

            @Override
            public void run() {
                if (ticks >= ROLL_STEPS) {
                    // ── Final reveal ──
                    showFinalPower(player, finalPower);

                    // Player-only fireworks
                    playerOnlyFireworks(player);

                    // Player-only sound
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
                    this.cancel();
                    return;
                }

                // ── Rolling: show a random power name ──
                Power randomPower = shuffled.get(RANDOM.nextInt(shuffled.size()));
                String rollName = stripName(randomPower.getName());
                String rollColor = getTierColor(randomPower.getTier());

                Title title = Title.title(
                        Component.text(rollColor + "✦ " + rollName + " ✦"),
                        Component.text("§8⟳ Rolling..."),
                        Title.Times.times(
                                Duration.ZERO,
                                Duration.ofMillis(300),
                                Duration.ZERO
                        )
                );
                player.showTitle(title);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.3f, 1.8f);

                ticks++;
            }
        }.runTaskTimer(plugin, 10L, TICK_INTERVAL); // Start after 10 ticks delay
    }

    private static void showFinalPower(@NotNull Player player, @NotNull Power finalPower) {
        String finalName = stripName(finalPower.getName());
        String finalTierColor = getTierColor(finalPower.getTier());
        String tierName = finalPower.getTier().getDisplay();

        Title title = Title.title(
                Component.text(finalTierColor + "✦ " + finalName + " ✦"),
                Component.text("§a✦ Power Awakened! " + tierName),
                Title.Times.times(
                        Duration.ofMillis(500),
                        Duration.ofMillis(3000),
                        Duration.ofMillis(1000)
                )
        );
        player.showTitle(title);
    }

    // ──────────────────────────────────────────────
    //  Player-Only Fireworks
    // ──────────────────────────────────────────────

    /**
     * Small player-only firework burst. Uses player-scoped particles
     * so ONLY the target player sees them — no Firework entity.
     */
    public static void playerOnlyFireworks(@NotNull Player player) {
        playerOnlyFireworks(player, 20, 0.8, 3);
    }

    /**
     * Player-only firework with custom parameters. No real Firework entity
     * is spawned — only {@link Particle#FIREWORK} and {@link Particle#FLASH}
     * via {@link Player#spawnParticle(Particle, org.bukkit.Location, int, double, double, double, double)},
     * which are client-side and only visible to that player.
     */
    public static void playerOnlyFireworks(@NotNull Player player,
                                            int fireworkCount, double spread, int flashCount) {
        var location = player.getLocation().add(0, 1, 0);

        player.spawnParticle(Particle.FIREWORK, location, fireworkCount, spread, spread, spread, 0.1);
        player.spawnParticle(Particle.FLASH, location, flashCount, spread, spread, spread, 0);
        player.spawnParticle(Particle.TOTEM_OF_UNDYING,
                location, 15, spread * 0.6, spread * 0.6, spread * 0.6, 0.1);
    }

    // ──────────────────────────────────────────────
    //  Legacy Celebration (backwards compat, now player-only)
    // ──────────────────────────────────────────────

    /**
     * Player-only celebration. Equivalent to {@link #playerOnlyFireworks(Player)}
     * with default parameters.
     */
    public static void spawnCelebrationFireworks(@NotNull Player player, @NotNull Main plugin) {
        playerOnlyFireworks(player);
    }

    /**
     * Player-only celebration with custom parameters.
     */
    public static void spawnCelebrationFireworks(@NotNull Player player, @NotNull Main plugin,
                                                  int fireworkCount, double spread, int flashCount) {
        playerOnlyFireworks(player, fireworkCount, spread, flashCount);
    }

    // ──────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────

    private static @NotNull String stripName(@NotNull String raw) {
        return raw.replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "").trim();
    }

    private static @NotNull String getTierColor(@NotNull PowerTier tier) {
        return switch (tier) {
            case COMMON -> "§7";
            case UNCOMMON -> "§a";
            case RARE -> "§9";
            case EPIC -> "§5";
            case LEGENDARY -> "§6";
            case MYTHIC -> "§c§l";
        };
    }
}
