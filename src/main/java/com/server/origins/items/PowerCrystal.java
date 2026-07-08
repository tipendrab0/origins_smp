package com.server.origins.items;

import com.server.origins.Main;
import com.server.origins.powers.Power;
import com.server.origins.powers.PowerTier;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A tradeable crystal that stores a power's identity.
 *
 * <p>When a player uses the Trade Menu to "Extract Power," their current
 * power is converted into a PowerCrystal. Any player who right-clicks
 * with this crystal claims the stored power (and loses their current one).
 *
 * <p>The crystal stores three PDC values:
 * <ul>
 *   <li>{@code power_id} — the stored power's ID</li>
 *   <li>{@code power_tier} — the stored power's tier ordinal</li>
 *   <li>{@code power_name} — display name for lore</li>
 * </ul>
 *
 * <p>Anti-duplication is inherited from {@link RelicItem}.
 */
public class PowerCrystal extends RelicItem {

    private static final String ITEM_ID = "power_crystal";

    private final NamespacedKey powerIdKey;
    private final NamespacedKey powerTierKey;
    private final NamespacedKey powerNameKey;

    public PowerCrystal(@NotNull Main plugin) {
        super(plugin, ITEM_ID);
        this.powerIdKey = new NamespacedKey(plugin, "power_id");
        this.powerTierKey = new NamespacedKey(plugin, "power_tier");
        this.powerNameKey = new NamespacedKey(plugin, "power_name");
    }

    @Override
    public @NotNull ItemStack create() {
        // Base crystal — caller should use createForPower() instead
        return createForPower("unknown", PowerTier.COMMON, "Unknown Power");
    }

    /**
     * Create a PowerCrystal that stores the given power.
     *
     * @param power the power to store
     * @return an ItemStack representing the crystal
     */
    public @NotNull ItemStack createForPower(@NotNull Power power) {
        return createForPower(power.getId(), power.getTier(),
                power.getName().replaceAll("§[0-9a-fk-or]", "")
                        .replaceAll("<[^>]+>", "").trim());
    }

    /**
     * Create a PowerCrystal with specific stored data.
     */
    public @NotNull ItemStack createForPower(@NotNull String powerId, @NotNull PowerTier tier, @NotNull String displayName) {
        ItemStack item = new ItemBuilder(plugin, Material.AMETHYST_CLUSTER)
                .name("<light_purple><bold>✦ Power Crystal</bold></light_purple>")
                .lore("<gray>Contains the essence of a captured origin power.</gray>")
                .lore("")
                .lore("<yellow>Stored Power:</yellow> <white>" + displayName + "</white>")
                .lore("<yellow>Tier:</yellow> " + tier.getDisplay())
                .lore("")
                .lore("<aqua>Right-click</aqua> <gray>to claim this power.</gray>")
                .lore("<dark_gray>Your current power will be lost!</dark_gray>")
                .lore("")
                .lore("<red>⚠ One use only — cannot be reversed!</red>")
                .pdcString("item_id", ITEM_ID)
                .pdcString("power_id", powerId)
                .pdcInt("power_tier", tier.ordinal())
                .pdcString("power_name", displayName)
                .customModelData(10005)
                .build();

        addAntiDuplicationUUID(item);
        return item;
    }

    /**
     * Read the stored power ID from a crystal.
     */
    public @Nullable String getStoredPowerId(@NotNull ItemStack item) {
        if (!isItem(item)) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(powerIdKey, PersistentDataType.STRING);
    }

    /**
     * Read the stored tier ordinal from a crystal.
     */
    public int getStoredTierOrdinal(@NotNull ItemStack item) {
        if (!isItem(item)) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        return meta.getPersistentDataContainer().getOrDefault(powerTierKey, PersistentDataType.INTEGER, 0);
    }

    /**
     * Check if an item is a valid PowerCrystal with a stored power.
     */
    public boolean hasStoredPower(@NotNull ItemStack item) {
        return isItem(item) && getStoredPowerId(item) != null && verifyIntegrity(item);
    }
}
