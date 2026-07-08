package com.server.origins.listeners;

import com.server.origins.Main;
import com.server.origins.powers.Power;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Replaces the default Minecraft death message with a power-themed message
 * based on the killer's origin power.
 *
 * <p>Messages by power:
 * <ul>
 *   <li><b>Ares:</b> "{victim} lost the arena duel to {killer}."</li>
 *   <li><b>Decay:</b> "{victim} was disintegrated by {killer}."</li>
 *   <li><b>Telekinesis:</b> "{victim} was crushed by {killer}'s gravity."</li>
 *   <li><b>Gambler:</b> "{victim} lost the jackpot to {killer}."</li>
 *   <li><b>Default / Other:</b> "{victim} was obliterated by {killer}'s Origin power."</li>
 * </ul>
 */
public class DeathMessageListener implements Listener {

    private final Main plugin;

    public DeathMessageListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // ──────────────────────────────────────────────
    //  Death Message Override
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null) return;

        Power power = plugin.getPowerManager().getPlayerPower(killer);
        if (power == null) return;

        String victimName = victim.getName();
        String killerName = killer.getName();

        String message = switch (power.getId().toLowerCase()) {
            case "ares" -> "§4" + victimName + " lost the arena duel to " + killerName + ".";
            case "decay" -> "§8" + victimName + " was disintegrated by " + killerName + ".";
            case "telekinesis" -> "§5" + victimName + " was crushed by " + killerName + "§5's gravity.";
            case "gambler" -> "§6" + victimName + " lost the jackpot to " + killerName + ".";
            default -> "§c" + victimName + " was obliterated by " + killerName + "§c's Origin power.";
        };

        event.deathMessage(net.kyori.adventure.text.Component.text(message));
    }
}
