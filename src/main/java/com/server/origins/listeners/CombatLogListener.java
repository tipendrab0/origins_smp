package com.server.origins.listeners;

import com.server.origins.Main;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Combat Tag Engine — prevents combat logging with harsh punishment.
 *
 * <p>When a player attacks or is attacked by another player, they are tagged
 * for 15 seconds. If they disconnect while tagged, they are killed
 * (items drop naturally) and the event is logged.
 */
public class CombatLogListener implements Listener {

    private static final long TAG_DURATION_MS = 15_000;

    private final Main plugin;
    private final Map<UUID, Long> combatTags = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> taggers = new ConcurrentHashMap<>(); // victim → last tagger

    public CombatLogListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        startTagCleanupTask();
    }

    // ──────────────────────────────────────────────
    //  Combat tag on damage
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (victim.equals(attacker)) return;

        long expiry = System.currentTimeMillis() + TAG_DURATION_MS;
        combatTags.put(victim.getUniqueId(), expiry);
        combatTags.put(attacker.getUniqueId(), expiry);
        taggers.put(victim.getUniqueId(), attacker.getUniqueId());
    }

    // ──────────────────────────────────────────────
    //  Combat log punishment
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        Long expiry = combatTags.get(uuid);
        if (expiry != null && System.currentTimeMillis() < expiry) {
            // Combat log! Kill the player.
            player.setHealth(0.0);
            plugin.getLogger().log(Level.WARNING,
                    "Combat log detected: " + player.getName()
                            + " (" + uuid + ") was killed on disconnect.");
        }

        // Clean up tags
        combatTags.remove(uuid);
        taggers.remove(uuid);
        // Also clean up any entries where this player was the tagger
        taggers.values().removeIf(v -> v.equals(uuid));
    }

    // ──────────────────────────────────────────────
    //  Tagger API
    // ──────────────────────────────────────────────

    /**
     * Get the player who last tagged the given victim, or null.
     */
    public @Nullable UUID getTagger(@NotNull UUID victimId) {
        return taggers.get(victimId);
    }

    /**
     * Check if a player is combat tagged.
     */
    public boolean isTagged(@NotNull UUID playerId) {
        Long expiry = combatTags.get(playerId);
        if (expiry == null) return false;
        if (System.currentTimeMillis() >= expiry) {
            combatTags.remove(playerId);
            taggers.remove(playerId);
            return false;
        }
        return true;
    }

    // ──────────────────────────────────────────────
    //  Cleanup task: expired tags
    // ──────────────────────────────────────────────

    private void startTagCleanupTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            combatTags.entrySet().removeIf(e -> now >= e.getValue());
            taggers.entrySet().removeIf(e -> {
                Long expiry = combatTags.get(e.getKey());
                return expiry == null || now >= expiry;
            });
        }, 100L, 100L); // Every 5 seconds
    }
}
