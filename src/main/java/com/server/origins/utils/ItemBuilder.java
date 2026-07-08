package com.server.origins.utils;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Builder-style helper for creating ItemStacks with PDC data, lore, and display names.
 *
 * <pre>{@code
 * ItemStack item = new ItemBuilder(plugin, Material.NETHER_STAR)
 *     .name("<gold>✦ Origin Core</gold>")
 *     .lore("<gray>Your power source.</gray>")
 *     .pdc("item_id", "origin_core")
 *     .build();
 * }</pre>
 */
public class ItemBuilder {

    private final Plugin plugin;
    private final Material material;
    private int amount = 1;
    @Nullable private Component displayName;
    private final List<Component> lore = new ArrayList<>();
    private final List<PdcEntry<?, ?>> pdcEntries = new ArrayList<>();
    private int customModelData = -1;

    public ItemBuilder(@NotNull Plugin plugin, @NotNull Material material) {
        this.plugin = plugin;
        this.material = material;
    }

    /** Set the stack size. */
    public ItemBuilder amount(int amount) {
        this.amount = amount;
        return this;
    }

    /** Set display name using MiniMessage formatting. */
    public ItemBuilder name(@NotNull String miniMessage) {
        this.displayName = TextUtil.parse(miniMessage);
        return this;
    }

    /** Add a lore line using MiniMessage formatting. */
    public ItemBuilder lore(@NotNull String miniMessage) {
        this.lore.add(TextUtil.parse(miniMessage));
        return this;
    }

    /** Add multiple lore lines. */
    public ItemBuilder lore(@NotNull String... lines) {
        Arrays.stream(lines).map(TextUtil::parse).forEach(lore::add);
        return this;
    }

    /**
     * Store a value in the PersistentDataContainer under the given key.
     * The key is namespaced automatically: {@code <plugin>:<key>}.
     */
    public <P, C> ItemBuilder pdc(@NotNull String key, @NotNull PersistentDataType<P, C> type, @NotNull C value) {
        pdcEntries.add(new PdcEntry<>(key, type, value));
        return this;
    }

    /** Convenience: store a String in the PDC. */
    public ItemBuilder pdcString(@NotNull String key, @NotNull String value) {
        return pdc(key, PersistentDataType.STRING, value);
    }

    /** Convenience: store an Integer in the PDC. */
    public ItemBuilder pdcInt(@NotNull String key, int value) {
        return pdc(key, PersistentDataType.INTEGER, value);
    }

    /** Set the CustomModelData integer tag (used by resource pack model overrides). */
    public ItemBuilder customModelData(int data) {
        this.customModelData = data;
        return this;
    }

    /** Build the ItemStack. */
    public @NotNull ItemStack build() {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = Objects.requireNonNull(item.getItemMeta());

        if (displayName != null) {
            meta.displayName(displayName);
        }
        if (!lore.isEmpty()) {
            meta.lore(List.copyOf(lore));
        }
        if (customModelData >= 0) {
            meta.setCustomModelData(customModelData);
        }

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        for (PdcEntry<?, ?> entry : pdcEntries) {
            entry.apply(plugin, pdc);
        }

        item.setItemMeta(meta);
        return item;
    }

    // ──────────────────────────────────────────────
    //  Internal PDC entry holder
    // ──────────────────────────────────────────────

    private record PdcEntry<P, C>(@NotNull String key, @NotNull PersistentDataType<P, C> type, @NotNull C value) {
        @SuppressWarnings("unchecked")
        void apply(@NotNull Plugin plugin, @NotNull PersistentDataContainer pdc) {
            NamespacedKey nsKey = new NamespacedKey(plugin, key);
            pdc.set(nsKey, type, value);
        }
    }
}
