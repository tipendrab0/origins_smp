package com.server.origins.powers.impl;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.BasePower;
import com.server.origins.powers.Power;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sovereign — the hidden master power reserved for the server owner.
 *
 * <p><b>Exclusivity:</b> This power is hidden from the GUI and the random
 * draft pool. It can ONLY be assigned via {@code /origin set <player> sovereign}.
 *
 * <p><b>Passive (Omnipotence):</b>
 * <ul>
 *   <li>Zero fall damage</li>
 *   <li>Zero fire damage</li>
 *   <li>Permanent Soul Energy of +5.0 (never drains)</li>
 * </ul>
 *
 * <p><b>The Master Cycle:</b>
 * <ul>
 *   <li><b>Left-Click:</b> Cycles through every registered power in the plugin</li>
 *   <li><b>Right-Click:</b> Casts the selected ability of the currently mimicked power</li>
 *   <li><b>Shift-Right-Click:</b> Casts ability 2 of the currently mimicked power</li>
 * </ul>
 */
public class SovereignPower extends BasePower {

    private static final String ID = "sovereign";
    private static final String NAME = "<gradient:#FF6B35:#FFD700><bold>✦ Sovereign</bold></gradient>";
    private static final String DESCRIPTION =
            "The master of all origins. Every power answers to your call.";

    /** Track which players have active Sovereign passive effects applied. */
    private final java.util.Map<UUID, Boolean> sovereignPlayers = new ConcurrentHashMap<>();

    @Override
    public @NotNull String getId() {
        return ID;
    }

    @Override
    public @NotNull String getName() {
        return NAME;
    }

    @Override
    public @NotNull PowerTier getTier() {
        return PowerTier.MYTHIC;
    }

    @Override
    public @NotNull String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public @NotNull List<Ability> getAbilities() {
        // Return the mimicked power's abilities, or empty if none selected
        Main plugin = Main.getInstance();
        if (plugin == null) return List.of();

        // Get the player from context — we need a player reference
        // This is called from HotbarControllerListener which uses power.getAbilities()
        // We can't get the player here directly, so return empty list and handle
        // the mimic routing in the controller listener instead.
        return List.of();
    }

    /**
     * Get the abilities of the currently mimicked power for a given player.
     * This is the primary method used by HotbarControllerListener.
     *
     * @param plugin the main plugin instance
     * @param playerId the player's UUID
     * @return the mimicked power's abilities, or empty list
     */
    public @NotNull List<Ability> getMimickedAbilities(@NotNull Main plugin, @NotNull UUID playerId) {
        PlayerData data = plugin.getPlayerDataManager().getCached(playerId);
        if (data == null) return List.of();

        String mimicId = data.getCurrentMimic();
        if (mimicId == null) return List.of();

        Power mimicked = plugin.getPowerManager().getPower(mimicId);
        if (mimicked == null || mimicked instanceof SovereignPower) return List.of();

        return mimicked.getAbilities();
    }

    // ──────────────────────────────────────────────
    //  Lifecycle
    // ──────────────────────────────────────────────

    @Override
    public void onAssign(@NotNull Player player) {
        sovereignPlayers.put(player.getUniqueId(), true);

        // Set soul energy to +5.0 (Pristine) permanently
        PlayerData data = Main.getInstance().getPlayerDataManager().loadOrCreate(player);
        data.setSoulEnergy(5.0);

        // Set default mimic to the first assignable power
        var assignable = Main.getInstance().getPowerManager().getAssignablePowers();
        if (!assignable.isEmpty()) {
            Power first = assignable.iterator().next();
            data.setCurrentMimic(first.getId());
        }

        player.sendMessage("§6✦ You have claimed the mantle of §eSovereign§6!");
        player.sendMessage("§7All powers answer to your call.");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 0.5f);
        player.getWorld().spawnParticle(Particle.FLASH,
                player.getLocation().add(0, 1, 0), 1, 1, 1, 1, 0);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        sovereignPlayers.remove(player.getUniqueId());

        PlayerData data = Main.getInstance().getPlayerDataManager().getCached(player.getUniqueId());
        if (data != null) {
            data.setCurrentMimic(null);
        }

        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        player.sendMessage("§7The mantle of Sovereign fades...");
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Passive: Omnipotence ──

        // 1. Zero fall damage — set fall distance to 0 every tick
        if (player.getFallDistance() > 0) {
            player.setFallDistance(0);
        }

        // 2. Zero fire damage — extinguish immediately
        if (player.getFireTicks() > 0) {
            player.setFireTicks(0);
        }

        // 3. Permanent +5.0 Soul Energy (Pristine)
        PlayerData data = Main.getInstance().getPlayerDataManager().getCached(player.getUniqueId());
        if (data != null && data.getSoulEnergy() < 5.0) {
            data.setSoulEnergy(5.0);
        }

        // 4. Permanent Fire Resistance (backup for fire tick immunity)
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.FIRE_RESISTANCE, 100, 0, false, false, false));

        // ── Visual: golden sovereign particles ──
        if (Math.random() < 0.15) {
            player.getWorld().spawnParticle(Particle.END_ROD,
                    player.getLocation().add(
                            Math.random() - 0.5, 1.0 + Math.random(), Math.random() - 0.5),
                    1, 0.1, 0.1, 0.1, 0.01);
        }
    }

    // ──────────────────────────────────────────────
    //  Master Cycle — called from HotbarControllerListener
    // ──────────────────────────────────────────────

    /**
     * Cycle the Sovereign's mimic to the next registered power.
     *
     * @param plugin the main plugin instance
     * @param player the sovereign player
     * @return the newly mimicked power, or null if no powers are registered
     */
    public @Nullable Power cycleMimic(@NotNull Main plugin, @NotNull Player player) {
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data == null) return null;

        var assignable = plugin.getPowerManager().getAssignablePowers();
        if (assignable.isEmpty()) return null;

        List<Power> powers = List.copyOf(assignable);
        String currentMimic = data.getCurrentMimic();

        // Find the index of the current mimic and advance by 1
        int nextIndex = 0;
        if (currentMimic != null) {
            for (int i = 0; i < powers.size(); i++) {
                if (powers.get(i).getId().equalsIgnoreCase(currentMimic)) {
                    nextIndex = (i + 1) % powers.size();
                    break;
                }
            }
        }

        Power next = powers.get(nextIndex);
        data.setCurrentMimic(next.getId());
        data.setSelectedAbilityIndex(0);

        // Send feedback
        String rawName = next.getName()
                .replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "")
                .trim();
        player.sendMessage("§6✦ Mimicking: §e" + rawName);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.8f);

        return next;
    }
}
