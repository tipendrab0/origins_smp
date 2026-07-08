package com.server.origins.listeners;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.abilities.FlashfireAbility;
import com.server.origins.abilities.GlacierAbility;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.menus.AbilityMenu;
import com.server.origins.powers.Power;
import com.server.origins.powers.impl.SovereignPower;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import com.server.origins.powers.PowerTier;
import org.bukkit.potion.PotionEffect;

import java.util.List;

/**
 * Fluid Combat Controller — handles ALL Origin Core interaction.
 *
 * <p>Replaces {@link HotbarProtectionListener} (slot protection) and
 * {@link PlayerListener} (ability trigger) with a unified control scheme:
 *
 * <ul>
 *   <li><b>Left-Click</b> (air/block):
 *       <ul>
 *         <li>Normal powers: Cycle to next available ability</li>
 *         <li>Sovereign: Cycle through all registered powers (Master Cycle)</li>
 *       </ul>
 *   </li>
 *   <li><b>Right-Click</b> (air/block): Cast selected ability (or mimicked ability for Sovereign)</li>
 *   <li><b>Shift + Right-Click</b>: Cast Ability 2 (secondary/ultimate)</li>
 * </ul>
 *
 * <p>Also handles drop protection, inventory locking, offhand swap prevention,
 * death drop removal, and respawn re-equip.
 */
public class HotbarControllerListener implements Listener {

    private static final int ORIGIN_CORE_SLOT = 8;

    private final Main plugin;

    public HotbarControllerListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    // ──────────────────────────────────────────────
    //  Drop protection
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (plugin.getItemManager().isOriginCore(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(
                    net.kyori.adventure.text.Component.text("§cYou cannot drop the Origin Core!")
            );
        }
    }

    // ──────────────────────────────────────────────
    //  Inventory click protection
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        ItemStack current = event.getCurrentItem();
        if (current != null && plugin.getItemManager().isOriginCore(current)) {
            event.setCancelled(true);
            player.sendActionBar(
                    net.kyori.adventure.text.Component.text("§cYou cannot move the Origin Core!")
            );
            return;
        }

        if (event.getClickedInventory() != null
                && event.getClickedInventory().getType() == InventoryType.PLAYER
                && event.getSlot() == ORIGIN_CORE_SLOT) {
            event.setCancelled(true);
        }
    }

    // ──────────────────────────────────────────────
    //  Drag protection
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player
                && event.getInventory().getType() == InventoryType.PLAYER
                && event.getNewItems().containsKey(ORIGIN_CORE_SLOT)) {
            event.setCancelled(true);
        }
    }

    // ──────────────────────────────────────────────
    //  Offhand swap protection
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        if (plugin.getItemManager().isOriginCore(event.getMainHandItem())
                || plugin.getItemManager().isOriginCore(event.getOffHandItem())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(
                    net.kyori.adventure.text.Component.text("§cYou cannot swap the Origin Core!")
            );
        }
    }

    // ──────────────────────────────────────────────
    //  Death drops — remove Origin Core from drops
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        List<ItemStack> drops = event.getDrops();
        drops.removeIf(item -> plugin.getItemManager().isOriginCore(item));
        event.getItemsToKeep().removeIf(item -> plugin.getItemManager().isOriginCore(item));
    }

    // ──────────────────────────────────────────────
    //  Respawn — re-equip Origin Core
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        boolean hasCore = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isOriginCore(item)) {
                hasCore = true;
                break;
            }
        }
        if (!hasCore) {
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                    player.getInventory().setItem(ORIGIN_CORE_SLOT,
                            plugin.getItemManager().createOriginCore())
            );
        }
    }

    // ──────────────────────────────────────────────
    //  ORIGIN CORE COMBAT CONTROLS
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (!plugin.getItemManager().isOriginCore(item)) return;

        // Cancel all block interaction while holding the Core
        event.setCancelled(true);

        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data == null) return;

        // ── Soul Broken check ──
        if (data.isSoulBroken()) {
            player.sendMessage("§c☠ Your soul is broken! Your Origin Core is shattered.");
            player.sendMessage("§7Shift-right-click an Awakening Shard to restore your soul.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.3f);
            return;
        }

        Power power = plugin.getPowerManager().getPlayerPower(player);
        if (power == null) {
            player.sendMessage("§cYou do not have an origin power! Use an Awakening Shard to unlock one.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        boolean isSovereign = power instanceof SovereignPower;

        // ── Sovereign: get abilities from the mimicked power ──
        List<Ability> abilities;
        if (isSovereign) {
            SovereignPower sov = (SovereignPower) power;
            abilities = sov.getMimickedAbilities(plugin, player.getUniqueId());
        } else {
            abilities = power.getAbilities();
        }

        if (abilities.isEmpty()) {
            if (isSovereign) {
                // Sovereign with no mimic selected yet — auto-cycle to first power
                SovereignPower sov = (SovereignPower) power;
                sov.cycleMimic(plugin, player);
                // Re-fetch abilities after setting mimic
                abilities = sov.getMimickedAbilities(plugin, player.getUniqueId());
                if (abilities.isEmpty()) return;
            } else {
                return;
            }
        }

        boolean isLeftClick = event.getAction() == Action.LEFT_CLICK_AIR
                || event.getAction() == Action.LEFT_CLICK_BLOCK;
        boolean isRightClick = event.getAction() == Action.RIGHT_CLICK_AIR
                || event.getAction() == Action.RIGHT_CLICK_BLOCK;

        // ── Left-click: for Sovereign, cycle through powers; otherwise cycle abilities ──
        if (isLeftClick) {
            if (isSovereign) {
                SovereignPower sov = (SovereignPower) power;
                sov.cycleMimic(plugin, player);
            } else {
                cycleAbility(player, data, abilities);
            }
            return;
        }

        if (!isRightClick) return;

        // ── Shift + Right-click: cast secondary (Ability 2, index 1) ──
        if (player.isSneaking()) {
            if (abilities.size() < 2) {
                player.sendMessage("§cYour power only has one ability.");
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
                return;
            }
            executeAbility(player, data, power, abilities.get(1));
            return;
        }

        // ── Right-click: cast selected ability ──
        int index = data.getSelectedAbilityIndex();
        if (index < 0 || index >= abilities.size()) {
            data.setSelectedAbilityIndex(0);
            index = 0;
        }
        executeAbility(player, data, power, abilities.get(index));
    }

    // ──────────────────────────────────────────────
    //  Ability execution logic
    // ──────────────────────────────────────────────

    private void cycleAbility(@NotNull Player player, @NotNull PlayerData data,
                              @NotNull List<Ability> abilities) {
        int next = (data.getSelectedAbilityIndex() + 1) % abilities.size();
        data.setSelectedAbilityIndex(next);

        // Update Origin Core PDC
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        var oc = plugin.getItemManager().getOriginCore();
        if (oc.isItem(mainHand)) {
            oc.setSelectedAbility(mainHand, next);
        } else {
            ItemStack offHand = player.getInventory().getItemInOffHand();
            if (oc.isItem(offHand)) {
                oc.setSelectedAbility(offHand, next);
            }
        }

        Ability ability = abilities.get(next);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.5f);
        player.sendActionBar(
                net.kyori.adventure.text.Component.text(
                        "§b§lSelected: §f" + ability.getName())
        );
    }

    private void executeAbility(@NotNull Player player, @NotNull PlayerData data,
                                @NotNull Power power, @NotNull Ability ability) {
        // Cooldown check
        if (plugin.getCooldownManager().isOnCooldown(player, ability.getName())) {
            int remaining = plugin.getCooldownManager().getRemainingSeconds(player, ability.getName());
            player.sendMessage("§c⏳ " + ability.getName() + " is on cooldown! (" + remaining + "s)");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        // WorldGuard region check (soft-depend)
        if (!com.server.origins.utils.WorldGuardHook.canCast(player, player.getLocation())) {
            player.sendMessage("§cYou cannot use your powers in a protected region!");
            return;
        }

        // canUse check
        if (!ability.canUse(player)) return;

        // Nullification Shackles check
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (plugin.getItemManager().isItem(offHand, "shackles")) {
            player.sendMessage("§cYour powers are suppressed by the Nullification Shackles!");
            return;
        }

        // Energy check
        if (!plugin.getEnergyManager().consumeEnergy(data, ability.getEnergyCost())) {
            player.sendMessage("§c⚡ Not enough energy! ("
                    + (int) data.getEnergy() + "/" + (int) plugin.getEnergyManager().getMaxEnergy() + ")");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        // Execute
        if (ability.execute(player)) {
            plugin.getCooldownManager().setCooldown(player, ability.getName(), ability.getCooldownMillis());

            // ── Apply tier-based self-buff potion effects ──
            applyTierEffects(player, power);

            // ── Half-Cold Half-Hot: track alternating element usage ──
            trackThermalAbility(player, ability);
        }
    }

    /**
     * Apply tier-based self-buff potion effects after a successful ability cast.
     * Higher-tier powers grant stronger and longer-lasting effects.
     */
    private void applyTierEffects(@NotNull Player player, @NotNull Power power) {
        PowerTier tier = power.getTier();
        for (PotionEffect effect : tier.getSelfEffects()) {
            player.addPotionEffect(effect);
        }
    }

    /**
     * Track thermal element usage for Half-Cold Half-Hot power.
     * Uses interface check to avoid instanceof chains.
     */
    private void trackThermalAbility(@NotNull Player player, @NotNull Ability ability) {
        if (ability instanceof GlacierAbility) {
            plugin.getPowerPassiveListener().trackThermalAbility(player, "ice");
        } else if (ability instanceof FlashfireAbility) {
            plugin.getPowerPassiveListener().trackThermalAbility(player, "fire");
        }
    }
}
