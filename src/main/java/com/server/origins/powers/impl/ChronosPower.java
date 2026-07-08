package com.server.origins.powers.impl;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.abilities.TimeRewindAbility;
import com.server.origins.abilities.TemporalStasisAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Chronos — Master of Moments, keeper of past, present, and future.
 *
 * <p><b>Passive (Timeless):</b> Negative potion effects (Wither, Slowness, Poison)
 * are cancelled entirely.
 *
 * <p><b>Memory Frame:</b> Every tick (1 second), cache the player's Location and
 * Health in a sliding buffer of 5 snapshots, accessible for Time Rewind.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Time Rewind</b> — teleport and restore health to 5 seconds ago</li>
 *   <li><b>Temporal Stasis</b> — freeze nearby entities for 3 seconds</li>
 * </ol>
 */
public class ChronosPower extends BasePower implements Listener {

    private static final String ID = "chronos";
    private static final String NAME = "<light_purple><bold>✦ Chronos</bold></light_purple>";
    private static final String DESCRIPTION =
            "Time itself bends to your will. Rewind mistakes, freeze foes, "
            + "and walk the boundaries of eternity.";

    private static final int MAX_SNAPSHOTS = 5;

    /** Sliding history buffer per player: index 0 = newest, index 4 = oldest (5s ago). */
    private final Map<UUID, ConcurrentLinkedDeque<MemorySnapshot>> memoryBuffer = new HashMap<>();
    private final Main plugin;

    private final List<Ability> abilities;

    public ChronosPower() {
        this.plugin = Main.getInstance();
        this.abilities = List.of(new TimeRewindAbility(), new TemporalStasisAbility());
    }

    @Override
    public @NotNull String getId() {
        return ID;
    }

    @Override
    public @NotNull String getName() {
        return NAME;
    }

    @Override
    public @NotNull PowerTier getTier() {
        return PowerTier.EPIC;
    }

    @Override
    public @NotNull String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public @NotNull List<Ability> getAbilities() {
        return abilities;
    }

    @Override
    public void onAssign(@NotNull Player player) {
        player.sendMessage("§d✦ Time ripples around you: §5Chronos§d, Master of Moments!");
        player.getWorld().playSound(player.getLocation(),
                Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 0.3f);
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,
                player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        memoryBuffer.remove(player.getUniqueId());
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Memory Frame: snapshot every second ──
        pushSnapshot(player, new MemorySnapshot(
                player.getLocation().clone(),
                player.getHealth()
        ));
    }

    // ──────────────────────────────────────────────
    //  Passive: Timeless — cancel negative effects
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPotionEffectAdd(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getAction() != EntityPotionEffectEvent.Action.ADDED
                && event.getAction() != EntityPotionEffectEvent.Action.CHANGED) return;

        // Check if this player has Chronos power
        var power = plugin.getPowerManager().getPlayerPower(player);
        if (!(power instanceof ChronosPower)) return;

        var effectType = event.getNewEffect() != null ? event.getNewEffect().getType() : null;
        if (effectType == null) return;

        // Cancel negative effects by key name
        var key = effectType.getKey().getKey().toLowerCase(Locale.ROOT);
        if (key.contains("wither") || key.contains("slowness") || key.contains("poison")
                || key.contains("weakness") || key.contains("hunger")) {
            event.setCancelled(true);
        }
    }

    // ──────────────────────────────────────────────
    //  Memory Frame API
    // ──────────────────────────────────────────────

    /** Record a memory frame. */
    public void pushSnapshot(@NotNull Player player, @NotNull MemorySnapshot snapshot) {
        memoryBuffer.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentLinkedDeque<>())
                .addFirst(snapshot);
        // Trim to max size
        Deque<MemorySnapshot> deque = memoryBuffer.get(player.getUniqueId());
        while (deque.size() > MAX_SNAPSHOTS) {
            deque.removeLast();
        }
    }

    /**
     * Get a snapshot from N ticks ago (0 = newest, 4 = oldest / 5 seconds ago).
     */
    public @Nullable MemorySnapshot getSnapshot(@NotNull Player player, int indexFromNewest) {
        Deque<MemorySnapshot> deque = memoryBuffer.get(player.getUniqueId());
        if (deque == null || deque.isEmpty()) return null;
        int i = 0;
        for (MemorySnapshot snap : deque) {
            if (i == indexFromNewest) return snap;
            i++;
        }
        return null;
    }

    // ──────────────────────────────────────────────
    //  Memory Snapshot record
    // ──────────────────────────────────────────────

    public record MemorySnapshot(@NotNull Location location, double health) {}
}
