package com.server.origins.data;

import com.server.origins.powers.PowerTier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * In-memory model for a player's persistent data.
 *
 * <p>Fields: selected power, active ability index, energy, max energy,
 * strain, soul energy, Sovereign mimic state, and player stats
 * (kills, deaths, power history, soul extremes).
 * Persisted to YAML via {@link PlayerDataManager}.
 */
public class PlayerData {

    private final UUID playerId;
    private String powerId;
    private int selectedAbilityIndex;
    private double energy;
    private double maxEnergy;
    private double strain;
    private double soulEnergy; // -5.0 (Broken) to +5.0 (Pristine)
    @Nullable private String currentMimic; // Sovereign power: which power to mimic
    @Nullable private PowerTier tierOverride; // Upgraded tier (null = use power's base tier)

    // ── Player Stats ──
    private int totalKills;
    private int totalDeaths;
    private int pristineCount;
    private int brokenCount;
    private double highestSoulEnergy;
    private double lowestSoulEnergy;
    private final List<String> powerHistory;

    public PlayerData(@NotNull UUID playerId) {
        this.playerId = playerId;
        this.powerId = "none";
        this.selectedAbilityIndex = 0;
        this.energy = 100.0;
        this.maxEnergy = 100.0;
        this.strain = 0.0;
        this.soulEnergy = 0.0;
        this.currentMimic = null;
        this.tierOverride = null;
        this.totalKills = 0;
        this.totalDeaths = 0;
        this.pristineCount = 0;
        this.brokenCount = 0;
        this.highestSoulEnergy = 0.0;
        this.lowestSoulEnergy = 0.0;
        this.powerHistory = new ArrayList<>();
    }

    // ──────────────────────────────────────────────
    //  Getters / Setters
    // ──────────────────────────────────────────────

    public @NotNull UUID getPlayerId() {
        return playerId;
    }

    public @NotNull String getPowerId() {
        return powerId;
    }

    public void setPowerId(@NotNull String powerId) {
        this.powerId = powerId;
    }

    public int getSelectedAbilityIndex() {
        return selectedAbilityIndex;
    }

    public void setSelectedAbilityIndex(int selectedAbilityIndex) {
        this.selectedAbilityIndex = selectedAbilityIndex;
    }

    public double getEnergy() {
        return energy;
    }

    public void setEnergy(double energy) {
        this.energy = Math.max(0, Math.min(this.maxEnergy, energy));
    }

    public double getMaxEnergy() {
        return maxEnergy;
    }

    public void setMaxEnergy(double maxEnergy) {
        this.maxEnergy = maxEnergy;
    }

    public double getStrain() {
        return strain;
    }

    public void setStrain(double strain) {
        this.strain = Math.max(0, strain);
    }

    /**
     * Add strain (clamped to a reasonable max of 200).
     */
    public void addStrain(double amount) {
        this.strain = Math.max(0, Math.min(200, this.strain + amount));
    }

    // ──────────────────────────────────────────────
    //  Sovereign Mimic (currentMimic)
    // ──────────────────────────────────────────────

    /** Get the currently mimicked power ID for the Sovereign power. */
    public @Nullable String getCurrentMimic() {
        return currentMimic;
    }

    /** Set the power ID that the Sovereign should mimic. */
    public void setCurrentMimic(@Nullable String currentMimic) {
        this.currentMimic = currentMimic;
    }

    // ──────────────────────────────────────────────
    //  Soul Energy (Vitality Engine, -5.0 to +5.0)
    // ──────────────────────────────────────────────

    public double getSoulEnergy() {
        return soulEnergy;
    }

    /** Clamp soul energy to [-5.0, +5.0] and track extremes. */
    public void setSoulEnergy(double soulEnergy) {
        this.soulEnergy = Math.max(-5.0, Math.min(5.0, soulEnergy));
        // Track extremes
        if (this.soulEnergy > this.highestSoulEnergy) {
            this.highestSoulEnergy = this.soulEnergy;
        }
        if (this.soulEnergy < this.lowestSoulEnergy) {
            this.lowestSoulEnergy = this.soulEnergy;
        }
    }

    /** Add soul energy with clamping and extreme tracking. */
    public void addSoulEnergy(double amount) {
        setSoulEnergy(this.soulEnergy + amount);
    }

    /** Whether the player's core is broken (cannot use abilities). */
    public boolean isSoulBroken() {
        return soulEnergy <= -5.0;
    }

    /** Whether the player's soul is pristine (double energy regen). */
    public boolean isSoulPristine() {
        return soulEnergy >= 5.0;
    }

    // ──────────────────────────────────────────────
    //  Player Stats
    // ──────────────────────────────────────────────

    public int getTotalKills() {
        return totalKills;
    }

    public void setTotalKills(int totalKills) {
        this.totalKills = Math.max(0, totalKills);
    }

    public void incrementKills() {
        this.totalKills++;
    }

    public int getTotalDeaths() {
        return totalDeaths;
    }

    public void setTotalDeaths(int totalDeaths) {
        this.totalDeaths = Math.max(0, totalDeaths);
    }

    public void incrementDeaths() {
        this.totalDeaths++;
    }

    /** K/D ratio, or 0 if no deaths. */
    public double getKDRatio() {
        if (totalDeaths == 0) return totalKills > 0 ? totalKills : 0.0;
        return (double) totalKills / totalDeaths;
    }

    public int getPristineCount() {
        return pristineCount;
    }

    public void setPristineCount(int pristineCount) {
        this.pristineCount = Math.max(0, pristineCount);
    }

    public void incrementPristine() {
        this.pristineCount++;
    }

    public int getBrokenCount() {
        return brokenCount;
    }

    public void setBrokenCount(int brokenCount) {
        this.brokenCount = Math.max(0, brokenCount);
    }

    public void incrementBroken() {
        this.brokenCount++;
    }

    public double getHighestSoulEnergy() {
        return highestSoulEnergy;
    }

    public void setHighestSoulEnergy(double highestSoulEnergy) {
        this.highestSoulEnergy = Math.max(-5.0, Math.min(5.0, highestSoulEnergy));
    }

    public double getLowestSoulEnergy() {
        return lowestSoulEnergy;
    }

    public void setLowestSoulEnergy(double lowestSoulEnergy) {
        this.lowestSoulEnergy = Math.max(-5.0, Math.min(5.0, lowestSoulEnergy));
    }

    public @NotNull List<String> getPowerHistory() {
        return powerHistory;
    }

    /** Record a power in history (avoids consecutive duplicates). */
    public void recordPower(@NotNull String powerId) {
        if (powerHistory.isEmpty() || !powerHistory.get(powerHistory.size() - 1).equals(powerId)) {
            powerHistory.add(powerId);
        }
    }

    // ──────────────────────────────────────────────
    //  Tier Override (Upgraded power tier)
    // ──────────────────────────────────────────────

    /**
     * Get the tier override for this player's power.
     * If set, this tier replaces the power's base {@link PowerTier}.
     * Null means the power uses its default tier.
     */
    public @Nullable PowerTier getTierOverride() {
        return tierOverride;
    }

    /**
     * Set a tier override. Pass null to revert to the power's default tier.
     */
    public void setTierOverride(@Nullable PowerTier tierOverride) {
        this.tierOverride = tierOverride;
    }

    /**
     * Get the effective tier for display/buff purposes.
     * Returns the override if set, otherwise falls back to the power's base tier.
     */
    public @NotNull PowerTier getEffectiveTier(@NotNull com.server.origins.powers.Power power) {
        return tierOverride != null ? tierOverride : power.getTier();
    }

    // ──────────────────────────────────────────────
    //  Object overrides
    // ──────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerData that)) return false;
        return playerId.equals(that.playerId);
    }

    @Override
    public int hashCode() {
        return playerId.hashCode();
    }

    @Override
    public String toString() {
        return "PlayerData{" +
                "uuid=" + playerId +
                ", power='" + powerId + '\'' +
                ", ability=" + selectedAbilityIndex +
                ", energy=" + String.format("%.1f", energy) +
                '/' + String.format("%.1f", maxEnergy) +
                ", strain=" + String.format("%.1f", strain) +
                ", kills=" + totalKills +
                ", deaths=" + totalDeaths +
                ", mimic='" + currentMimic + '\'' +
                '}';
    }
}
