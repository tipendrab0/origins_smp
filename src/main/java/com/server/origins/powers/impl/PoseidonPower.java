package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.GeyserAbility;
import com.server.origins.abilities.RiptideDashAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Poseidon — God of the Sea, ruler of oceans and storms.
 *
 * <p><b>Passive (Aquatic Overlord):</b> Permanent Water Breathing + Dolphin's Grace.
 * In water/rain: +20% movement speed.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Riptide Dash</b> — forward launch with knockback wave in rain</li>
 *   <li><b>Geyser</b> — bubble pillar that launches entities upward</li>
 * </ol>
 *
 * <p><b>Drawback (Dehydration):</b> >5 continuous minutes in Desert/Nether without
 * water submerging cuts max health in half until re-submerged.
 */
public class PoseidonPower extends BasePower {

    private static final String ID = "poseidon";
    private static final String NAME = "<dark_aqua><bold>✦ Poseidon</bold></dark_aqua>";
    private static final String DESCRIPTION =
            "Ruler of the oceans. The seas obey your command, and the "
            + "depths grant you power beyond mortal comprehension.";

    private static final long DEHYDRATION_THRESHOLD = 300_000; // 5 minutes in ms
    private static final double MAX_HEALTH_MODIFIER = -0.5; // -50% health

    private final UUID healthModUuid = UUID.fromString("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
    private final ConcurrentHashMap<UUID, Long> lastWaterTime = new ConcurrentHashMap<>();

    private final List<Ability> abilities;

    public PoseidonPower() {
        this.abilities = List.of(new RiptideDashAbility(), new GeyserAbility());
    }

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
        return PowerTier.EPIC;
    }

    @Override
    public @NotNull String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public @NotNull List<Ability> getAbilities() {
        return abilities;
    }

    @Override
    public void onAssign(@NotNull Player player) {
        player.sendMessage("§b✦ The seas roar your name: §3Poseidon§b!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_FISHING_BOBBER_SPLASH, 1.0f, 1.2f);
        player.getWorld().spawnParticle(Particle.SPLASH,
                player.getLocation().add(0, 1, 0), 40, 1, 1, 1, 0.1);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.removePotionEffect(PotionEffectType.WATER_BREATHING);
        player.removePotionEffect(PotionEffectType.DOLPHINS_GRACE);
        removeHealthModifier(player);
        lastWaterTime.remove(player.getUniqueId());
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Passive: Water Breathing + Dolphin's Grace ──
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.WATER_BREATHING, 100, 0, false, false, true));
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.DOLPHINS_GRACE, 100, 0, false, false, true));

        boolean inWater = player.getLocation().getBlock().isLiquid();
        boolean inRain = player.getWorld().hasStorm()
                && player.getWorld().getHighestBlockYAt(player.getLocation()) <= player.getLocation().getBlockY();

        // ── In water/rain: +20% movement speed ──
        if (inWater || inRain) {
            applySpeedModifier(player, 0.2);
        } else {
            removeSpeedModifier(player);
        }

        // ── Track water time for dehydration check ──
        UUID uuid = player.getUniqueId();
        if (inWater) {
            lastWaterTime.put(uuid, System.currentTimeMillis());
        }

        // ── Dehydration: Desert/Nether without water → halve max health ──
        String biome = player.getLocation().getBlock().getBiome().name().toLowerCase();
        boolean inDryBiome = biome.contains("desert")
                || player.getWorld().getEnvironment() == org.bukkit.World.Environment.NETHER;

        if (inDryBiome && !inWater) {
            Long lastWater = lastWaterTime.getOrDefault(uuid, 0L);
            if (lastWater == 0L) {
                lastWaterTime.put(uuid, System.currentTimeMillis());
            } else if (System.currentTimeMillis() - lastWater > DEHYDRATION_THRESHOLD) {
                applyHealthModifier(player);
            }
        } else {
            removeHealthModifier(player);
        }
    }

    // ──────────────────────────────────────────────
    //  Attribute modifiers
    // ──────────────────────────────────────────────

    private void applySpeedModifier(@NotNull Player player, double amount) {
        AttributeInstance attr = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (attr == null) return;
        // Remove old modifier
        attr.getModifiers().stream()
                .filter(m -> m.getName().equals("poseidon_speed"))
                .toList()
                .forEach(attr::removeModifier);
        attr.addTransientModifier(new AttributeModifier(
                UUID.fromString("b2c3d4e5-f6a7-8901-bcde-f12345678901"),
                "poseidon_speed", amount, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    private void removeSpeedModifier(@NotNull Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (attr == null) return;
        attr.getModifiers().stream()
                .filter(m -> m.getName().equals("poseidon_speed"))
                .toList()
                .forEach(attr::removeModifier);
    }

    private void applyHealthModifier(@NotNull Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;
        attr.getModifiers().stream()
                .filter(m -> m.getName().equals("poseidon_dehydration"))
                .toList()
                .forEach(attr::removeModifier);
        attr.addTransientModifier(new AttributeModifier(
                healthModUuid, "poseidon_dehydration",
                MAX_HEALTH_MODIFIER, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    private void removeHealthModifier(@NotNull Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;
        attr.getModifiers().stream()
                .filter(m -> m.getName().equals("poseidon_dehydration"))
                .toList()
                .forEach(attr::removeModifier);
    }
}
