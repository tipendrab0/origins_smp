package com.server.origins.listeners;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.menus.TradeMenu;
import com.server.origins.items.PowerCrystal;
import com.server.origins.powers.Power;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

/**
 * Handles right-click interactions for special items:
 * <ul>
 *   <li><b>Merchant's Contract (TradeToken)</b> — opens the Trade Menu</li>
 *   <li><b>Power Crystal</b> — claims the stored power</li>
 * </ul>
 */
public class ItemInteractionListener implements Listener {

    private final Main plugin;

    public ItemInteractionListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // ──────────────────────────────────────────────
    //  Trade Token → Open Trade Menu
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        // ── Trade Token check ──
        if (plugin.getItemManager().isItem(item, "trade_token")) {
            event.setCancelled(true);

            // Buff: Speed I for 10 seconds on use
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED, 200, 0, false, false, true
            ));

            PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
            if (data != null) {
                new TradeMenu(plugin, data, player).open();
            } else {
                player.sendMessage("§cNo player data found. Try rejoining.");
            }
            return;
        }

        // ── Power Crystal check ──
        if (plugin.getItemManager().isItem(item, "power_crystal")) {
            event.setCancelled(true);
            claimPowerCrystal(player, item);
        }
    }

    // ──────────────────────────────────────────────
    //  Claim power from a PowerCrystal
    // ──────────────────────────────────────────────

    /**
     * Claim the power stored in a PowerCrystal.
     * The crystal is consumed and the player gains the stored power.
     */
    private void claimPowerCrystal(@NotNull Player player, @NotNull ItemStack crystalItem) {
        PowerCrystal crystalHandler = plugin.getItemManager().getPowerCrystal();

        // Verify integrity (anti-duplication)
        if (!crystalHandler.verifyIntegrity(crystalItem)) {
            player.sendMessage("§cThis Power Crystal is corrupted or has been duplicated!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.3f);
            return;
        }

        String storedPowerId = crystalHandler.getStoredPowerId(crystalItem);
        if (storedPowerId == null) {
            player.sendMessage("§cThis Power Crystal is empty!");
            return;
        }

        Power newPower = plugin.getPowerManager().getPower(storedPowerId);
        if (newPower == null) {
            player.sendMessage("§cThe power stored in this crystal no longer exists!");
            return;
        }

        // Confirm with player (we'll consume the crystal, remove old power, assign new one)
        Power oldPower = plugin.getPowerManager().getPlayerPower(player);
        if (oldPower != null) {
            plugin.getPowerManager().removePlayerPower(player);
        }

        // Assign the new power
        plugin.getPowerManager().setPlayerPower(player, newPower);
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data != null) {
            data.setPowerId(newPower.getId());
            data.setSelectedAbilityIndex(0);
        }

        // Consume the crystal
        crystalItem.setAmount(crystalItem.getAmount() - 1);

        // Ensure they have an Origin Core
        boolean hasCore = false;
        for (ItemStack invItem : player.getInventory().getContents()) {
            if (invItem != null && plugin.getItemManager().isOriginCore(invItem)) {
                hasCore = true;
                break;
            }
        }
        if (!hasCore) {
            var remaining = player.getInventory().addItem(plugin.getItemManager().createOriginCore());
            if (!remaining.isEmpty()) {
                player.getWorld().dropItem(player.getLocation(), remaining.get(0));
            }
        }

        String rawName = newPower.getName()
                .replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "").trim();
        player.sendMessage("§a✦ Power claimed: §e" + rawName);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING,
                player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
    }
}
