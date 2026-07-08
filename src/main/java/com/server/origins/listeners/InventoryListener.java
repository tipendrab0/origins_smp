package com.server.origins.listeners;

import com.server.origins.Main;
import com.server.origins.gui.OriginsGUI;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.jetbrains.annotations.NotNull;

/**
 * GUI protection listener.
 *
 * <p>Listens to {@link InventoryClickEvent} and {@link InventoryDragEvent}.
 * If the open inventory's holder is an instance of {@link OriginsGUI},
 * the event is <b>always cancelled</b> to prevent item theft, and the
 * click is delegated to {@link OriginsGUI#handleClick(InventoryClickEvent)}.
 *
 * <p>This is intentionally lightweight — all logic lives in the menu classes.
 */
public class InventoryListener implements Listener {

    private final Main plugin;

    public InventoryListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder(false) instanceof OriginsGUI gui) {
            event.setCancelled(true);
            gui.handleClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof OriginsGUI) {
            event.setCancelled(true);
        }
    }
}
