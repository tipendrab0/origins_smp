package com.server.origins.gui;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.menus.AbilityMenu;
import com.server.origins.gui.menus.RerollMenu;
import com.server.origins.powers.Power;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Centralized menu opener.
 *
 * <p>Provides a single entry point for opening all Origins GUI menus.
 * This keeps click-handler code lightweight and avoids direct menu
 * instantiation scattered across listeners.
 */
public class UIManager {

    private final Main plugin;

    public UIManager(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    /**
     * Open the main Origins menu showing power info and navigation.
     */
    public void openMainMenu(@NotNull Player player, @NotNull PlayerData data) {
        new MainMenuGUI(plugin, player, data).open();
    }

    /**
     * Open the ability selector for the player's current power.
     */
    public void openAbilityMenu(@NotNull Player player, @NotNull PlayerData data, @NotNull Power power) {
        new AbilityMenu(plugin, player, data, power).open();
    }

    /**
     * Open the reroll confirmation menu.
     */
    public void openRerollMenu(@NotNull Player player, @NotNull PlayerData data) {
        new RerollMenu(plugin, player, data).open();
    }
}
