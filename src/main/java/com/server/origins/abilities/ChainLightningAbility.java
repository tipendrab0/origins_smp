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
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Chain Lightning — strike a target with lightning, then bounce to nearby enemies.
 *
 * <p><b>Cost:</b> 35 Energy
 * <br><b>Cooldown:</b> 8 seconds
 * <br>Strikes up to 4 additional targets within 8 blocks of each bounce.
 * Each bounce has a 1.5-second delay.
 */
public class ChainLightningAbility extends BaseAbility {

    private static final double ENERGY_COST = 35.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final double INITIAL_RANGE = 30.0;
    private static final double BOUNCE_RADIUS = 8.0;
    private static final int MAX_BOUNCES = 4;
    private static final long BOUNCE_DELAY_TICKS = 30L; // 1.5 seconds

    @Override
    public @NotNull String getName() {
        return "Chain Lightning";
    }

    @Override
    public @NotNull String getDescription() {
        return "Strike a target with lightning that bounces to up to 4 nearby enemies.";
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
        return 8.0;
    }

    @Override
    public @NotNull String getDrawback() {
        return "High energy cost; chain can hit unintended targets.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        RayTraceResult result = player.rayTraceBlocks(INITIAL_RANGE);
        if (result == null || result.getHitBlock() == null) {
            player.sendMessage("§e⚡ No target in range!");
            return false;
        }

        Location hitLoc = result.getHitPosition().toLocation(player.getWorld());
        org.bukkit.entity.LightningStrike initial = player.getWorld().strikeLightning(hitLoc);

        // ── Find initial targets and bounce ──
        List<LivingEntity> hitEntities = new ArrayList<>();
        for (Entity e : player.getWorld().getNearbyEntities(hitLoc, 3, 3, 3)) {
            if (e instanceof LivingEntity le && !le.equals(player)) {
                hitEntities.add(le);
                break; // Only hit one initial target
            }
        }

        if (!hitEntities.isEmpty()) {
            scheduleBounce(player, hitEntities.get(0), hitLoc, 1);
        }

        // ── Easter Egg: Chain Lightning on Anvil → Fragment of Uru ──
        Block hitBlock = result.getHitBlock();
        if (hitBlock != null && hitBlock.getType() == Material.ANVIL) {
            hitBlock.setType(Material.AIR);
            ItemStack uru = new ItemStack(Material.NETHERITE_SCRAP);
            ItemMeta meta = uru.getItemMeta();
            if (meta != null) {
                meta.displayName(net.kyori.adventure.text.Component.text("§5Fragment of Uru"));
                meta.lore(java.util.List.of(
                        net.kyori.adventure.text.Component.text("§7A fragment from a god-forged anvil.")
                ));
                uru.setItemMeta(meta);
            }
            hitBlock.getWorld().dropItemNaturally(hitBlock.getLocation().add(0.5, 1, 0.5), uru);
            player.sendMessage("§5✦ The lightning shattered the anvil into a Fragment of Uru!");
        }

        player.getWorld().playSound(hitLoc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.8f);
        return true;
    }

    private void scheduleBounce(@NotNull Player player, @NotNull LivingEntity current, @NotNull Location lastLoc, int bounceNum) {
        if (bounceNum > MAX_BOUNCES) return;

        org.bukkit.Bukkit.getScheduler().runTaskLater(
                com.server.origins.Main.getInstance(),
                () -> {
                    if (!current.isValid() || current.isDead()) return;

                    Location currentLoc = current.getLocation();
                    player.getWorld().strikeLightning(currentLoc);
                    current.damage(6.0, player);
                    player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,
                            currentLoc.add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);

                    // Find next target (skip teammates)
                    for (Entity e : current.getWorld().getNearbyEntities(currentLoc, BOUNCE_RADIUS, BOUNCE_RADIUS, BOUNCE_RADIUS)) {
                        if (e instanceof LivingEntity le && !le.equals(player) && !le.equals(current)
                                && !isTeammate(player, le)) {
                            // Visual arc between
                            spawnArcParticles(currentLoc, le.getLocation());
                            scheduleBounce(player, le, currentLoc, bounceNum + 1);
                            break;
                        }
                    }
                },
                BOUNCE_DELAY_TICKS
        );
    }

    private boolean isTeammate(@NotNull Player player, @NotNull LivingEntity entity) {
        if (!(entity instanceof Player target)) return false;
        Team playerTeam = player.getScoreboard().getEntryTeam(player.getName());
        Team targetTeam = target.getScoreboard().getEntryTeam(target.getName());
        return playerTeam != null && targetTeam != null && playerTeam.equals(targetTeam);
    }

    private void spawnArcParticles(@NotNull Location from, @NotNull Location to) {
        for (double t = 0; t <= 1; t += 0.05) {
            Location point = from.clone().add(to.clone().subtract(from).toVector().multiply(t));
            from.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, point, 1, 0, 0, 0, 0);
        }
    }
}
