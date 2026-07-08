package com.server.origins.items;

import com.server.origins.Main;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.jetbrains.annotations.NotNull;

/**
 * Generates the Origins Compendium — a {@link Material#WRITTEN_BOOK} given
 * to players on their first join.
 *
 * <p>Contains three pages explaining controls, Soul Energy, and how to use
 * the Origin Core.
 */
public final class GuideBookManager {

    private static final String TITLE = "§6The Origins Compendium";
    private static final String AUTHOR = "The Sovereign";

    private final Main plugin;

    public GuideBookManager(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    /**
     * Create a new Origins Compendium book.
     */
    public @NotNull ItemStack createBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK, 1);
        BookMeta meta = (BookMeta) book.getItemMeta();
        if (meta == null) return book;

        meta.setTitle(TITLE);
        meta.setAuthor(AUTHOR);

        // Page 1 — Welcome
        meta.addPages(Component.text(
                "Welcome to the SMP! \n\nYou have been granted a unique Power. Look at your 9th inventory slot. This is your " +
                "§bOrigin Core§r. \n\nHold it to use your abilities."
        ));

        // Page 2 — Controls
        meta.addPages(Component.text(
                "§lControls:§r \n\nLeft-Click: Cycle Abilities\nRight-Click: Cast Selected\nShift + Right-Click: Cast Secondary \n\nSneak: View passive effects."
        ));

        // Page 3 — Soul Energy
        meta.addPages(Component.text(
                "§lSoul Energy:§r \n\nKilling players grants +1 Energy. Dying loses Energy. \nIf you drop to -5, your power breaks. Find an " +
                "§dAwakening Shard§r to repair it!"
        ));

        book.setItemMeta(meta);
        return book;
    }
}
