package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Titan Slam — unleashes a massive shockwave that knocks back nearby entities
 * and temporarily devastates the terrain.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 6 seconds
 * <br><b>Drawback:</b> If hunger < 6, deals 4 hearts of true damage to the caster.
 *
 * <p><b>Anti-Grief:</b> Uses {@link BlockRegenManager} to save and restore all
 * destroyed blocks after a short delay, preventing permanent map damage.
 *
 * <p><b>Easter Egg — Fishing Shockwave:</b>
 * If the player is looking straight down into water when activating,
 * 3–5 raw cod/salmon spawn at the water's surface.
 */
public class DetroitSmashAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 6_000;
    private static final double KNOCKBACK_POWER = 3.0;
    private static final double RADIUS = 5.0;
    private static final int HUNGER_THRESHOLD = 6;
    private static final double TRUE_DAMAGE = 8.0; // 4 hearts
    private static final int REGEN_DELAY_TICKS = 100; // 5 seconds

    @Override
    public @NotNull String getName() {
        return "Titan Slam";
    }

    @Override
    public @NotNull String getDescription() {
        return "Smash the ground with immense force, sending enemies flying. "
                + "Costs hunger if used while starving.";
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
    public @NotNull String getDrawback() {
        return "If hunger is below " + HUNGER_THRESHOLD
                + ", deals 4 hearts of true damage to the caster.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location origin = player.getLocation();

        // ── Hunger drawback check ──
        if (player.getFoodLevel() < HUNGER_THRESHOLD) {
            player.damage(TRUE_DAMAGE);
            player.sendMessage("§cYour hunger faltered — the Smash drained your own vitality!");
        }

        // ── Easter Egg: Sonic Boom Fishing ──
        checkSonicBoomFishing(player);

        // ── Anti-Grief: save and break terrain blocks ──
        BlockRegenManager regen = Main.getInstance().getBlockRegenManager();
        List<Block> blocksToBreak = new ArrayList<>();

        int radius = (int) Math.ceil(RADIUS);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Block block = origin.getBlock().getRelative(dx, dy, dz);
                    if (block.getLocation().distanceSquared(origin) <= RADIUS * RADIUS) {
                        if (!block.isEmpty() && !block.isLiquid()) {
                            blocksToBreak.add(block);
                        }
                    }
                }
            }
        }

        if (!blocksToBreak.isEmpty()) {
            regen.breakAndRegen(player, blocksToBreak, REGEN_DELAY_TICKS);
        }

        // ── Knockback all nearby entities ──
        for (Entity entity : player.getWorld().getNearbyEntities(origin, RADIUS, 3.0, RADIUS)) {
            if (entity == player) continue;
            if (entity instanceof LivingEntity living) {
                Vector knockback = living.getLocation().toVector()
                        .subtract(origin.toVector()).normalize().multiply(KNOCKBACK_POWER);
                knockback.setY(0.5);
                living.setVelocity(knockback);
                living.damage(4.0, player); // small base damage
            }
        }

        // ── Effects (visual explosion only; terrain break already handled) ──
        player.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, origin, 1, 0, 0, 0, 0);
        player.getWorld().spawnParticle(Particle.EXPLOSION, origin, 20, 1.5, 0.5, 1.5, 0.1);
        player.getWorld().spawnParticle(Particle.CLOUD, origin, 30, 2, 0.5, 2, 0.05);
        player.getWorld().playSound(origin, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.7f);
        player.getWorld().playSound(origin, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.5f, 0.5f);

        return true;
    }

    /**
     * Sonic Boom Fishing Easter Egg:
     * If the player looks straight down (&lt; 20° pitch from vertical) into water,
     * spawn 3–5 raw cod/salmon at the surface.
     */
    private void checkSonicBoomFishing(@NotNull Player player) {
        float pitch = player.getLocation().getPitch();
        if (pitch < 70) return; // must be looking mostly down

        var targetBlock = player.getTargetBlockExact(20);
        if (targetBlock == null) return;
        if (!targetBlock.isLiquid()) return;

        // Found water — spawn fish
        int count = 3 + (int) (Math.random() * 3); // 3–5
        Location surface = targetBlock.getLocation().add(0.5, 1, 0.5);

        for (int i = 0; i < count; i++) {
            var fish = player.getWorld().dropItemNaturally(
                    surface.clone().add(Math.random() - 0.5, 0, Math.random() - 0.5),
                    new org.bukkit.inventory.ItemStack(
                            Math.random() > 0.5 ? org.bukkit.Material.COD : org.bukkit.Material.SALMON
                    )
            );
            fish.setVelocity(new Vector(0, 0.3, 0));
        }

        player.sendMessage("§b✦ Sonic Boom Fishing! You blasted " + count + " fish out of the water!");
        player.getWorld().playSound(surface, Sound.ENTITY_FISHING_BOBBER_SPLASH, 1.0f, 1.5f);
    }
}
