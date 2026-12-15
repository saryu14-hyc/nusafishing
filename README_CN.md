<div align="center">

<img src="assets/logo.svg" alt="NusaFishing Logo" width="160" />

# NusaFishing

**面向 Paper / Purpur 的现代 RPG 钓鱼插件，灵感源自 Fisch 玩法机制——包含鱼竿进阶、最大承重（Max Kg）、鱼饵系统、拉杆小游戏、特殊钓点、动态市场经济、自动钓鱼锦标赛与模块化配置。**

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Paper](https://img.shields.io/badge/Platform-Paper%20%2F%20Purpur%201.21.4%2B%20%7C%2026.2%2B-1E88E5?style=for-the-badge&logo=minecraft&logoColor=white)
![Version](https://img.shields.io/badge/Version-1.5%2BSNAPSHOT-00C853?style=for-the-badge)
![License](https://img.shields.io/badge/License-GNU%20GPL%20v2-blue?style=for-the-badge)

[English](README.md) • [Bahasa Indonesia](README_ID.md) • **简体中文**

[核心特性](#核心特性) • [玩法机制](#玩法机制) • [模块化配置](#模块化配置) • [自定义材质引擎](#自定义材质引擎) • [指令与权限](#指令与权限) • [PlaceholderAPI](#placeholderapi) • [构建与开发](#构建与开发)

</div>

---

## 简介

**NusaFishing** 将原版 Minecraft 钓鱼升级为平衡、耐玩且具备完善反作弊防护的 RPG 钓鱼体验。基于 **Java 25** 原生构建，所有配置文件拆分为清晰的模块化 YAML 文件，方便服主高效管理鱼竿、鱼饵、鱼类、特殊钓点、活动与奖励。

---

## 核心特性

- **原生 Java 25 运行时**：直接编译为 Java 25 字节码（`release 25`），无需复杂的多版本 JAR 拆分。
- **模块化配置与自动迁移**：拆分为 `config.yml`、`rods.yml`、`baits.yml`、`fishes.yml`、`locations.yml`、`events.yml` 和 `rewards.yml`，支持从旧版 `fishing.yml` / `config.yml` 自动一次性迁移。
- **鱼竿进阶与最大承重（Max Kg）**：每根鱼竿均拥有独立的 `durability`、`stamina_modifier`、`lure_level`、`max_weight_capacity` 以及实际生效的 **被动特殊能力（Special Ability）**。
- **防白嫖鱼饵系统**：副手或背包中的鱼饵提供上钩加速、稀有度提升、品质/重量加成与目标鱼种加成，并在咬钩时严格校验消耗结果，杜绝免费白嫖鱼饵漏洞。
- **拉杆小游戏与技能成长**：咬钩后触发左键连击小游戏并实时显示进度条，钓鱼等级可降低所需点击次数，同时在打开背包、切栏、换手或丢弃鱼竿时自动中止以防绕过耐久消耗。
- **平衡型 AFK 自动钓鱼（`/nf afk`）**：支持主手与副手鱼竿自动收杆与抛竿，可配置 `luck-nerf` 与 `speed-nerf`，内置移动距离、体力、耐久与防切竿检测。
- **特殊钓点（`locations.yml`）**：按世界与坐标范围划分的专属海域，真实提高 `special_fish` 与 `RARE`–`MYTHIC` 鱼类的上钩权重。
- **神秘事件与事件鱼收购商**：基于生物群系的定时神秘事件，配套专属收购界面（`/nf collector`）、封顶连击加成与平衡的随机奖励。
- **自动化钓鱼锦标赛**：支持定时开启多种模式（`MOST_FISH`、`HEAVIEST_FISH`、`HIGHEST_QUALITY`、`TOTAL_WEIGHT`、`SPECIFIC_SPECIES`），并为离线玩家或经济入账失败的情况提供离线待领奖励队列。
- **动态市场经济（Vault）**：鱼价随重量、品质、稀有度及市场供需饱和度动态波动，每 15 分钟自动恢复价格。
- **丰富的生态兼容**：原生支持 **Vault**、**PlaceholderAPI**、**AuraSkills**，以及 **Nexo**、**Oraxen**、**ItemsAdder** 与 **Vanilla**（`CustomModelDataComponent` 1.21.4+ / 26.2+）。

---

## 运行环境要求

| 组件 | 最低要求 | 推荐配置 |
|---|---|---|
| **Minecraft 服务端** | Paper / Purpur 1.21.4 | Paper / Purpur 1.21.4+ 或 26.2+ |
| **Java 运行时** | Java 25 | OpenJDK / Temurin 25 |
| **经济系统** | 可选 | [Vault](https://www.spigotmc.org/resources/vault.34315/) + 经济插件 |
| **自定义材质** | 原版资源包 | Nexo / Oraxen / ItemsAdder |
| **技能与变量** | 可选 | AuraSkills、PlaceholderAPI |

---

## 安装步骤

1. 前往 [Releases](https://github.com/saryu14-hyc/nusafishing/releases) 下载最新版本的 `nusafishing-<version>.jar`。
2. 将 JAR 文件放入 Paper/Purpur 服务端的 `plugins/` 目录（请确保服务端使用 **Java 25** 启动）。
3. 按需安装可选前置插件（`Vault`、`PlaceholderAPI`、`AuraSkills`、`Nexo`、`Oraxen` 或 `ItemsAdder`）。
4. 启动服务端，插件将在 `plugins/nusafishing/` 下自动生成模块化配置（旧版 `fishing.yml` 将自动迁移）。

---

## 玩法机制

### 1. 鱼竿进阶与特殊能力（`rods.yml`）
当鱼类的 `min_weight` 超过鱼竿的 `max_weight_capacity` 时无法钓起，且捕获重量严格受鱼竿承重上限约束。

| 鱼竿等级 | 默认最大承重 | 饵钓等级 | 实际生效的特殊能力 |
|---|---|---|---|
| `BASIC` | 25 kg | 1 | — |
| `INTERMEDIATE` | 100 kg | 2 | — |
| `ADVANCED` | 500 kg | 3 | 10% 概率使鱼类稀有度 `+1` 级 |
| `EXPERT` | 2,500 kg | 4 | 20% 概率触发 **双倍渔获（Double Catch，`2x`）** |
| `MASTER` | 10,000 kg | 5 | 5% 概率直接从 `LEGENDARY` 鱼池抽取 |
| `MYTHIC` | 50,000 kg | 6 | 10% 概率直接从 `MYTHIC` 鱼池抽取 |

### 2. 鱼饵系统（`baits.yml`）
- 优先使用 **副手** 中的鱼饵，其次遍历主背包。
- 缩短等待时间（额外 `+0` 至 `+5` Lure）、提升品质/重量/稀有度，并对 `valid_fish` 提供高额权重加成。
- 仅在咬钩且成功扣除一次鱼饵耐久后才会生效。

### 3. 拉杆小游戏、体力与技能
- 抛竿与钓起大鱼会消耗体力（鱼竿的 `stamina_modifier` 可降低体力消耗）。
- 钓鱼技能等级提升鱼类品质（`getQualityModifier`）、减少拉杆所需点击次数（`getFishingSuccessChance`）并提高事件鱼概率。
- 小游戏进行期间打开背包、丢弃鱼竿、切换副手或切离鱼竿栏位都会导致鱼脱钩。

### 4. 特殊钓点（`locations.yml`）
- 在配置的世界与半径范围内垂钓时，`special_fish` 权重提升 `3× fish_multiplier`，`RARE`–`MYTHIC` 鱼类权重按 `rare_fish_chance` 显著提高。

### 5. 动态经济与神秘鱼收购商
- `/nf shop` 提供鱼竿/鱼饵购买与鱼类出售（**一键出售全部**按钮位于槽位 `51`，翻页位于槽位 `48`–`50`，余额位于槽位 `53`）。
- `/nf collector` 以 `1.5x` 价格收购事件鱼，带有连击奖励（连击上限 `10`，金币奖励严格按本次成交额比例计算）。

---

## 模块化配置

所有配置文件均位于 `plugins/nusafishing/`：

| 文件 | 用途 |
|---|---|
| `config.yml` | 核心设置（`auraskills`、`afk_fishing`、`tier_colors`、`economy`、`player` 体力、`tournaments`）。 |
| `rods.yml` | 自定义鱼竿配置（`fishing_rods`）。 |
| `baits.yml` | 自定义鱼饵配置（`fishing_baits`）。 |
| `fishes.yml` | 自定义鱼种、重量、品质、基础价格与稀有度（`fishes`）。 |
| `locations.yml` | 特殊钓点区域配置（`special_locations`）。 |
| `events.yml` | 事件周期/群系配置（`events`）与事件鱼列表（`event_fish`）。 |
| `rewards.yml` | 管理员创建特殊钓点时的个人奖励与全服公告设置。 |

> **升级提示**：从旧版 `fishing.yml` 或旧版 `config.yml`（含 `events`/`event_fish`）升级时会自动迁移一次，且不会在重启或重载时强行恢复管理员手动删除的鱼竿/鱼种条目。

---

## 自定义材质引擎

`fishes.yml`、`rods.yml` 与 `events.yml` 中的物品均支持以下材质提供者：

| 材质提供者 | `texture_provider` | `texture_id` 格式 |
|---|---|---|
| **Vanilla** | `vanilla` | 可选 `Material` 名称 + `custom_model_data` |
| **Nexo** | `nexo` | `item_id`（例如 `carbon_rod`） |
| **Oraxen** | `oraxen` | `item_id`（例如 `mythic_rod`） |
| **ItemsAdder** | `itemsadder` | `namespace:item_id`（例如 `nusafishing:poseidon_rod`） |

```yaml
nexo_carbon_rod:
  name: "碳纤维 Nexo 鱼竿"
  description: "轻量化碳纤维材质鱼竿。"
  texture_provider: nexo
  texture_id: "carbon_rod"
  material: FISHING_ROD      # 插件未安装时的回退材质
  custom_model_data: 1010    # 回退 CustomModelData
  durability: 400
  stamina_modifier: 0.45
  tier: ADVANCED
  special_ability: true
  ability_description: "10% 概率获得更高稀有度的鱼"
  price: 35000
  lure_level: 3
  max_weight_capacity: 750.0
```

---

## 指令与权限

主指令与别名：`/nusafishing`、`/nf`、`/fishing`

| 指令 | 说明 | 权限节点 | 默认 |
|---|---|---|---|
| `/nf help` | 查看指令帮助 | — | 所有玩家 |
| `/nf shop` | 打开鱼竿、鱼饵与卖鱼商店界面 | `nusafishing.shop` | `true` |
| `/nf sell [all]` | 出售手持鱼类或背包内全部鱼类 | `nusafishing.sell` | `true` |
| `/nf repair` | 修复手持自定义鱼竿 | `nusafishing.repair` | `true` |
| `/nf afk` | 开启/关闭 AFK 自动钓鱼模式 | `nusafishing.afk` | `true` |
| `/nf collector` | 打开神秘事件鱼收购商界面 | `nusafishing.collector` | `true` |
| `/nf stats [player]` | 查看自己或他人的钓鱼统计 | `nusafishing.stats` / `nusafishing.stats.others` | `true` / `op` |
| `/nf tournament <join\|info\|leaderboard\|schedule>` | 参与或查看钓鱼锦标赛信息 | — | 所有玩家 |
| `/nf tournament <start\|end>` | 手动开启或结束锦标赛 | `nusafishing.admin.tournament` | `op` |
| `/nf rod <id> [数量]` | 获取自定义鱼竿 | `nusafishing.rod` | `op` |
| `/nf bait <id> [数量]` | 获取自定义鱼饵 | `nusafishing.bait` | `op` |
| `/nf location <list\|tp\|create\|delete>` | 管理特殊钓点 | `nusafishing.admin` | `op` |
| `/nf event <start\|stop\|info>` | 管理神秘钓鱼事件 | `nusafishing.admin` | `op` |
| `/nf reload` | 重载全部配置与关联模块 | `nusafishing.admin.reload` | `op` |

---

## PlaceholderAPI

扩展前缀：`nusafishing`

| 变量 | 返回值 |
|---|---|
| `%nusafishing_fish_caught%` | 累计钓鱼总数 |
| `%nusafishing_legendary_caught%` | `LEGENDARY` 鱼类捕获数 |
| `%nusafishing_mythic_caught%` | `MYTHIC` 鱼类捕获数 |
| `%nusafishing_event_fish_caught%` | 事件鱼捕获数 |
| `%nusafishing_fishing_level%` | 钓鱼技能等级 |
| `%nusafishing_fishing_exp%` | 当前钓鱼技能经验 |
| `%nusafishing_stamina%` | 当前体力值（`0.0`） |
| `%nusafishing_max_stamina%` | 最大体力值（`0.0`） |
| `%nusafishing_largest_fish_weight%` | 玩家钓起的最大鱼重量（kg） |
| `%nusafishing_largest_fish_name%` | 玩家钓起的最大鱼名称 |
| `%nusafishing_top_fisher_<rank>%` | 钓鱼总数榜第 `<rank>` 名玩家 |
| `%nusafishing_top_fisher_count_<rank>%` | 钓鱼总数榜第 `<rank>` 名数量 |
| `%nusafishing_top_largest_fish_<rank>%` | 最大鱼记录榜第 `<rank>` 名玩家 |
| `%nusafishing_top_largest_fish_weight_<rank>%` | 最大鱼记录榜第 `<rank>` 名重量（kg） |

---

## 构建与开发

### 环境前提
- **JDK 25**（OpenJDK 25 / Eclipse Temurin 25）
- Gradle Wrapper（`./gradlew`）

### 编译并运行单元测试
```bash
./gradlew test build
```

构建产物输出路径：
```text
build/libs/nusafishing-<version>.jar
```

---

## 开源协议

本项目基于 **GNU General Public License v2.0** 协议开源，详情请参阅 [LICENSE](LICENSE)。
