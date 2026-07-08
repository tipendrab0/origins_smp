package com.server.origins.abilities;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

/**
 * Illusion & Cloak — the player becomes invisible and spawns a zombie decoy
 * wearing their head. After 5 seconds, the decoy dies and invisibility breaks.
 *
 * <p><b>Cost:</b> 30 Energy
 * <br><b>Cooldown:</b> 12 seconds
 */
public class IllusionCloakAbility extends BaseAbility {

    private static final double ENERGY_COST = 30.0;
    private static final long COOLDOWN_MS = 12_000;
    private static final int DURATION_TICKS = 100; // 5 seconds

    @Override
    public @NotNull String getName() {
        return "Illusion & Cloak";
    }

    @Override
    public @NotNull String getDescription() {
        return "Vanish from sight and leave a decoy to confuse your enemies.";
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
        return "Illusion breaks upon taking damage.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        // ── Invisibility ──
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.INVISIBILITY, DURATION_TICKS, 0, false, false, true));

        // Hide from other players
        player.getWorld().getPlayers().forEach(other -> other.hideEntity(com.server.origins.Main.getInstance(), player));

        // ── Spawn decoy zombie ──
        Zombie decoy = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        decoy.setAI(false);
        decoy.setSilent(true);
        decoy.setInvulnerable(false);
        decoy.setCollidable(false);
        decoy.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 999999, 255, false, false));
        decoy.setCanPickupItems(false);

        // Give decoy the player's head
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta) skull.getItemMeta();
        if (skullMeta != null) {
            skullMeta.setOwningPlayer(player);
            skull.setItemMeta(skullMeta);
        }
        decoy.getEquipment().setHelmet(skull);

        // ── Sound ──
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.0f, 1.0f);
        player.getWorld().spawnParticle(Particle.WITCH, player.getLocation().add(0, 1, 0),
                20, 0.5, 1, 0.5, 0.1);

        // ── Schedule cleanup ──
        new BukkitRunnable() {
            @Override
            public void run() {
                // Break illusion
                player.removePotionEffect(PotionEffectType.INVISIBILITY);
                player.getWorld().getPlayers().forEach(other -> other.showEntity(com.server.origins.Main.getInstance(), player));

                // Kill decoy with particles
                if (decoy.isValid()) {
                    decoy.getWorld().spawnParticle(Particle.WITCH,
                            decoy.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.05);
                    decoy.remove();
                }

                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.0f, 0.6f);
            }
        }.runTaskLater(com.server.origins.Main.getInstance(), DURATION_TICKS);

        return true;
    }
}
