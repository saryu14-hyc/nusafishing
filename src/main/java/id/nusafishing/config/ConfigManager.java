package id.nusafishing.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import id.nusafishing.NusaFishing;
import id.nusafishing.event.ConfigEventFish;
import id.nusafishing.fishing.model.CustomFish;
import id.nusafishing.fishing.model.FishingBait;
import id.nusafishing.fishing.model.FishingRod;

public class ConfigManager {
    private final NusaFishing plugin;

    private File rodsFile;
    private File baitsFile;
    private File fishesFile;
    private File locationsFile;
    private File eventsFile;

    private FileConfiguration rodsConfig;
    private FileConfiguration baitsConfig;
    private FileConfiguration fishesConfig;
    private FileConfiguration locationsConfig;
    private FileConfiguration eventsConfig;

    private final Map<String, FishingRod> fishingRods = new HashMap<>();
    private final Map<String, FishingBait> fishingBaits = new HashMap<>();
    private final Map<String, CustomFish> customFishes = new HashMap<>();
    private final Map<CustomFish.FishTier, String> fishTierColors = new EnumMap<>(CustomFish.FishTier.class);
    private final Map<FishingRod.RodTier, String> rodTierColors = new EnumMap<>(FishingRod.RodTier.class);

    public ConfigManager(NusaFishing plugin) {
        this.plugin = plugin;

        autoUpdateMainConfig();
        loadTierColors();
        initSplitConfigs();
        loadFishingConfig();
    }

    private void initSplitConfigs() {
        File legacyFishingFile = new File(plugin.getDataFolder(), "fishing.yml");
        FileConfiguration legacyFishing = legacyFishingFile.exists()
                ? YamlConfiguration.loadConfiguration(legacyFishingFile)
                : null;

        rodsFile = new File(plugin.getDataFolder(), "rods.yml");
        baitsFile = new File(plugin.getDataFolder(), "baits.yml");
        fishesFile = new File(plugin.getDataFolder(), "fishes.yml");
        locationsFile = new File(plugin.getDataFolder(), "locations.yml");
        eventsFile = new File(plugin.getDataFolder(), "events.yml");

        rodsConfig = loadOrMigrate(rodsFile, "rods.yml", legacyFishing, "fishing_rods");
        baitsConfig = loadOrMigrate(baitsFile, "baits.yml", legacyFishing, "fishing_baits");
        fishesConfig = loadOrMigrate(fishesFile, "fishes.yml", legacyFishing, "fishes");
        locationsConfig = loadOrMigrate(locationsFile, "locations.yml", legacyFishing, "special_locations");
        eventsConfig = loadOrMigrateEvents(eventsFile, "events.yml");

        // Only auto-sync scalar event settings (do NOT re-inject admin-deleted rods/baits/fishes/locations/event_fish)
        syncScalarSection(eventsConfig, eventsFile, "events.yml", "events");
    }

    private FileConfiguration loadOrMigrate(File targetFile, String resourceName,
                                            FileConfiguration legacySource, String sectionKey) {
        if (!targetFile.exists()) {
            targetFile.getParentFile().mkdirs();
            if (legacySource != null && legacySource.contains(sectionKey)) {
                YamlConfiguration migrated = new YamlConfiguration();
                try {
                    migrated.options().parseComments(true);
                } catch (Throwable ignored) {}
                migrated.set(sectionKey, legacySource.get(sectionKey));
                saveYaml(migrated, targetFile, resourceName);
                plugin.getLogger().info("[ConfigManager] Migrated '" + sectionKey + "' from fishing.yml to " + resourceName);
                return migrated;
            }
            plugin.saveResource(resourceName, false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(targetFile);
        try {
            cfg.options().parseComments(true);
        } catch (Throwable ignored) {}
        return cfg;
    }

    private FileConfiguration loadOrMigrateEvents(File targetFile, String resourceName) {
        if (!targetFile.exists()) {
            targetFile.getParentFile().mkdirs();
            FileConfiguration mainCfg = plugin.getConfig();
            if (mainCfg != null && (mainCfg.contains("events") || mainCfg.contains("event_fish"))) {
                YamlConfiguration migrated = new YamlConfiguration();
                try {
                    migrated.options().parseComments(true);
                } catch (Throwable ignored) {}
                if (mainCfg.contains("events")) {
                    migrated.set("events", mainCfg.get("events"));
                }
                if (mainCfg.contains("event_fish")) {
                    migrated.set("event_fish", mainCfg.get("event_fish"));
                }
                saveYaml(migrated, targetFile, resourceName);
                plugin.getLogger().info("[ConfigManager] Migrated events & event_fish from config.yml to " + resourceName);
                return migrated;
            }
            plugin.saveResource(resourceName, false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(targetFile);
        try {
            cfg.options().parseComments(true);
        } catch (Throwable ignored) {}
        return cfg;
    }

    public void autoUpdateMainConfig() {
        FileConfiguration config = plugin.getConfig();
        if (config == null) return;

        try {
            config.options().parseComments(true);
        } catch (Throwable ignored) {}

        FileConfiguration defaultConfig = loadBundledYaml("config.yml");
        boolean modified = false;

        if (defaultConfig != null) {
            for (String key : defaultConfig.getKeys(true)) {
                if (!config.contains(key)) {
                    config.set(key, defaultConfig.get(key));
                    modified = true;
                }
            }
        }

        String currentVersion = plugin.getDescription().getVersion();
        String configVersion = config.getString("config_version", null);
        if (configVersion == null || !configVersion.equalsIgnoreCase(currentVersion)) {
            config.set("config_version", currentVersion);
            modified = true;
        }

        if (modified) {
            plugin.saveConfig();
            plugin.getLogger().info("[ConfigManager] config.yml berhasil diperbarui ke versi " + currentVersion + "!");
        }
    }

    private void syncScalarSection(FileConfiguration target, File targetFile, String resourceName, String sectionName) {
        if (target == null) return;
        FileConfiguration defaults = loadBundledYaml(resourceName);
        if (defaults == null) return;
        ConfigurationSection defSec = defaults.getConfigurationSection(sectionName);
        if (defSec == null) return;

        boolean modified = false;
        for (String key : defSec.getKeys(false)) {
            String fullKey = sectionName + "." + key;
            if (!target.contains(fullKey)) {
                target.set(fullKey, defSec.get(key));
                modified = true;
            }
        }
        if (modified) {
            saveYaml(target, targetFile, resourceName);
        }
    }

    private FileConfiguration loadBundledYaml(String resourceName) {
        try (InputStream defStream = plugin.getResource(resourceName)) {
            if (defStream != null) {
                return YamlConfiguration.loadConfiguration(new InputStreamReader(defStream, StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public void loadFishingConfig() {
        fishingRods.clear();
        fishingBaits.clear();
        customFishes.clear();

        loadRods();
        loadBaits();
        loadFishes();
    }

    private void loadRods() {
        ConfigurationSection rodsSection = rodsConfig != null ? rodsConfig.getConfigurationSection("fishing_rods") : null;
        if (rodsSection == null) return;

        for (String key : rodsSection.getKeys(false)) {
            String name = rodsSection.getString(key + ".name", key);
            String description = rodsSection.getString(key + ".description", "");
            int customModelData = rodsSection.getInt(key + ".custom_model_data", 0);
            int durability = rodsSection.getInt(key + ".durability", 100);
            double staminaModifier = rodsSection.getDouble(key + ".stamina_modifier", 1.0);

            String tierName = rodsSection.getString(key + ".tier", "BASIC");
            FishingRod.RodTier tier;
            try {
                tier = FishingRod.RodTier.valueOf(tierName != null ? tierName.toUpperCase(Locale.ROOT) : "BASIC");
            } catch (IllegalArgumentException e) {
                tier = FishingRod.RodTier.BASIC;
            }

            boolean hasSpecialAbility = rodsSection.getBoolean(key + ".special_ability", false);
            String abilityDescription = rodsSection.getString(key + ".ability_description", "");

            String materialName = rodsSection.getString(key + ".material", "FISHING_ROD");
            Material material = Material.getMaterial(materialName != null ? materialName.toUpperCase(Locale.ROOT) : "FISHING_ROD");
            if (material == null) material = Material.FISHING_ROD;

            String textureProvider = rodsSection.getString(key + ".texture_provider", "vanilla");
            String textureId = rodsSection.getString(key + ".texture_id", null);

            double price = rodsSection.getDouble(key + ".price", -1);
            int lureLevel = rodsSection.getInt(key + ".lure_level", tier.ordinal() + 1);
            double maxWeightCapacity = rodsSection.getDouble(key + ".max_weight_capacity",
                    switch (tier) {
                        case BASIC -> 25.0;
                        case INTERMEDIATE -> 100.0;
                        case ADVANCED -> 500.0;
                        case EXPERT -> 2500.0;
                        case MASTER -> 10000.0;
                        case MYTHIC -> 50000.0;
                    });

            fishingRods.put(key, new FishingRod(
                    key, name, description, material, customModelData,
                    textureProvider, textureId,
                    durability, staminaModifier, tier,
                    hasSpecialAbility, abilityDescription,
                    price, lureLevel, maxWeightCapacity));
        }
    }

    private void loadBaits() {
        ConfigurationSection baitsSection = baitsConfig != null ? baitsConfig.getConfigurationSection("fishing_baits") : null;
        if (baitsSection == null) return;

        for (String key : baitsSection.getKeys(false)) {
            String name = baitsSection.getString(key + ".name", key);
            String description = baitsSection.getString(key + ".description", "");
            int customModelData = baitsSection.getInt(key + ".custom_model_data", 0);
            String materialName = baitsSection.getString(key + ".material", "COD");
            Material material = Material.getMaterial(materialName != null ? materialName.toUpperCase(Locale.ROOT) : "COD");
            if (material == null) material = Material.COD;

            List<String> validFish = baitsSection.getStringList(key + ".valid_fish");
            double attractionModifier = baitsSection.getDouble(key + ".attraction_modifier", 1.0);
            int tierBoost = baitsSection.getInt(key + ".tier_boost", 0);
            int usesPerItem = baitsSection.getInt(key + ".uses_per_item", 1);
            double price = baitsSection.getDouble(key + ".price", -1);
            double qualityBoost = baitsSection.getDouble(key + ".quality_boost", 1.0);
            double weightBoost = baitsSection.getDouble(key + ".weight_boost", 1.0);

            fishingBaits.put(key, new FishingBait(
                    key, name, description, material,
                    customModelData, validFish, attractionModifier,
                    tierBoost, usesPerItem, price,
                    qualityBoost, weightBoost));
        }
    }

    private void loadFishes() {
        ConfigurationSection fishesSection = fishesConfig != null ? fishesConfig.getConfigurationSection("fishes") : null;
        if (fishesSection == null) return;

        for (String key : fishesSection.getKeys(false)) {
            String name = fishesSection.getString(key + ".name", key);
            String description = fishesSection.getString(key + ".description", "");
            String materialName = fishesSection.getString(key + ".material", "COD");
            Material material = Material.getMaterial(materialName != null ? materialName.toUpperCase(Locale.ROOT) : "COD");
            if (material == null) material = Material.COD;

            int customModelData = fishesSection.getInt(key + ".custom_model_data", 0);
            String textureProvider = fishesSection.getString(key + ".texture_provider", "vanilla");
            String textureId = fishesSection.getString(key + ".texture_id", null);
            double minWeight = fishesSection.getDouble(key + ".min_weight", 0.1);
            double maxWeight = fishesSection.getDouble(key + ".max_weight", 1.0);
            if (minWeight > maxWeight) {
                double tmp = minWeight;
                minWeight = maxWeight;
                maxWeight = tmp;
                plugin.getLogger().warning("Fish '" + key + "' had min_weight > max_weight; swapped values.");
            }
            int minQuality = Math.max(1, fishesSection.getInt(key + ".min_quality", 1));
            int maxQuality = Math.min(100, fishesSection.getInt(key + ".max_quality", 100));
            if (minQuality > maxQuality) {
                int tmp = minQuality;
                minQuality = maxQuality;
                maxQuality = tmp;
                plugin.getLogger().warning("Fish '" + key + "' had min_quality > max_quality; swapped values.");
            }
            double basePrice = fishesSection.getDouble(key + ".base_price", 10.0);

            String tierName = fishesSection.getString(key + ".tier", "COMMON");
            CustomFish.FishTier tier;
            try {
                tier = CustomFish.FishTier.valueOf(tierName != null ? tierName.toUpperCase(Locale.ROOT) : "COMMON");
            } catch (IllegalArgumentException e) {
                tier = CustomFish.FishTier.COMMON;
            }

            customFishes.put(key, new CustomFish(
                    key, name, description, material, customModelData,
                    textureProvider, textureId,
                    minWeight, maxWeight, minQuality, maxQuality,
                    basePrice, tier));
        }
    }

    private void saveYaml(FileConfiguration cfg, File file, String name) {
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save " + name + ": " + e.getMessage());
        }
    }

    public void saveLocationsConfig() {
        if (locationsConfig != null && locationsFile != null) {
            saveYaml(locationsConfig, locationsFile, "locations.yml");
        }
    }

    public void saveConfig() {
        saveLocationsConfig();
    }

    public void reloadConfigs() {
        plugin.reloadConfig();
        autoUpdateMainConfig();
        loadTierColors();

        initSplitConfigs();
        loadFishingConfig();
        ConfigEventFish.loadFromConfig(plugin);

        if (plugin.getRewardsManager() != null) {
            plugin.getRewardsManager().reloadRewardsConfig();
        }

        plugin.getLogger().info("Semua konfigurasi berhasil dimuat ulang!");
    }

    public void loadTierColors() {
        fishTierColors.clear();
        rodTierColors.clear();

        FileConfiguration config = plugin.getConfig();
        ConfigurationSection tierColorsSection = config != null ? config.getConfigurationSection("tier_colors") : null;

        ConfigurationSection fishColors = tierColorsSection != null ? tierColorsSection.getConfigurationSection("fish") : null;
        for (CustomFish.FishTier tier : CustomFish.FishTier.values()) {
            String colorCode = fishColors != null ? fishColors.getString(tier.name()) : null;
            if (colorCode == null && tierColorsSection != null) {
                colorCode = tierColorsSection.getString(tier.name());
            }
            fishTierColors.put(tier, (colorCode != null && !colorCode.isEmpty())
                    ? ChatColor.translateAlternateColorCodes('&', colorCode)
                    : tier.getDefaultColor());
        }

        ConfigurationSection rodColors = tierColorsSection != null ? tierColorsSection.getConfigurationSection("rod") : null;
        for (FishingRod.RodTier tier : FishingRod.RodTier.values()) {
            String colorCode = rodColors != null ? rodColors.getString(tier.name()) : null;
            if (colorCode == null && tierColorsSection != null) {
                colorCode = tierColorsSection.getString(tier.name());
            }
            rodTierColors.put(tier, (colorCode != null && !colorCode.isEmpty())
                    ? ChatColor.translateAlternateColorCodes('&', colorCode)
                    : tier.getDefaultColor());
        }
    }

    public String getFishTierColor(CustomFish.FishTier tier) {
        if (tier == null) return "§7";
        return fishTierColors.getOrDefault(tier, tier.getDefaultColor());
    }

    public String getRodTierColor(FishingRod.RodTier tier) {
        if (tier == null) return "§7";
        return rodTierColors.getOrDefault(tier, tier.getDefaultColor());
    }

    public void reloadFishingConfig() {
        initSplitConfigs();
        loadFishingConfig();
    }

    public FileConfiguration getRodsConfig() { return rodsConfig; }
    public FileConfiguration getBaitsConfig() { return baitsConfig; }
    public FileConfiguration getFishesConfig() { return fishesConfig; }
    public FileConfiguration getLocationsConfig() { return locationsConfig; }
    public FileConfiguration getEventsConfig() { return eventsConfig; }
    public FileConfiguration getFishingConfig() { return locationsConfig; }

    public Map<String, FishingRod> getFishingRods() { return fishingRods; }
    public Map<String, FishingBait> getFishingBaits() { return fishingBaits; }
    public Map<String, CustomFish> getCustomFishes() { return customFishes; }
}
