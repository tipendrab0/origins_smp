package com.server.origins.gui.menus;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.GUIBase;
import com.server.origins.powers.Power;
import com.server.origins.powers.PowerTier;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Power Upgrade Menu — spend Awakening Shards to upgrade your power's tier.
 *
 * <p>Upgrading increases the tier override stored in {@link PlayerData},
 * which means the power's self-buff potion effects become stronger
 * (Speed II → III, Strength II → III, Resistance applies, etc.)
 * while the power's abilities remain the same.
 *
 * <p><b>Costs:</b>
 * <ul>
 *   <li>Common → Uncommon: 5 Shards</li>
 *   <li>Uncommon → Rare: 10 Shards</li>
 *   <li>Rare → Epic: 20 Shards</li>
 *   <li>Epic → Legendary: 40 Shards</li>
 *   <li>Legendary → Mythic: 100 Shards</li>
 * </ul>
 *
 * <p>Layout (3 rows):
 * <pre>
 *   Row 1: [current power info]  [tier upgrade slot]
 *   Row 2: [upgrade tier path]
 *   Row 3: [cost info]  [confirm button]
 * </pre>
 */
public class UpgradeMenu extends GUIBase {

    private static final int SIZE = 27;
    private static final String TITLE = "<light_purple>✦ Power Upgrade</light_purple>";

    private static final int SLOT_POWER     = 13;
    private static final int SLOT_UPGRADE   = 11;
    private static final int SLOT_COST      = 15;
    private static final int SLOT_CONFIRM   = 22;

    private static final int[] COSTS = {5, 10, 20, 40, 100}; // Common→Uncommon → Legendary→Mythic

    private static final List<PowerTier> TIER_PATH = List.of(
            PowerTier.COMMON, PowerTier.UNCOMMON, PowerTier.RARE,
            PowerTier.EPIC, PowerTier.LEGENDARY, PowerTier.MYTHIC
    );

    private final PlayerData data;

    public UpgradeMenu(@NotNull Main plugin, @NotNull com.server.origins.data.PlayerData data, @NotNull org.bukkit.entity.Player player) {
        super(plugin, player, SIZE, TITLE);
        this.data = data;
    }

    @Override
    public void build() {
        Power power = plugin.getPowerManager().getPlayerPower(player);
        if (power == null) {
            inventory.setItem(SLOT_POWER, new ItemBuilder(plugin, Material.BARRIER)
                    .name("<red>No Power Assigned</red>")
                    .build());
            return;
        }

        PowerTier currentTier = getEffectiveTier(power);
        int currentIndex = currentTier.ordinal();
        boolean canUpgrade = currentIndex < TIER_PATH.size() - 1;

        int shardCount = countShards();
        int cost = canUpgrade ? getUpgradeCost(currentIndex) : 0;
        boolean hasEnough = shardCount >= cost;

        // ── Current power display ──
        inventory.setItem(SLOT_POWER, new ItemBuilder(plugin, Material.NETHER_STAR)
                .name(power.getName())
                .lore("<gray>Current Tier: " + currentTier.getDisplay() + "</gray>")
                .lore("")
                .lore("<yellow>Shards:</yellow> <light_purple>" + shardCount + "</light_purple>")
                .build());

        // ── Upgrade slot — shows what you'll get ──
        if (canUpgrade) {
            PowerTier nextTier = TIER_PATH.get(currentIndex + 1);
            inventory.setItem(SLOT_UPGRADE, new ItemBuilder(plugin, Material.EXPERIENCE_BOTTLE)
                    .name("<green>✦ Upgrade to " + nextTier.getDisplay() + "</green>")
                    .lore("<gray>Your power keeps its abilities but</gray>")
                    .lore("<gray>receives stronger passive buffs.</gray>")
                    .lore("")
                    .lore("<yellow>Cost:</yellow> <light_purple>" + cost + " Awakening Shards</light_purple>")
                    .lore(hasEnough ? "<green>✓ You have enough</green>" : "<red>✗ Need " + (cost - shardCount) + " more</red>")
                    .build());

            // ── Confirm button ──
            inventory.setItem(SLOT_CONFIRM, new ItemBuilder(plugin,
                    hasEnough ? Material.GREEN_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE)
                    .name(hasEnough ? "<green>✓ Upgrade</green>" : "<red>✗ Not Enough Shards</red>")
                    .lore(hasEnough ? "<gray>Click to upgrade your power's tier</gray>" : "")
                    .build());
        } else {
            inventory.setItem(SLOT_UPGRADE, new ItemBuilder(plugin, Material.BARRIER)
                    .name("<red>✦ Maximum Tier Reached</red>")
                    .lore("<gray>Your power is already at the highest tier!</gray>")
                    .build());
        }

        // ── Cost breakdown ──
        inventory.setItem(SLOT_COST, new ItemBuilder(plugin, Material.AMETHYST_SHARD)
                .name("<light_purple>Upgrade Costs</light_purple>")
                .lore("<gray>Common → Uncommon: 5 shards</gray>")
                .lore("<gray>Uncommon → Rare: 10 shards</gray>")
                .lore("<gray>Rare → Epic: 20 shards</gray>")
                .lore("<gray>Epic → Legendary: 40 shards</gray>")
                .lore("<gray>Legendary → Mythic: 100 shards</gray>")
                .build());

        // ── Tier path visual ──
        for (int i = 1; i <= 5; i++) {
            int slot = 9 + i; // slots 10-14 in row 2
            if (i <= currentIndex) {
                inventory.setItem(slot, new ItemBuilder(plugin, Material.GREEN_STAINED_GLASS_PANE)
                        .name("<green>✓ " + TIER_PATH.get(i).getDisplay() + "</green>")
                        .build());
            } else {
                inventory.setItem(slot, new ItemBuilder(plugin, Material.GRAY_STAINED_GLASS_PANE)
                        .name("<gray>" + TIER_PATH.get(i).getDisplay() + "</gray>")
                        .build());
            }
        }

        // ── Fill remaining ──
        ItemStack filler = new ItemBuilder(plugin, Material.BLACK_STAINED_GLASS_PANE)
                .name("")
                .build();
        for (int i = 0; i < SIZE; i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    @Override
    public void handleClick(@NotNull InventoryClickEvent event) {
        int slot = event.getSlot();

        if (slot == SLOT_CONFIRM) {
            handleUpgrade();
        } else {
            // Back to main menu
            new com.server.origins.gui.MainMenuGUI(plugin, player,
                    plugin.getPlayerDataManager().getCached(player.getUniqueId())).open();
        }
    }

    // ──────────────────────────────────────────────
    //  Core logic
    // ──────────────────────────────────────────────

    private void handleUpgrade() {
        Power power = plugin.getPowerManager().getPlayerPower(player);
        if (power == null) return;

        PowerTier currentTier = getEffectiveTier(power);
        int currentIndex = currentTier.ordinal();

        if (currentIndex >= TIER_PATH.size() - 1) {
            player.sendMessage("§cYour power is already at the maximum tier!");
            player.closeInventory();
            return;
        }

        int cost = getUpgradeCost(currentIndex);
        int shardCount = countShards();

        if (shardCount < cost) {
            player.sendMessage("§cYou need " + cost + " Awakening Shards to upgrade! (You have " + shardCount + ")");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        // Consume shards
        consumeShards(cost);

        // Apply tier upgrade override
        PowerTier nextTier = TIER_PATH.get(currentIndex + 1);
        data.setTierOverride(nextTier);

        // Save
        plugin.getPlayerDataManager().saveAsync(data);

        player.sendMessage("§a✦ Your power has been upgraded to " + nextTier.getDisplay());
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        player.getWorld().spawnParticle(org.bukkit.Particle.ENCHANT,
                player.getLocation().add(0, 1, 0), 50, 0.5, 0.5, 0.5, 0.5);
        player.closeInventory();
    }

    // ──────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────

    private @NotNull PowerTier getEffectiveTier(@NotNull Power power) {
        PowerTier override = data.getTierOverride();
        if (override != null) return override;
        return power.getTier();
    }

    private int getUpgradeCost(int currentOrdinal) {
        if (currentOrdinal < 0 || currentOrdinal >= COSTS.length) return Integer.MAX_VALUE;
        return COSTS[currentOrdinal];
    }

    private int countShards() {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isItem(item, "awakening_shard")) {
                count += item.getAmount();
            }
        }
        return count;
    }

    private void consumeShards(int amount) {
        int remaining = amount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !plugin.getItemManager().isItem(item, "awakening_shard")) continue;
            if (remaining <= 0) break;
            int stackAmount = item.getAmount();
            if (stackAmount <= remaining) {
                remaining -= stackAmount;
                player.getInventory().remove(item);
            } else {
                item.setAmount(stackAmount - remaining);
                remaining = 0;
            }
        }
    }
}
