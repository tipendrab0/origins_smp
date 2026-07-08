package com.server.origins.gui;

import com.server.origins.Main;
import com.server.origins.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;

/**
 * Abstract base for all plugin GUIs.
 *
 * <p>Each GUI extends this class, implements {@link InventoryHolder} for
 * clean event routing, and provides {@link #build()} and
 * {@link #handleClick(InventoryClickEvent)}.
 */
public abstract class GUIBase implements OriginsGUI {

    protected final Main plugin;
    protected final Player player;
    protected final Inventory inventory;
    protected final int size;
    protected final String title;

    /**
     * @param size number of inventory slots (must be multiple of 9)
     * @param title MiniMessage-formatted title
     */
    protected GUIBase(@NotNull Main plugin, @NotNull Player player, int size, @NotNull String title) {
        if (size % 9 != 0) throw new IllegalArgumentException("GUI size must be a multiple of 9");
        this.plugin = plugin;
        this.player = player;
        this.size = size;
        this.title = title;
        this.inventory = Bukkit.createInventory(this, size, TextUtil.parse(title));
    }

    /** Populate the inventory with items. */
    public abstract void build();

    /** Handle a click within this GUI. All clicks are cancelled by default. */
    public abstract void handleClick(@NotNull InventoryClickEvent event);

    /** Called when the GUI is closed. Override to perform cleanup. */
    public void onClose(@NotNull InventoryCloseEvent event) {}

    @Override
    public @NotNull Main getPlugin() {
        return plugin;
    }

    @Override
    public @NotNull Player getPlayer() {
        return player;
    }

    /** Open the GUI for the player (calls {@link #build()} first). */
    @Override
    public void open() {
        build();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
