package com.server.origins.listeners;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import com.server.origins.utils.EffectUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Manages player data persistence across sessions.
 *
 * <ul>
 *   <li><b>Join:</b> Load data from YAML (async ready), restore power, give Origin Core + Guide Book</li>
 *   <li><b>Quit:</b> Save data to YAML asynchronously, clear cooldowns, remove from cache</li>
 * </ul>
 *
 * <p>Data is managed by {@link com.server.origins.data.PlayerDataManager} which
 * handles the YAML I/O via {@link org.bukkit.Bukkit#getScheduler()}.
 */
public class PlayerConnectionListener implements Listener {

    private final Main plugin;

    public PlayerConnectionListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // ──────────────────────────────────────────────
    //  Join
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Load data from disk (or create new)
        PlayerData data = plugin.getPlayerDataManager().loadOrCreate(player);

        // ── First join detection ──
        boolean isFirstJoin = !player.hasPlayedBefore();

        // Restore power from stored ID, or draft from the unique pool if new
        if (!"none".equals(data.getPowerId())) {
            Power power = plugin.getPowerManager().getPower(data.getPowerId());
            if (power != null) {
                plugin.getPowerManager().setPlayerPower(player, power);
            }
        } else if (isFirstJoin) {
            // First join: draft a unique power from the pool
            Power drafted = plugin.getPowerManager().assignDraftPower(player);
            if (drafted != null) {
                data.setPowerId(drafted.getId());
                data.setSelectedAbilityIndex(0);

                // Rolling animation with player-only fireworks
                EffectUtil.playRollingAnimation(player, drafted,
                        plugin.getPowerManager().getAssignablePowers(), plugin);
            }
        }

        // ── Create persistent BossBar ──
        plugin.getEnergyManager().getOrCreateBossBar(player);

        // ── Give Guide Book + Origin Core ──

        // Give the Guide Book on first join
        if (isFirstJoin) {
            var guideBook = new com.server.origins.items.GuideBookManager(plugin).createBook();
            var bookRemaining = player.getInventory().addItem(guideBook);
            if (!bookRemaining.isEmpty()) {
                player.getWorld().dropItem(player.getLocation(), bookRemaining.get(0));
            }
            player.sendMessage("§6✦ You received the §eOrigins Compendium§6! Read it to learn the basics.");
        }

        // ── Ensure player has an Origin Core ──
        boolean hasCore = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isOriginCore(item)) {
                hasCore = true;
                break;
            }
        }

        if (!hasCore) {
            player.getInventory().setItem(8, plugin.getItemManager().createOriginCore());
        }
    }

    // ──────────────────────────────────────────────
    //  Quit
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Save data asynchronously
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data != null) {
            plugin.getPlayerDataManager().saveAsync(data);
            plugin.getPlayerDataManager().uncache(player.getUniqueId());
        }

        // Remove BossBar
        plugin.getEnergyManager().removeBossBar(player);

        // Clean up ability-level per-player data (prevent memory leaks)
        UUID uuid = player.getUniqueId();
        com.server.origins.abilities.TemporalStasisAbility.clearFrozenEntity(uuid);
        com.server.origins.abilities.IncinerateAbility.clearPlayerData(uuid);

        // Clean up in-memory state
        plugin.getCooldownManager().clearPlayer(player);
        plugin.getPowerManager().removePlayerPower(player);
    }
}
