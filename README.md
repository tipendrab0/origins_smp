<p align="center">
  <img src="https://img.shields.io/badge/Paper%201.21.4-✓-blue?style=for-the-badge&logo=purism" alt="Paper 1.21.4">
  <img src="https://img.shields.io/badge/Powers-17-ff6b35?style=for-the-badge" alt="17 Powers">
  <img src="https://img.shields.io/badge/Abilities-32-ffd700?style=for-the-badge" alt="32 Abilities">
  <img src="https://img.shields.io/badge/Tiers-6-a335ee?style=for-the-badge" alt="6 Tiers">
  <img src="https://img.shields.io/badge/PAPI-✓-brightgreen?style=for-the-badge" alt="PAPI">
  <img src="https://img.shields.io/badge/WG-optional-8a2be2?style=for-the-badge" alt="WorldGuard">
</p>

<h1 align="center">⚡ Origins SMP</h1>
<p align="center"><em>Build your legacy. Forge your origin. Command the extraordinary.</em></p>

<p align="center">
  A modular, fully-featured Origins/Powers SMP plugin for <strong>Paper 1.21.4</strong>.<br>
  17 unique powers across 6 rarity tiers, 32 abilities, a deep vitality engine,<br>
  anti-grief terraforming, custom crafting, power trading, and a weighted draft pool.
</p>

---

## 🌟 Features at a Glance

| What | Why You'll Love It |
|------|-------------------|
| **17 Unique Powers** | From Greek gods to anime legends, each with 2 handcrafted abilities |
| **32 Abilities** | Ray-traced beams, chain lightning, gravity wells, time stasis — no two feel the same |
| **6 Rarity Tiers** | Common→Mythic — higher tiers grant stronger passive buffs on ability cast |
| **Power Upgrade System** | Spend Awakening Shards to upgrade your power's tier for better combat effects |
| **The Vitality Engine** | Dynamic soul energy that changes how you play — go Pristine or risk breaking |
| **Weighted Draft Pool** | Rarer powers have fewer copies. Legendary powers are actually legendary |
| **Vanilla Crafting Recipes** | Craft Awakening Shards, Nullification Shackles, and Trade Tokens |
| **Power Trading System** | Extract powers into tradeable crystals, claim crystals, swap origins with others |
| **Guaranteed Reroll Tiers** | Spend more shards for a guaranteed minimum tier when re-rolling |
| **Anti-Grief Terraforming** | Crumble, Glacier, Arena — all blocks restore automatically |
| **Combat Tagging** | 15-second tag with harsh punishments for combat loggers |
| **Custom Death Messages** | Every power has its own flavor text |
| **BossBar UI** | Persistent, real-time energy display at the top of your screen |
| **Sovereign Power** | Hidden admin-only power that can mimic ALL others |
| **Performance Optimized** | Configurable tick intervals, cached BossBar updates, minimal allocations |
| **PlaceholderAPI + WorldGuard** | Full PAPI expansion, optional WG region protection |
| **Live Config Reloading** | Tweak cooldowns, costs, damage without restarting |
| **Persistent Stats** | Kills, deaths, K/D, power history, soul extremes, tier upgrades |

---

## 📡 Table of Contents

- [Quick Start](#rocket-quick-start)
- [The Origin Core — How to Use Your Powers](#sparkles-the-origin-core--how-to-use-your-powers)
- [Rarity & Power Tier System](#crown-rarity--power-tier-system)
- [Power Upgrade System](#arrow_up-power-upgrade-system)
- [Power Trading System](#handshake-power-trading-system)
- [Complete Powers List](#fire-complete-powers-list)
- [Custom Items & Crafting Recipes](#hammer-custom-items--crafting-recipes)
- [The Vitality (Soul Energy) Engine](#zap-the-vitality-soul-energy-engine)
- [The Weighted Draft Pool](#dart-the-weighted-draft-pool)
- [Combat Tag System](#crossed_swords-combat-tag-system)
- [BossBar & Action Bar UI](#bar_chart-bossbar--action-bar-ui)
- [Data Persistence](#floppy_disk-data-persistence)
- [Custom Death Messages](#skull-custom-death-messages)
- [Commands & Permissions](#keyboard-commands--permissions)
- [Performance Configuration](#rocket-performance-configuration)
- [Integrations](#link-integrations)
- [Configuration](#wrench-configuration)
- [Building from Source](#hammer-building-from-source)
- [Tips & Tricks](#bulb-tips--tricks)
- [FAQ](#question-faq)

---

## 🚀 Quick Start

```bash
# 1. Drop Origins.jar into plugins/
# 2. Ensure PlaceholderAPI.jar is also there (required)
# 3. (Optional) Drop WorldGuard.jar for region protection
# 4. Restart your server
# 5. Run these commands to get started:

/origin menu       # See all powers, upgrade & trade options
/origin info       # Check your power, tier, energy, and soul state
/origin howto      # Learn how to use the Origin Core
/origin list       # See EVERY power with all stats, tiers, and costs
```

On first launch, the plugin generates:
```
plugins/Origins/
├── config.yml              # Ability values, performance settings
├── playerdata/             # Per-player YAML persistence
│   └── <uuid>.yml
└── server_data.yml         # Draft pool state — survives restarts
```

---

## ✨ The Origin Core — How to Use Your Powers

Every player receives an **Origin Core** (Nether Star) in hotbar slot 9 on join.

### Controls

| Action | What Happens |
|--------|-------------|
| **Left-Click** (air/block) | 🔄 **Cycle** to the next ability |
| **Right-Click** (air/block) | ⚡ **Cast** selected ability + tier buffs |
| **Shift + Right-Click** | 💥 **Cast Ability 2** (ultimate) directly |
| **Sneak + Right-click (Broken soul)** | 💎 Use Awakening Shard to restore soul |

### The Cast Pipeline

```
① Cooldown check      → "⏳ on cooldown!"
② WorldGuard check    → "can't use in protected region"
③ canUse() check      → Per-ability conditions
④ Nullification check → Offhand shackles? Powers suppressed!
⑤ Energy check        → "⚡ Not enough energy!"
⑥ EXECUTE!            → Sets cooldown, applies TIER BUFFS, tracks strain
```

> **Tier Buffs:** After a successful cast, your power's tier applies potion effects (Speed, Strength, Resistance, Regen). Higher tiers = stronger effects!

---

## 👑 Rarity & Power Tier System

Every power belongs to one of 6 rarity tiers. When you cast an ability, you receive self-buff potion effects based on your power's tier.

| Tier | Weight | Pool Copies | Color | Self-Buff Effects | Bonus Hearts | Total HP |
|:----:|:------:|:-----------:|:-----:|-------------------|:------------:|:--------:|
| **Common** | 35 | 7 copies | Gray | Speed I (3s) | — | 10 ❤️ |
| **Uncommon** | 25 | 5 copies | Green | Speed I (4s) + Strength I (3s) | +1 ❤️ | 11 ❤️ |
| **Rare** | 20 | 4 copies | Blue | Speed II (3s) + Strength I (4s) | +2 ❤️ | 12 ❤️ | +2 ❤️ | 12 ❤️ |
| **Epic** | 13 | 2 copies | Purple | Speed II (4s) + Strength II (3s) + Resistance I (3s) | +4 ❤️ | 14 ❤️ |
| **Legendary** | 7 | 1 copy | Gold | Speed II (5s) + Strength II (4s) + Resistance I (4s) | +6 ❤️ | 16 ❤️ |
| **Mythic** | 0 | Admin only | Red | Speed III (5s) + Strength III (4s) + Resistance II (4s) + Regen II (3s) | +10 ❤️ | 20 ❤️ |

**Tier Distribution:**

| Tier | Powers |
|:----:|--------|
| ⬜ Common | Lightning, Vanguard |
| 🟩 Uncommon | Blueflame, Gambler, Telekinesis |
| 🟦 Rare | Stormforged, Voidwalker, Shadowtongue, Decay |
| 🟪 Epic | Zeus, Poseidon, Chronos, Apollo |
| 🟨 Legendary | Equinox, Hades, Ares |
| 🟥 Mythic | Sovereign |

---

## ⬆ Power Upgrade System

Spend Awakening Shards in the **Upgrade Menu** (`/origin menu` → "Upgrade Tier") to permanently upgrade your power's tier. Your abilities stay the same, but your passive buffs get stronger.

### Upgrade Costs

| Upgrade | Shards Required |
|:--------|:---------------:|
| Common → Uncommon | 5 |
| Uncommon → Rare | 10 |
| Rare → Epic | 20 |
| Epic → Legendary | 40 |
| Legendary → Mythic | 100 |

The tier override is saved to your player data and survives restarts.

---

## 🤝 Power Trading System

The trading system lets you exchange origins with other players. Access it via:

1. **Craft a Merchant's Contract** (Paper + Ink Sac + Feather + Gold Nugget + Lapis)
2. **Right-click** the contract to open the Trade Menu
3. Choose from three options:

### Extract Power
Converts your current power into a **Power Crystal** (tradeable item). Your power is removed, and you receive a crystal containing its essence. Anyone who right-clicks the crystal claims the power (and loses their own).

### Claim Crystal
If you have a Power Crystal in your inventory, this option claims its stored power. Your current power (if any) is replaced.

### Swap Origins
Stand within 5 blocks of another player who has a power, and swap origins with them. Both players' powers are exchanged.

### Power Crystals
- Stored in a special item (Amethyst Cluster, CMD 10005)
- Contains the power's ID, tier, and display name in PDC
- Protected by the anti-duplication UUID system
- Right-click directly to claim, or use the Trade Menu

---

## 🔥 Complete Powers List

Every power below includes its passive, tier, abilities with exact costs, drawbacks, and easter eggs.

---

### ⚡ 1. Lightning — Storm Caller ⬜ Common

| Passive | Details |
|---------|---------|
| Effect | Lightning spark particles during storms |

| Ability | Energy | Cooldown | Damage | What It Does |
|---------|:------:|:--------:|:------:|-------------|
| **Lightning Strike** | 35⚡ | 5s | 6❤ | Call lightning from the sky |
| **Dash** | 15⚡ | 4s | — | Short-distance lightning lunge |

---

### 🦸 2. Vanguard ⬜ Common

| Passive | Details |
|---------|---------|
| Speed II + Jump Boost II | Permanent, sprint trail |
| +4 Max Hearts | UUID-tagged AttributeModifier |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **💥 Titan Slam** | 20⚡ | 6s | Ground-pound shockwave, 5-block knockback |
| **🌠 Meteor Leap** | 10⚡ | 5s | Launch high, no fall damage |

---

### 🔥 3. Blueflame — Cold Fires 🟩 Uncommon

| Passive | Details |
|---------|---------|
| Fire Resistance | Permanent, soul flame particles |

| Ability | Energy | Cooldown | Damage | What It Does |
|---------|:------:|:--------:|:------:|-------------|
| **Incinerate** | 10⚡ | 3s | 2❤ | Ray-traced soul flame beam |
| **Propulsion** | 12⚡ | 5s | — | Rocket forward with flame trail |

---

### 🌩️ 4. Stormforged 🟦 Rare

| Passive | Details |
|---------|---------|
| Storm Guard | 20% chance to reflect 2❤ lightning on melee |

| Ability | Energy | Cooldown | Damage | What It Does |
|---------|:------:|:--------:|:------:|-------------|
| **Heaven's Wrath** | 35⚡ | 6s | 3❤ | AoE lightning, 3-block radius |
| **Thunder Rush** | 15⚡ | 6s | — | Thunder lunge, negates fall damage |

---

### ❄️🔥 5. Equinox 🟨 Legendary

| Passive | Details |
|---------|---------|
| Elemental Immunity | Immune to freeze AND fire tick damage |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Glacier** | 20⚡ | 10s | 3×3 Frosted Ice wall |
| **Flashfire** | 20⚡ | 10s | Expanding fire cone, 10-block arc |

---

### 🎭 6. Shadowtongue 🟦 Rare

| Passive | Details |
|---------|---------|
| Backstabber | +40% damage from behind (vector dot-product detection) |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Illusion & Cloak** | 15⚡ | 12s | Invisibility + zombie decoy |
| **Mind Trick** | 15⚡ | 8s | Teleport to looked-at location (20 blocks) |

---

### 💀 7. Hades 🟨 Legendary

| Passive | Details |
|---------|---------|
| Underworld Armor | Below Y=0: 25% damage reduction |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Soul Harvest** | 25⚡ | 12s | Gravity vortex + Wither II |
| **Shadow Realm** | 30⚡ | 8s | Wither Skull, Blindness + Darkness |

---

### 🌌 8. Voidwalker 🟦 Rare

| Passive | Details |
|---------|---------|
| Void Aura | Portal/soul particles, purple sprint trail |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Blink** | 12⚡ | 4s | Short-range teleport (8 blocks) |
| **Shadow Meld** | 18⚡ | 14s | Invisibility + Speed II |

---

### ⚡ 9. Zeus 🟪 Epic

| Passive | Details |
|---------|---------|
| Cloud Walker | No fall damage above Y=100, Slow Falling below |

| Ability | Energy | Cooldown | Damage | What It Does |
|---------|:------:|:--------:|:------:|-------------|
| **Chain Lightning** | 35⚡ | 8s | 3❤ + 4 bounces | Lightning bolt bounces to 4 targets |
| **Divine Wrath** | 40⚡ | 12s | 7.5❤ | 1.5s telegraph → 15 AoE damage |

---

### 🌊 10. Poseidon 🟪 Epic

| Passive | Details |
|---------|---------|
| Aquatic Overlord | Water Breathing + Dolphin's Grace. +20% speed in water/rain |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Riptide Dash** | 15⚡ | 7s | Forward launch with knockback wave |
| **Geyser** | 10⚡ | 6s | Bubble pillar launches entities upward |

---

### ⏳ 11. Chronos 🟪 Epic

| Passive | Details |
|---------|---------|
| Timeless | Cancels Wither, Slowness, Poison, Weakness, Hunger |
| Memory Frame | Records location + health snapshots every second (5-second memory) |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Time Rewind** | 25⚡ | 15s | Teleport + restore health to 5 seconds ago |
| **Temporal Stasis** | 40⚡ | 20s | Freeze ALL entities within 15 blocks for 3s |

---

### 🎲 12. The Gambler 🟩 Uncommon

| Passive | Details |
|---------|---------|
| Lucky Coin | 15% dodge chance against ANY damage |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Roll the Dice** | 15⚡ | 10s | RNG: Heal, Strength I, Speed II, or lightning |
| **Jackpot** | 20⚡ | 8s | 50/50: 1❤ or 10❤ true damage |

---

### ⚔️ 13. Ares 🟨 Legendary

| Passive | Details |
|---------|---------|
| Bloodlust | On kill: Strength I + Regeneration I for 5 seconds |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **War Cry** | 20⚡ | 8s | AOE roar, Weakness II + knockback |
| **The Colosseum** | 40⚡ | 30s | 1v1 cage match, 10×10×10, 10 seconds |

---

### ☀️ 14. Apollo 🟪 Epic

| Passive | Details |
|---------|---------|
| Photosynthesis | Daytime + sky access → 2× soul/hunger regen |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Solar Flare** | 20⚡ | 10s | Flashbang blind + fire, 15-block radius |
| **Piercing Light** | 15⚡ | 5s | Armor-ignoring spectral arrow, 4❤ true damage |

---

### 🧠 15. Telekinesis 🟩 Uncommon

| Passive | Details |
|---------|---------|
| Zero Fall Damage | Total immunity |

| Ability | Energy | Cooldown | Damage | What It Does |
|---------|:------:|:--------:|:------:|-------------|
| **Gravity Choke** | 20⚡ | 8s | 1❤/sec | Levitate + crush target over time |
| **Meteor Strike** | 25⚡ | 8s | — | Rain 3 anvils from the sky |

---

### 💀 16. Decay 🟦 Rare

| Passive | Details |
|---------|---------|
| Wither Touch | 25% melee chance → Wither II for 3s |

| Ability | Energy | Cooldown | What It Does |
|---------|:------:|:--------:|-------------|
| **Crumble** | 20⚡ | 6s | Collapse 3×3×3 blocks into dust (regen'd) |
| **Ash Wave** | 30⚡ | 10s | AoE damage + Wither III |

---

### 👑 17. Sovereign 🟥 Mythic (Admin Only)

| Passive | Details |
|---------|---------|
| Omnipotence | Zero fall damage, zero fire, permanent +5.0 Soul Energy |

| Action | What It Does |
|--------|-------------|
| **Left-Click** | Cycle through ALL 16 powers (Master Cycle) |
| **Right-Click** | Cast mimicked power's selected ability |
| **Shift+Right-Click** | Cast mimicked power's ability 2 |

---

## 🔨 Custom Items & Crafting Recipes

All custom items use **PersistentDataContainer (PDC)** for identification — immune to anvil forging.

### Custom Items

| Item | CMD | Material | How to Get |
|------|:---:|:--------:|:-----------|
| **✦ Origin Core** | 10001 | nether_star | Given on join / respawn |
| **✦ Awakening Shard** | 10002 | amethyst_shard | Crafting + command |
| **☠ Shattered Core** | 10003 | bedrock | When soul breaks |
| **❖ Nullification Shackles** | 10004 | chain | Crafting + command — *Resistance I while worn* |
| **✦ Power Crystal** | 10005 | amethyst_cluster | Trade Menu → Extract Power |
| **✦ Trade Token** | 10006 | paper | Crafting — *Speed I for 10s on use* |

### Crafting Recipes

All recipes are vanilla crafting table recipes, discoverable in the recipe book.

#### Awakening Shard
```
┌───┬───┬───┐
│ D │ O │ D │
│ O │ N │ O │
│ D │ O │ D │
└───┴───┴───┘
D = Diamond, O = Obsidian, N = Netherite Ingot
→ 1 Awakening Shard
```

#### Nullification Shackles
```
┌───┬───┬───┐
│ N │ E │ N │
│ E │ C │ E │
│ N │ E │ N │
└───┴───┴───┘
N = Netherite Scrap, E = Echo Shard, C = Chain
→ 1 Nullification Shackle
• Grants Resistance I while worn
```

#### Trade Token
```
┌───┬───┬───┐
│ D │ G │ D │
│ G │ E │ G │
│ D │ G │ D │
└───┴───┴───┘
D = Diamond, G = Gold Ingot, E = Emerald
→ 1 Trade Token
• Grants Speed I for 10 seconds on use
```

### Anti-Duplication System

Every custom item carries a **unique UUID** in its PDC. The `verifyIntegrity()` method checks this UUID exists, preventing:
- Anvil-renamed items impersonating real items
- Illegitimate duplication
- Command-given items without proper UUIDs

---

## ⚡ The Vitality (Soul Energy) Engine

### Soul Energy Scale

```
  -5.0        -2.0         0         +2.0        +5.0
  ☠☠ ────────☠──────── ● ────────✦──────── ✦✦
BROKEN     Negative    Neutral    Positive   PRISTINE
```

### States & Effects

| Soul Level | State | Mechanical |
|:----------:|:-----:|:----------|
| +5.0 | Pristine | 🚀 **Double energy regen!** Aqua nametag |
| +2.0 to +4.9 | Positive | Normal |
| -2.0 to +1.9 | Neutral | Normal |
| -4.9 to -2.1 | Negative | Dark gray nametag |
| -5.0 | Broken | 🔒 **All abilities locked!** Core → Shattered Core |

### How Soul Energy Changes

| Event | Change |
|-------|:------:|
| Kill another player | +1.0 |
| Killed by a player | -1.0 (killer gains +1.0) |
| Killed while combat-tagged | -1.0 (tagger gets +1.0) |
| Untagged environmental death | -0.5 |
| Shift+Right-click Awakening Shard (Broken) | Resets to 0.0 |

### Energy Auto-Refill

Energy regenerates automatically at **+2 per second** (configurable). If your soul is Pristine, regen is **doubled to +4/sec**. The BossBar updates in real-time.

---

## 🎯 The Weighted Draft Pool

Powers are distributed through a weighted draft pool. Higher-tier powers have fewer copies, making them rarer.

### Pool Composition

| Tier | Powers | Copies Each | Total Entries |
|:----:|:------:|:-----------:|:-------------:|
| Common | 2 | 7 | 14 |
| Uncommon | 3 | 5 | 15 |
| Rare | 4 | 4 | 16 |
| Epic | 4 | 2 | 8 |
| Legendary | 3 | 1 | 3 |
| **Total** | **16** | | **56** |

### Individual Power Odds

| Tier | Each Power's Chance |
|:----:|:-------------------:|
| Common (e.g. Lightning) | ~12.5% |
| Rare (e.g. Thor) | ~7.1% |
| Legendary (e.g. Ares) | ~1.8% |

**How it works:**
1. All 16 assignable powers are shuffled into the weighted pool
2. First joiners draw unique powers — no duplicates until pool empties
3. When pool empties, reshuffled with full weights
4. Re-rolling or resetting returns the power to the pool
5. Pool state persists to `server_data.yml`

### Reroll with Guaranteed Minimum Tier

The reroll menu now scales costs with tier guarantees:

| Minimum Tier | Shards Required |
|:------------|:---------------:|
| Common (default) | 3 |
| Uncommon | 5 |
| Rare | 10 |
| Epic | 18 |
| Legendary | 36 |

Spend more shards for a guaranteed minimum tier on your reroll!

---

## ⚔️ Combat Tag System

15-second combat tag with harsh punishment for loggers.

| Aspect | Details |
|--------|---------|
| Tag Duration | 15 seconds from last PvP damage |
| Who Gets Tagged | Both attacker and victim |
| Disconnect While Tagged | ❌ Player is killed (items drop) |
| Cleanup | Expired tags cleaned every 5 seconds |

---

## 📊 BossBar & Action Bar UI

Every player has a persistent **BossBar** (top of screen) showing energy:

| State | Color | Title | Progress |
|:-----:|:-----:|:------|:--------:|
| Normal | Blue | `Soul Energy: [current]/100` | 0.0–1.0 |
| Broken | Red | `Shattered Core` | 0.0 |

The **action bar** (above hotbar) shows:
- Power name & tier indicator
- Soul energy indicator (✦✦ Pristine / ☠☠ Broken)
- Energy: `23/100`
- Active cooldowns: `⚡Lightning Strike 4s`
- Strain percentage bar

> **Performance:** BossBar updates are skipped if energy hasn't changed, reducing network packets on low-RAM servers.

---

## 💾 Data Persistence

Everything is saved. No data loss.

| Field | Persisted |
|:------|:---------:|
| Power ID | ✅ |
| Selected Ability | ✅ |
| Energy / Max Energy | ✅ |
| Strain | ✅ |
| Soul Energy | ✅ |
| Sovereign Mimic | ✅ |
| **Tier Override (Upgrades)** | ✅ |
| Active Cooldowns | ✅ |
| Kills / Deaths | ✅ |
| Pristine / Broken Count | ✅ |
| Soul Extremes | ✅ |
| Power History | ✅ |

---

## 💀 Custom Death Messages

| Killer's Power | Message |
|:--------------:|---------|
| Ares | `[victim] lost the arena duel to [killer].` |
| Decay | `[victim] was disintegrated by [killer].` |
| Telekinesis | `[victim] was crushed by [killer]'s gravity.` |
| Gambler | `[victim] lost the jackpot to [killer].` |
| Blueflame | `[victim] was incinerated by [killer]'s soul flame.` |
| Thor | `[victim] was struck down by [killer]'s lightning.` |
| Hades | `[victim] was dragged to the underworld by [killer].` |
| Voidwalker | `[victim] was consumed by the void by [killer].` |
| Zeus | `[victim] was obliterated by [killer]'s divine wrath.` |

---

## ⌨️ Commands & Permissions

### Player Commands

| Command | Description |
|---------|-------------|
| `/origin menu` | 🏪 Open Origins menu (reroll, upgrade, trade) |
| `/origin info` | ℹ️ Show power, tier, energy, soul, abilities |
| `/origin list` | 📋 List ALL 17 powers with tiers, costs, damage |
| `/origin howto` | 📖 Interactive controls guide |

### Admin Commands (`origins.admin`)

| Command | Description |
|---------|-------------|
| `/origin stats [player]` | 📊 Detailed stats (kills, power history, soul) |
| `/origin set <player> <power>` | 🎯 Force-assign any power (including Sovereign) |
| `/origin energy <player> <add\|remove\|set> <amount>` | 🫀 Modify Soul Energy |
| `/origin shard <player> <amount>` | 💎 Give Awakening Shards |
| `/origin reset <player>` | 🔄 Wipe origin data, return to pool |
| `/origin reload` | 🔄 Reload config.yml live |

### Permissions

| Permission | Default | Access |
|------------|:-------:|:-------|
| `origins.command` | ✅ All | Basic commands |
| `origins.admin` | 🔒 Ops only | Admin commands |

---

## 🚀 Performance Configuration

Optimized for low-RAM servers. Add these to `config.yml`:

```yaml
settings:
  # Energy regeneration rate per second (default: 2.0)
  energy-regen-rate: 2.0

  # Strain decay rate per second (default: 1.5)
  strain-decay-rate: 1.5

  # Maximum energy (default: 100.0)
  max-energy: 100.0

  # Game tick interval in ticks (20 ticks = 1 second)
  # Increase to 40 for half-speed updates on low-RAM servers
  tick-interval-ticks: 20
```

### Performance Optimizations

| Optimization | Benefit |
|:-------------|:--------|
| Pre-compiled regex patterns | Avoids re-compilation every tick |
| Reusable StringBuilder | Zero allocation per tick |
| Array snapshot iteration | Safe concurrent modification |
| Skipped BossBar updates | Reduces network packets when energy unchanged |
| Configurable tick interval | Run at 1s, 2s, or more for low-end hardware |

---

## 🔗 Integrations

### PlaceholderAPI

| Placeholder | Description |
|:------------|:------------|
| `%origins_power%` | Current power name |
| `%origins_energy%` | Current energy |
| `%origins_max_energy%` | Max energy |
| `%origins_soul%` | Soul energy |
| `%origins_state%` | Soul state (Pristine/Broken) |
| `%origins_strain%` | Strain percentage |
| `%origins_kills%` | Total kills |
| `%origins_deaths%` | Total deaths |
| `%origins_kdr%` | K/D ratio |
| `%origins_ability%` | Selected ability name |
| `%origins_cooldown%` | Cooldown remaining (s) |

### WorldGuard (Optional)

When WorldGuard is present, abilities are blocked in protected regions where PVP or BLOCK_BREAK flags are denied. If absent, all checks pass.

---

## 🔧 Configuration

Reload live with `/origin reload`.

```yaml
# plugins/Origins/config.yml
powers:
  lightning:
    abilities:
      LightningStrikeAbility:
        cooldown: 5.0
        energy-cost: 35
        damage: 8.0
  # ... all 17 powers with configurable values
```

| Key | Type | Default | Description |
|:----|:----:|:-------:|:------------|
| `cooldown` | double | varies | Seconds between uses |
| `energy-cost` | double | varies | Energy consumed on use |
| `damage` | double | varies | Base damage dealt |

---

## 🔨 Building from Source

### Prerequisites

- **Java 21** (JDK)
- **Gradle 8.12+**

```bash
cd Origins
./gradlew build
# Output: build/libs/Origins-*.jar
```

---

## 💡 Tips & Tricks

### For Server Owners

1. **First joiners get best odds** — Announce restart times for fair power distribution
2. **Live balancing** — Edit config.yml → `/origin reload`
3. **Sovereign power** — Only for the server owner via `/origin set <player> sovereign`
4. **Crafting recipes** — Announce the recipes to your players so they know how to craft shards
5. **Upgrade system** — Let players know they can upgrade their power's tier for stronger buffs

### For Players

1. **Check your tier** with `/origin info` — plan your upgrade path
2. **Collect shards** — Craft them, then use them to upgrade or reroll
3. **Higher tier = better buffs** — Upgraded powers grant Speed, Strength, and Resistance on cast
4. **Trade wisely** — Extracting your power creates a tradeable crystal, but you lose your power
5. **Swap with friends** — Stand within 5 blocks and use the Trade Menu to swap origins
6. **Anti-duplication** — You can't dupe custom items thanks to unique PDC UUIDs

### Easter Egg Master List

| Power | Easter Egg | Trigger |
|:-----:|:-----------|:--------|
| Vanguard | Fishing Shockwave 🐟 | Titan Slam into water |
| Blueflame | Prometheus Fire 🔥 | Take damage from Blaze |
| Stormforged | Fragment of Uru ⚒️ | Lightning Strike an Anvil |
| Shadowtongue | Infinity Gamble ♾️ | Rename stick to "The Infinity Stones" |
| Hades | Cerberus Pact 🐕 | Tame a Wolf |
| Voidwalker | Void Corruption 🌌 | Drop below 4❤ |
| Zeus | Fragment of Uru ⚒️ | Chain Lightning an Anvil |
| Equinox | Ice Bridge ❄️ | Glacier on water |

---

## ❓ FAQ

**Q: How do I get a higher-tier power?**
A: Either upgrade your current power via the Upgrade Menu (costs shards), or reroll with a minimum tier guarantee (costs more shards for higher guarantees).

**Q: Can I trade powers with other players?**
A: Yes! Craft a Merchant's Contract, right-click it to open the Trade Menu, and choose Extract Power (creates a tradeable crystal), Claim Crystal (use someone else's crystal), or Swap Origins (exchange with a nearby player).

**Q: What's the point of upgrading tiers?**
A: Higher tiers grant stronger passive buffs when you cast abilities — Speed, Strength, Resistance, and eventually Regeneration.

**Q: How do I get Awakening Shards?**
A: Craft them! Diamond + Obsidian + Netherite Ingot in a crafting table yields 1 shard. You can also get them via `/origin shard` (admin).

**Q: What does the Nullification Shackles do?**
A: Wearing it in your offhand suppresses all origin powers (unable to cast abilities), but grants **Resistance I** as compensation — useful for PvP when you want to tank hits without relying on your power.

**Q: What's the Trade Token good for?**
A: Right-clicking a Trade Token opens the Trade Menu (extract/claim/swap powers) and also grants **Speed I for 10 seconds** — helping you get to the trading partner quickly.

**Q: How do I prevent item duplication?**
A: Every custom item has a unique UUID in its PDC. Duplicated or anvil-forged items won't pass the integrity check.

**Q: Can I run this on a low-RAM server?**
A: Yes. The plugin is optimized with configurable tick intervals, cached BossBar updates, and minimal allocations. Set `tick-interval-ticks: 40` in config.yml to halve the update frequency.

**Q: Can I add my own powers?**
A: Yes! Implement the `Power` interface, create abilities by extending `BaseAbility`, register them in `Main.onEnable()`.

---

<p align="center">
  <br>
  <strong>✦ Origins SMP — Build Your Legacy ⚡</strong><br>
  <em>Every power tells a story. What will yours be?</em>
</p>

<p align="center">
  <sub>Built for Paper 1.21.4 | 17 Powers | 32 Abilities | 6 Tiers | 5 Custom Items | 3 Crafting Recipes</sub>
</p>
