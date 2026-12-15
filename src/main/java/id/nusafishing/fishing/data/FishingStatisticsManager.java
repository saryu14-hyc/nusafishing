package id.nusafishing.fishing.data;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import id.nusafishing.NusaFishing;
import id.nusafishing.fishing.model.CustomFish;

public class FishingStatisticsManager {
    private final NusaFishing plugin;
    private final File statsFile;
    private FileConfiguration statsConfig;
    private org.bukkit.scheduler.BukkitTask autosaveTask;
    
    // Cache untuk statistik
    private final Map<UUID, Integer> fishCaughtCache = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> legendaryFishCache = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> mythicFishCache = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> eventFishCache = new ConcurrentHashMap<>();
    private final Map<UUID, Double> largestFishWeightCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> largestFishNameCache = new ConcurrentHashMap<>();
    
    // Data tersortir untuk leaderboard (volatile snapshots for thread-safe reads)
    private volatile Map<UUID, Integer> sortedFishCaught = Collections.emptyMap();
    private volatile Map<UUID, Double> sortedLargestFish = Collections.emptyMap();
    private volatile long lastLeaderboardUpdate = 0;
    private static final long LEADERBOARD_UPDATE_INTERVAL = 5 * 60 * 1000; // 5 menit
    
    public FishingStatisticsManager(NusaFishing plugin) {
        this.plugin = plugin;
        this.statsFile = new File(plugin.getDataFolder(), "fishing_stats.yml");
        
        // Buat file jika belum ada
        if (!statsFile.exists()) {
            statsFile.getParentFile().mkdirs();
            try {
                statsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Tidak bisa membuat fishing_stats.yml: " + e.getMessage());
            }
        }
        
        // Load konfigurasi
        this.statsConfig = YamlConfiguration.loadConfiguration(statsFile);
        
        // Load data ke cache
        loadCaches();

        // Autosave periodik setiap 5 menit
        this.autosaveTask = plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            saveAllStats();
        }, 20 * 60 * 5, 20 * 60 * 5);
    }
    
    private void loadCaches() {
        // Load data dari config ke cache
        for (String uuidString : statsConfig.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                
                fishCaughtCache.put(uuid, statsConfig.getInt(uuidString + ".fish_caught", 0));
                legendaryFishCache.put(uuid, statsConfig.getInt(uuidString + ".legendary_fish", 0));
                mythicFishCache.put(uuid, statsConfig.getInt(uuidString + ".mythic_fish", 0));
                eventFishCache.put(uuid, statsConfig.getInt(uuidString + ".event_fish", 0));
                largestFishWeightCache.put(uuid, statsConfig.getDouble(uuidString + ".largest_fish_weight", 0.0));
                largestFishNameCache.put(uuid, statsConfig.getString(uuidString + ".largest_fish_name", "Tidak Ada"));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("UUID tidak valid di fishing_stats.yml: " + uuidString);
            }
        }
        
        // Sortir leaderboard pertama kali
        updateLeaderboards();
    }
    
    /**
     * Update leaderboard jika data sudah kadaluarsa
     */
    private synchronized void updateLeaderboards() {
        long now = System.currentTimeMillis();
        
        if (now - lastLeaderboardUpdate > LEADERBOARD_UPDATE_INTERVAL) {
            sortedFishCaught = Collections.unmodifiableMap(fishCaughtCache.entrySet().stream()
                    .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            Map.Entry::getValue,
                            (e1, e2) -> e1,
                            LinkedHashMap::new
                    )));
            
            sortedLargestFish = Collections.unmodifiableMap(largestFishWeightCache.entrySet().stream()
                    .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed())
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            Map.Entry::getValue,
                            (e1, e2) -> e1,
                            LinkedHashMap::new
                    )));
            
            lastLeaderboardUpdate = now;
        }
    }

    /**
     * Catat ikan yang tertangkap oleh pemain
     * @param playerId UUID pemain
     * @param fish Ikan yang tertangkap
     */
    public synchronized void recordFishCaught(UUID playerId, CustomFish fish) {
        if (playerId == null || fish == null) return;
        fishCaughtCache.put(playerId, fishCaughtCache.getOrDefault(playerId, 0) + 1);

        if (fish.getActualTier() == CustomFish.FishTier.MYTHIC) {
            mythicFishCache.put(playerId, mythicFishCache.getOrDefault(playerId, 0) + 1);
        } else if (fish.getActualTier() == CustomFish.FishTier.LEGENDARY) {
            legendaryFishCache.put(playerId, legendaryFishCache.getOrDefault(playerId, 0) + 1);
        }

        if (fish.getId() != null && fish.getId().startsWith("event_")) {
            eventFishCache.put(playerId, eventFishCache.getOrDefault(playerId, 0) + 1);
        }

        double fishWeight = fish.getWeight();
        double currentLargest = largestFishWeightCache.getOrDefault(playerId, 0.0);
        if (fishWeight > currentLargest) {
            largestFishWeightCache.put(playerId, fishWeight);
            largestFishNameCache.put(playerId, fish.getName());
        }
    }
    
    /**
     * Simpan statistik pemain ke file konfigurasi
     * @param playerId UUID pemain
     */
    private synchronized void savePlayerStats(UUID playerId) {
        String path = playerId.toString();
        
        statsConfig.set(path + ".fish_caught", fishCaughtCache.getOrDefault(playerId, 0));
        statsConfig.set(path + ".legendary_fish", legendaryFishCache.getOrDefault(playerId, 0));
        statsConfig.set(path + ".mythic_fish", mythicFishCache.getOrDefault(playerId, 0));
        statsConfig.set(path + ".event_fish", eventFishCache.getOrDefault(playerId, 0));
        statsConfig.set(path + ".largest_fish_weight", largestFishWeightCache.getOrDefault(playerId, 0.0));
        statsConfig.set(path + ".largest_fish_name", largestFishNameCache.getOrDefault(playerId, "Tidak Ada"));
        
        try {
            statsConfig.save(statsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Tidak bisa menyimpan fishing_stats.yml: " + e.getMessage());
        }
    }
    
    public void shutdown() {
        if (autosaveTask != null) {
            autosaveTask.cancel();
            autosaveTask = null;
        }
        // Save synchronously on shutdown
        saveAllStatsDirect();
    }

    /**
     * Simpan semua statistik pemain sekaligus dengan snapshot atomic thread-safe.
     */
    public synchronized void saveAllStats() {
        saveAllStatsDirect();
    }

    private synchronized void saveAllStatsDirect() {
        YamlConfiguration configToSave = new YamlConfiguration();
        Map<UUID, Integer> fishCaughtSnapshot = new HashMap<>(fishCaughtCache);
        Map<UUID, Integer> legendarySnapshot = new HashMap<>(legendaryFishCache);
        Map<UUID, Integer> mythicSnapshot = new HashMap<>(mythicFishCache);
        Map<UUID, Integer> eventSnapshot = new HashMap<>(eventFishCache);
        Map<UUID, Double> weightSnapshot = new HashMap<>(largestFishWeightCache);
        Map<UUID, String> nameSnapshot = new HashMap<>(largestFishNameCache);

        for (UUID playerId : fishCaughtSnapshot.keySet()) {
            String path = playerId.toString();
            configToSave.set(path + ".fish_caught", fishCaughtSnapshot.getOrDefault(playerId, 0));
            configToSave.set(path + ".legendary_fish", legendarySnapshot.getOrDefault(playerId, 0));
            configToSave.set(path + ".mythic_fish", mythicSnapshot.getOrDefault(playerId, 0));
            configToSave.set(path + ".event_fish", eventSnapshot.getOrDefault(playerId, 0));
            configToSave.set(path + ".largest_fish_weight", weightSnapshot.getOrDefault(playerId, 0.0));
            configToSave.set(path + ".largest_fish_name", nameSnapshot.getOrDefault(playerId, "Tidak Ada"));
        }
        try {
            configToSave.save(statsFile);
            this.statsConfig = configToSave;
        } catch (IOException e) {
            plugin.getLogger().severe("Tidak bisa menyimpan fishing_stats.yml: " + e.getMessage());
        }
    }
    
    // Getter untuk placeholder
    
    public int getTotalFishCaught(UUID playerId) {
        return fishCaughtCache.getOrDefault(playerId, 0);
    }
    
    public int getLegendaryFishCaught(UUID playerId) {
        return legendaryFishCache.getOrDefault(playerId, 0);
    }

    public int getMythicFishCaught(UUID playerId) {
        return mythicFishCache.getOrDefault(playerId, 0);
    }
    
    public int getEventFishCaught(UUID playerId) {
        return eventFishCache.getOrDefault(playerId, 0);
    }
    
    public double getLargestFishWeight(UUID playerId) {
        return largestFishWeightCache.getOrDefault(playerId, 0.0);
    }
    
    public String getLargestFishName(UUID playerId) {
        return largestFishNameCache.getOrDefault(playerId, "Tidak Ada");
    }
    
    // Method untuk leaderboard
    
    public Map.Entry<UUID, Integer> getTopFisher(int rank) {
        updateLeaderboards();
        
        // Konversi ke list untuk akses indeks
        List<Map.Entry<UUID, Integer>> entries = new ArrayList<>(sortedFishCaught.entrySet());
        
        if (rank > 0 && rank <= entries.size()) {
            return entries.get(rank - 1);
        }
        
        return null;
    }
    
    public Map.Entry<UUID, Double> getTopLargestFish(int rank) {
        updateLeaderboards();
        
        // Konversi ke list untuk akses indeks
        List<Map.Entry<UUID, Double>> entries = new ArrayList<>(sortedLargestFish.entrySet());
        
        if (rank > 0 && rank <= entries.size()) {
            return entries.get(rank - 1);
        }
        
        return null;
    }
}