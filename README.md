<div align="center">

<img src="assets/logo.svg" alt="NusaFishing Logo" width="160" />

# NusaFishing

**A modern RPG fishing plugin for Paper / Purpur inspired by Fisch mechanics — featuring rod progression, Max Kg weight capacity, active baits, strike minigames, special fishing zones, dynamic market economy, automated tournaments, and modular configuration.**

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Paper](https://img.shields.io/badge/Platform-Paper%20%2F%20Purpur%201.21.4%2B%20%7C%2026.2%2B-1E88E5?style=for-the-badge&logo=minecraft&logoColor=white)
![Version](https://img.shields.io/badge/Version-1.5%2BSNAPSHOT-00C853?style=for-the-badge)
![License](https://img.shields.io/badge/License-GNU%20GPL%20v2-blue?style=for-the-badge)

**English** • [Bahasa Indonesia](README_ID.md) • [简体中文](README_CN.md)

[Features](#key-features) • [Gameplay Mechanics](#gameplay-mechanics) • [Modular Configuration](#modular-configuration) • [Texture Providers](#custom-texture-providers) • [Commands & Permissions](#commands--permissions) • [Placeholders](#placeholderapi) • [Build & Development](#build--development)

</div>

---

## Overview

**NusaFishing** transforms vanilla Minecraft fishing into a balanced, competitive, exploit-hardened RPG experience. Built natively for **Java 25**, all configuration files are split into clean modular YAML files so server administrators can manage rods, baits, fish species, locations, events, and rewards effortlessly.

---

## Key Features

- **Native Java 25 Runtime**: Compiles directly to Java 25 bytecode (`release 25`) without legacy Multi-Release JAR overhead.
- **Modular Configs & Auto-Migration**: Split into `config.yml`, `rods.yml`, `baits.yml`, `fishes.yml`, `locations.yml`, `events.yml`, and `rewards.yml` with automatic one-time migration from legacy `fishing.yml` / `config.yml`.
- **Rod Progression & Max Kg Capacity**: Each rod defines `durability`, `stamina_modifier`, `lure_level`, `max_weight_capacity`, and active **Special Abilities** that execute in gameplay.
- **Verified Bait System**: Baits in offhand or inventory grant lure speed, tier boost, quality, weight, and target-fish bonuses, with verified consumption on bite to prevent free-bait exploits.
- **Strike Minigame & Skill Scaling**: Interactive left-click minigame with real-time title progress bars, skill-based click reduction, and anti-bypass guards on inventory open, hotbar switch, hand swap, or item drop.
- **Balanced AFK Auto-Fishing (`/nf afk`)**: Automated reel-in and recast (supporting both mainhand and offhand rods) with configurable `luck-nerf` and `speed-nerf`, movement checks, stamina/durability validation, and anti-rod-swap checks.
- **Special Fishing Locations (`locations.yml`)**: World- and coordinate-scoped zones that genuinely boost `special_fish` and `RARE`–`MYTHIC` odds.
- **Mystic Events & Event Fish Collector**: Biome-based scheduled events with a dedicated collector GUI (`/nf collector`), capped combo streaks, and balanced bonus rewards.
- **Automated Tournaments**: Scheduled competitions (`MOST_FISH`, `HEAVIEST_FISH`, `HIGHEST_QUALITY`, `TOTAL_WEIGHT`, `SPECIFIC_SPECIES`) with offline/failed-deposit reward queuing.
- **Dynamic Economy (Vault)**: Fish prices scale with weight, quality, tier, and supply/demand market saturation that recovers every 15 minutes.
- **Ecosystem Integrations**: Supports **Vault**, **PlaceholderAPI**, **AuraSkills**, plus **Nexo**, **Oraxen**, **ItemsAdder**, and **Vanilla** (`CustomModelDataComponent` 1.21.4+ / 26.2+).

---

## Platform Requirements

| Component | Minimum | Recommended |
|---|---|---|
| **Minecraft Server** | Paper / Purpur 1.21.4 | Paper / Purpur 1.21.4+ or 26.2+ |
| **Java Runtime** | Java 25 | OpenJDK / Temurin 25 |
| **Economy** | Optional | [Vault](https://www.spigotmc.org/resources/vault.34315/) + Economy plugin |
| **Custom Textures** | Vanilla Resource Pack | Nexo / Oraxen / ItemsAdder |
| **Skills & Placeholders** | Optional | AuraSkills, PlaceholderAPI |

---

## Installation

1. Download the latest `nusafishing-<version>.jar` from [Releases](https://github.com/saryu14-hyc/nusafishing/releases).
2. Drop the JAR into your Paper/Purpur `plugins/` directory (ensure the server runs on **Java 25**).
3. Install any optional integrations (`Vault`, `PlaceholderAPI`, `AuraSkills`, `Nexo`, `Oraxen`, or `ItemsAdder`).
4. Start the server. Modular config files are generated under `plugins/nusafishing/` (legacy `fishing.yml` files are migrated automatically).

---

## Gameplay Mechanics

### 1. Rod Progression & Active Special Abilities (`rods.yml`)
Fish whose `min_weight` exceeds the rod's `max_weight_capacity` cannot be hooked, and caught weights are capped at the rod's capacity.

| Rod Tier | Default Capacity | Lure | Active Special Ability |
|---|---|---|---|
| `BASIC` | 25 kg | 1 | — |
| `INTERMEDIATE` | 100 kg | 2 | — |
| `ADVANCED` | 500 kg | 3 | 10% chance for `+1` fish tier boost |
| `EXPERT` | 2,500 kg | 4 | 20% chance for **Double Catch** (`2x` fish) |
| `MASTER` | 10,000 kg | 5 | 5% chance to roll directly from the `LEGENDARY` pool |
| `MYTHIC` | 50,000 kg | 6 | 10% chance to roll directly from the `MYTHIC` pool |

### 2. Bait System (`baits.yml`)
- Baits placed in the **offhand** are prioritized over main inventory slots.
- Reduces wait time (`+0` to `+5` extra Lure), boosts quality/weight/tier, and multiplies odds for matching `valid_fish`.
- Bonuses only apply when a bait charge is successfully consumed on bite.

### 3. Minigame, Stamina & Skills
- Casting and reeling heavy fish consume stamina (reduced by the rod's `stamina_modifier`).
- Fishing skill level improves fish quality (`getQualityModifier`), reduces minigame clicks (`getFishingSuccessChance`), and increases event fish odds.
- Opening an inventory, dropping the rod, swapping hands, or switching away from the rod aborts the active minigame.

### 4. Special Locations (`locations.yml`)
- Fishing inside a configured radius (world-validated) boosts `special_fish` weight by `3× fish_multiplier` and raises `RARE`–`MYTHIC` odds based on `rare_fish_chance`.

### 5. Dynamic Economy & Mystic Collector
- `/nf shop` provides rod/bait purchasing and fish selling (**Sell All** button in slot `51`, pagination in slots `48`–`50`, balance display in slot `53`).
- `/nf collector` buys event fish at `1.5x` value with capped combo streaks (max `10`; money bonuses scale strictly from the current sale value).

---

## Modular Configuration

All configuration files live in `plugins/nusafishing/`:

| File | Purpose |
|---|---|
| `config.yml` | Core settings (`auraskills`, `afk_fishing`, `tier_colors`, `economy`, `player` stamina, `tournaments`). |
| `rods.yml` | Custom fishing rod definitions (`fishing_rods`). |
| `baits.yml` | Custom bait definitions (`fishing_baits`). |
| `fishes.yml` | Custom fish species, weights, qualities, base prices, and tiers (`fishes`). |
| `locations.yml` | Special fishing zone definitions (`special_locations`). |
| `events.yml` | Event schedule/biome settings (`events`) and event fish (`event_fish`). |
| `rewards.yml` | Admin & broadcast rewards when creating special fishing locations. |

> **Upgrade Note:** Servers upgrading from legacy `fishing.yml` or old `config.yml` (`events`/`event_fish`) are automatically migrated once without re-injecting admin-deleted entries.

---

## Custom Texture Providers

Fish and rods in `fishes.yml`, `rods.yml`, and `events.yml` support pluggable texture providers:

| Provider | `texture_provider` | `texture_id` Format |
|---|---|---|
| **Vanilla** | `vanilla` | Optional `Material` name + `custom_model_data` |
| **Nexo** | `nexo` | `item_id` (e.g. `carbon_rod`) |
| **Oraxen** | `oraxen` | `item_id` (e.g. `mythic_rod`) |
| **ItemsAdder** | `itemsadder` | `namespace:item_id` (e.g. `nusafishing:poseidon_rod`) |

```yaml
nexo_carbon_rod:
  name: "Carbon Nexo Rod"
  description: "Lightweight carbon-fiber fishing rod."
  texture_provider: nexo
  texture_id: "carbon_rod"
  material: FISHING_ROD      # Fallback when provider is absent
  custom_model_data: 1010    # Fallback CustomModelData
  durability: 400
  stamina_modifier: 0.45
  tier: ADVANCED
  special_ability: true
  ability_description: "10% chance for a higher tier fish"
  price: 35000
  lure_level: 3
  max_weight_capacity: 750.0
```

---

## Commands & Permissions

Primary aliases: `/nusafishing`, `/nf`, `/fishing`

| Command | Description | Permission | Default |
|---|---|---|---|
| `/nf help` | Display command help | — | Everyone |
| `/nf shop` | Open the rod, bait & fish shop GUI | `nusafishing.shop` | `true` |
| `/nf sell [all]` | Sell held fish or all fish in inventory | `nusafishing.sell` | `true` |
| `/nf repair` | Repair held custom fishing rod | `nusafishing.repair` | `true` |
| `/nf afk` | Toggle AFK auto-fishing mode | `nusafishing.afk` | `true` |
| `/nf collector` | Open the Mystic Event Fish Collector GUI | `nusafishing.collector` | `true` |
| `/nf stats [player]` | View own or another player's fishing stats | `nusafishing.stats` / `nusafishing.stats.others` | `true` / `op` |
| `/nf tournament <join\|info\|leaderboard\|schedule>` | Tournament participation & info | — | Everyone |
| `/nf tournament <start\|end>` | Start or end a tournament | `nusafishing.admin.tournament` | `op` |
| `/nf rod <id> [amount]` | Give a custom fishing rod | `nusafishing.rod` | `op` |
| `/nf bait <id> [amount]` | Give custom bait | `nusafishing.bait` | `op` |
| `/nf location <list\|tp\|create\|delete>` | Manage special fishing locations | `nusafishing.admin` | `op` |
| `/nf event <start\|stop\|info>` | Manage mystic fishing events | `nusafishing.admin` | `op` |
| `/nf reload` | Reload all configurations & dependent systems | `nusafishing.admin.reload` | `op` |

---

## PlaceholderAPI

Expansion identifier: `nusafishing`

| Placeholder | Output |
|---|---|
| `%nusafishing_fish_caught%` | Total fish caught |
| `%nusafishing_legendary_caught%` | Total `LEGENDARY` fish caught |
| `%nusafishing_mythic_caught%` | Total `MYTHIC` fish caught |
| `%nusafishing_event_fish_caught%` | Total event fish caught |
| `%nusafishing_fishing_level%` | Player fishing skill level |
| `%nusafishing_fishing_exp%` | Current fishing skill XP |
| `%nusafishing_stamina%` | Current stamina (`0.0`) |
| `%nusafishing_max_stamina%` | Maximum stamina (`0.0`) |
| `%nusafishing_largest_fish_weight%` | Heaviest fish caught by player (kg) |
| `%nusafishing_largest_fish_name%` | Name of heaviest fish caught by player |
| `%nusafishing_top_fisher_<rank>%` | Player name at `<rank>` for most catches |
| `%nusafishing_top_fisher_count_<rank>%` | Catch count at `<rank>` |
| `%nusafishing_top_largest_fish_<rank>%` | Player name at `<rank>` for heaviest fish |
| `%nusafishing_top_largest_fish_weight_<rank>%` | Record weight at `<rank>` (kg) |

---

## Build & Development

### Prerequisites
- **JDK 25** (OpenJDK 25 / Eclipse Temurin 25)
- Gradle Wrapper (`./gradlew`)

### Build & Run Tests
```bash
./gradlew test build
```

The compiled JAR is generated at:
```text
build/libs/nusafishing-<version>.jar
```

---

## License

Licensed under the **GNU General Public License v2.0** — see [LICENSE](LICENSE) for full details.
