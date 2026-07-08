package com.server.origins.utils;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * PlaceholderAPI expansion for the Origins plugin.
 *
 * <p>Provides the following placeholders for use in scoreboards, tab menus, etc.:
 * <ul>
 *   <li>{@code %origins_power%} — Returns the player's formatted power name</li>
 *   <li>{@code %origins_energy%} — Returns their current Soul Energy</li>
 *   <li>{@code %origins_state%} — Returns "Pristine", "Normal", or "Broken" based on energy</li>
 * </ul>
 *
 * <p><b>Requires:</b> PlaceholderAPI must be installed on the server,
 * and the plugin must have {@code softdepend: [PlaceholderAPI]} in plugin.yml.
 */
public class OriginsExpansion extends PlaceholderExpansion {

    private final Main plugin;

    public OriginsExpansion(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "origins";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Origins SMP";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true; // Keep the expansion registered after reload
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(@NotNull Player player, @NotNull String identifier) {
        if (player == null || !player.isOnline()) return null;

        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data == null) return "§7No Data";

        return switch (identifier.toLowerCase()) {
            case "power" -> getFormattedPower(player, data);
            case "energy" -> formatEnergy(data);
            case "state" -> getSoulState(data);
            default -> null;
        };
    }

    // ──────────────────────────────────────────────
    //  Placeholder formatters
    // ──────────────────────────────────────────────

    private @NotNull String getFormattedPower(@NotNull Player player, @NotNull PlayerData data) {
        Power power = plugin.getPowerManager().getPlayerPower(player);
        if (power == null) return "§7None";

        // Strip MiniMessage and legacy color codes for clean display
        String raw = power.getName()
                .replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "")
                .trim();

        return raw;
    }

    private @NotNull String formatEnergy(@NotNull PlayerData data) {
        return String.format("%.1f", data.getSoulEnergy());
    }

    private @NotNull String getSoulState(@NotNull PlayerData data) {
        if (data.isSoulPristine()) {
            return "§bPristine";
        }
        if (data.isSoulBroken()) {
            return "§cBroken";
        }
        return "§7Normal";
    }
}
