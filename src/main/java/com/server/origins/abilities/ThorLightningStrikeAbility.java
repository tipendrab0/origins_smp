package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Thor's Lightning Strike — targets the block the player is looking at
 * and strikes it with a vanilla lightning bolt.
 *
 * <p><b>Cost:</b> 30 Energy
 * <br><b>Cooldown:</b> 6 seconds
 * <br><b>Damage:</b> 10 true damage to all entities within 3 blocks
 *
 * <p><b>Easter Egg — Worthiness Test:</b>
 * If the lightning strikes an Anvil block, a custom
 * {@code "Fragment of Uru"} (Nether Star) is dropped.
 */
public class ThorLightningStrikeAbility extends BaseAbility {

    private static final double ENERGY_COST = 30.0;
    private static final long COOLDOWN_MS = 6_000;
    private static final double DAMAGE = 10.0;
    private static final double RADIUS = 3.0;
    private static final double RANGE = 50.0;

    @Override
    public @NotNull String getName() {
        return "Lightning Strike";
    }

    @Override
    public @NotNull String getDescription() {
        return "Call down a bolt of lightning from the heavens, dealing "
                + (int) DAMAGE + " damage to all nearby foes.";
    }

    @Override
    public long getCooldownMillis() {
        return getConfigCooldown(COOLDOWN_MS);
    }

    @Override
    public double getEnergyCost() {
        return getConfigEnergyCost(ENERGY_COST);
    }

    @Override
    public double getDamage() {
        return getConfigDamage(DAMAGE);
    }

    @Override
    public @NotNull String getDrawback() {
        return "Can trigger the Worthiness Test if striking an Anvil.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location target = getTargetLocation(player);
        if (target == null) return false;

        // ── Easter Egg: Worthiness Test ──
        Block targetBlock = target.getBlock();
        if (isAnvil(targetBlock)) {
            spawnUruFragment(target);
            player.sendMessage("§b✦ The Anvil accepted your strike! A §fFragment of Uru §bappears!");
        }

        // ── Strike lightning ──
        player.getWorld().strikeLightning(target);

        // ── Effects ──
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target, 40, 2, 1, 2, 0.5);
        player.getWorld().spawnParticle(Particle.FLASH, target, 1, 0, 0, 0, 0);
        player.getWorld().playSound(target, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2.0f, 0.7f);
        player.getWorld().playSound(target, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.5f, 0.5f);

        // ── Damage nearby entities ──
        for (Entity entity : player.getWorld().getNearbyEntities(target, RADIUS, 2.0, RADIUS)) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.damage(DAMAGE, player);
            }
        }

        return true;
    }

    private @NotNull Location getTargetLocation(@NotNull Player player) {
        var targetBlock = player.getTargetBlockExact((int) RANGE);
        if (targetBlock != null) {
            return targetBlock.getLocation().add(0.5, 1, 0.5);
        }
        return player.getLocation()
                .add(player.getLocation().getDirection().multiply(RANGE));
    }

    // ──────────────────────────────────────────────
    //  Easter Egg: Worthiness Test
    // ──────────────────────────────────────────────

    private boolean isAnvil(@NotNull Block block) {
        Material type = block.getType();
        return type == Material.ANVIL
                || type == Material.CHIPPED_ANVIL
                || type == Material.DAMAGED_ANVIL;
    }

    private void spawnUruFragment(@NotNull Location location) {
        ItemStack uru = new org.bukkit.inventory.ItemStack(Material.NETHER_STAR);
        var meta = uru.getItemMeta();
        if (meta != null) {
            meta.displayName(net.kyori.adventure.text.Component.text("§b§lFragment of Uru"));
            meta.lore(java.util.List.of(
                    net.kyori.adventure.text.Component.text("§7A shard of the legendary metal."),
                    net.kyori.adventure.text.Component.text("§8It hums with ancient power...")
            ));
            uru.setItemMeta(meta);
        }
        location.getWorld().dropItemNaturally(location.add(0, 0.5, 0), uru);
    }
}
