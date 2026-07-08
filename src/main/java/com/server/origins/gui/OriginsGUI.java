package com.server.origins.gui;

import com.server.origins.Main;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Marker interface for all Origins GUI inventories.
 *
 * <p>Every GUI menu implements this interface so that
 * {@link com.server.origins.listeners.InventoryListener}
 * can identify and protect Origins-owned inventories from item theft.
 *
 * <p>Subclasses must implement {@link #handleClick(InventoryClickEvent)}
 * to process user input, and {@link #build()} to populate the inventory.
 */
public interface OriginsGUI extends InventoryHolder {

    /** Reference to the plugin instance. */
    Main getPlugin();

    /** The player viewing this GUI. */
    Player getPlayer();

    /** Populate the inventory with items. */
    void build();

    /** Handle a click within this GUI. */
    void handleClick(InventoryClickEvent event);

    /** Called when the GUI is closed. */
    default void onClose(InventoryCloseEvent event) {}

    /** Open the GUI for the player (calls {@link #build()} first). */
    default void open() {
        build();
        getPlayer().openInventory(getInventory());
    }
}
