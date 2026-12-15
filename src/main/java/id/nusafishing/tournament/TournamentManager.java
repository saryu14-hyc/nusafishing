package id.nusafishing.tournament;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import id.nusafishing.NusaFishing;
import id.nusafishing.fishing.model.CustomFish;
import id.nusafishing.tournament.model.Tournament;
import id.nusafishing.tournament.model.TournamentEntry;
import id.nusafishing.tournament.model.TournamentType;
import id.nusafishing.util.TimeUtils;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;

public class TournamentManager implements Listener {
    private final NusaFishing plugin;
    private Tournament activeTournament;
    private final Map<UUID, TournamentEntry> entries = new ConcurrentHashMap<>();
    private final Map<String, Tournament> scheduledTournaments = new HashMap<>();
    private final Map<String, java.time.LocalDate> lastTournamentRunDates = new HashMap<>();
    private final File pendingRewardsFile;
    private final FileConfiguration pendingRewardsConfig;
    private BukkitTask schedulerTask;
    private BukkitTask updateTask;
    private BukkitTask endTask;

    // Waktu minimum antara turnamen (dalam menit)
    private int minTimeBetweenTournaments = 60;
    private boolean autoSchedule = true;
    private long lastTournamentEndTime = 0L;

    public TournamentManager(NusaFishing plugin) {
        this.plugin = plugin;
        this.pendingRewardsFile = new File(plugin.getDataFolder(), "pending_tournament_rewards.yml");
        if (!pendingRewardsFile.exists()) {
            pendingRewardsFile.getParentFile().mkdirs();
            try {
                pendingRewardsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create pending_tournament_rewards.yml: " + e.getMessage());
            }
        }
        this.pendingRewardsConfig = YamlConfiguration.loadConfiguration(pendingRewardsFile);
        loadConfiguration();
        startScheduler();
    }
    
    /**
     * Muat konfigurasi turnamen dari config.yml
     */
    private void loadConfiguration() {
        FileConfiguration config = plugin.getConfig();
        
        // Buat bagian tournament di config jika belum ada
        if (!config.contains("tournaments")) {
            config.createSection("tournaments");
            config.set("tournaments.min_time_between_tournaments", minTimeBetweenTournaments);
            config.set("tournaments.auto_schedule", true);
            
            // Contoh turnamen terjadwal
            ConfigurationSection scheduledSection = config.createSection("tournaments.scheduled");
            
            // Contoh turnamen harian
            ConfigurationSection dailyTournament = scheduledSection.createSection("daily_heaviest");
            dailyTournament.set("name", "Turnamen Ikan Terberat Harian");
            dailyTournament.set("description", "Tangkap ikan terberat untuk memenangkan hadiah!");
            dailyTournament.set("type", "HEAVIEST_FISH");
            dailyTournament.set("duration_minutes", 30);
            dailyTournament.set("hour_of_day", 18); // Jam 6 sore
            dailyTournament.set("minute_of_hour", 0);
            dailyTournament.set("days_of_week", List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"));
            dailyTournament.set("auto_start", true);
            
            // Tambahkan hadiah
            ConfigurationSection rewards = dailyTournament.createSection("rewards");
            rewards.set("first_place.money", 10000);
            rewards.set("first_place.exp", 500);
            rewards.set("first_place.commands", List.of("give %player% diamond 5"));
            rewards.set("second_place.money", 5000);
            rewards.set("second_place.exp", 300);
            rewards.set("third_place.money", 2500);
            rewards.set("third_place.exp", 150);
            
            // Turnamen mingguan
            ConfigurationSection weeklyTournament = scheduledSection.createSection("weekly_most_fish");
            weeklyTournament.set("name", "Turnamen Jumlah Ikan Mingguan");
            weeklyTournament.set("description", "Tangkap sebanyak mungkin ikan untuk memenangkan hadiah besar!");
            weeklyTournament.set("type", "MOST_FISH");
            weeklyTournament.set("duration_minutes", 60);
            weeklyTournament.set("hour_of_day", 20); // Jam 8 malam
            weeklyTournament.set("minute_of_hour", 0);
            weeklyTournament.set("days_of_week", List.of("SATURDAY"));
            weeklyTournament.set("auto_start", true);
            
            // Tambahkan hadiah
            ConfigurationSection weeklyRewards = weeklyTournament.createSection("rewards");
            weeklyRewards.set("first_place.money", 50000);
            weeklyRewards.set("first_place.exp", 2000);
            weeklyRewards.set("first_place.commands", List.of(
                "give %player% diamond 20",
                "give %player% netherite_ingot 2"
            ));
            weeklyRewards.set("second_place.money", 25000);
            weeklyRewards.set("second_place.exp", 1000);
            weeklyRewards.set("third_place.money", 10000);
            weeklyRewards.set("third_place.exp", 500);
            
            plugin.saveConfig();
        }
        
        // Baca konfigurasi
        minTimeBetweenTournaments = Math.max(0, config.getInt("tournaments.min_time_between_tournaments", 60));
        autoSchedule = config.getBoolean("tournaments.auto_schedule", true);
        
        // Muat turnamen terjadwal
        loadScheduledTournaments();
    }
    
    /**
     * Muat turnamen terjadwal dari konfigurasi
     */
    private void loadScheduledTournaments() {
        ConfigurationSection scheduledSection = plugin.getConfig().getConfigurationSection("tournaments.scheduled");
        if (scheduledSection == null) return;
        
        for (String tournamentId : scheduledSection.getKeys(false)) {
            ConfigurationSection tournamentSection = scheduledSection.getConfigurationSection(tournamentId);
            if (tournamentSection == null) continue;
            
            try {
                String name = tournamentSection.getString("name", "Turnamen Memancing");
                String description = tournamentSection.getString("description", "");
                TournamentType type = TournamentType.valueOf(tournamentSection.getString("type", "MOST_FISH"));
                int durationMinutes = tournamentSection.getInt("duration_minutes", 30);
                int hourOfDay = tournamentSection.getInt("hour_of_day", 12);
                int minuteOfHour = tournamentSection.getInt("minute_of_hour", 0);
                List<String> daysOfWeek = tournamentSection.getStringList("days_of_week");
                boolean autoStart = tournamentSection.getBoolean("auto_start", true);
                
                // Buat objek turnamen
                Tournament tournament = new Tournament(tournamentId, name, description, type, durationMinutes);
                tournament.setScheduleTime(hourOfDay, minuteOfHour);
                tournament.setDaysOfWeek(daysOfWeek);
                tournament.setAutoStart(autoStart);

                // Muat spesies target jika jenis turnamen SPECIFIC_SPECIES
                List<String> targetSpecies = tournamentSection.getStringList("target_species");
                if (targetSpecies != null && !targetSpecies.isEmpty()) {
                    tournament.setTargetSpecies(targetSpecies);
                }
                
                // Muat konfigurasi hadiah
                ConfigurationSection rewardsSection = tournamentSection.getConfigurationSection("rewards");
                if (rewardsSection != null) {
                    for (String place : rewardsSection.getKeys(false)) {
                        ConfigurationSection placeSection = rewardsSection.getConfigurationSection(place);
                        if (placeSection != null) {
                            double money = placeSection.getDouble("money", 0);
                            int exp = placeSection.getInt("exp", 0);
                            List<String> commands = placeSection.getStringList("commands");
                            
                            tournament.addReward(place, money, exp, commands);
                        }
                    }
                }
                
                // Tambahkan ke daftar turnamen terjadwal
                scheduledTournaments.put(tournamentId, tournament);
                plugin.getLogger().info("Loaded scheduled tournament: " + name + " (Type: " + type + ")");
                
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load tournament: " + tournamentId + " - " + e.getMessage());
            }
        }
    }
    
    private synchronized void queueOfflineReward(UUID playerId, String playerName, int exp, List<String> commands, double money) {
        String key = playerId.toString();
        int existingExp = pendingRewardsConfig.getInt(key + ".exp", 0);
        pendingRewardsConfig.set(key + ".exp", existingExp + exp);
        pendingRewardsConfig.set(key + ".player_name", playerName);

        double existingMoney = pendingRewardsConfig.getDouble(key + ".money", 0.0);
        if (money > 0) {
            pendingRewardsConfig.set(key + ".money", existingMoney + money);
        }

        List<String> existingCommands = pendingRewardsConfig.getStringList(key + ".commands");
        if (commands != null && !commands.isEmpty()) {
            existingCommands.addAll(commands);
        }
        pendingRewardsConfig.set(key + ".commands", existingCommands);

        try {
            pendingRewardsConfig.save(pendingRewardsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save pending tournament reward: " + e.getMessage());
        }
    }

    @EventHandler
    public synchronized void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;

            String key = player.getUniqueId().toString();
            synchronized (this) {
                if (!pendingRewardsConfig.contains(key)) {
                    return;
                }

                int exp = pendingRewardsConfig.getInt(key + ".exp", 0);
                double money = pendingRewardsConfig.getDouble(key + ".money", 0.0);
                List<String> commands = pendingRewardsConfig.getStringList(key + ".commands");

                boolean moneyPending = money > 0;
                if (moneyPending && plugin.getEconomyManager().isEconomyEnabled()
                        && plugin.getEconomyManager().depositMoney(player, money)) {
                    moneyPending = false;
                }

                if (exp > 0) {
                    plugin.getSkillManager().addFishingExp(player, exp);
                    if (plugin.getAuraSkillsHook() != null) {
                        plugin.getAuraSkillsHook().addXp(player, exp);
                    }
                }

                if (commands != null && !commands.isEmpty()) {
                    for (String cmd : commands) {
                        String finalCmd = cmd.replace("%player%", player.getName());
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCmd);
                    }
                }

                player.sendMessage("§a§l[TURNAMEN] §fKamu menerima hadiah turnamen yang tertunda!");
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

                if (moneyPending) {
                    // Preserve unclaimed money if economy provider was unavailable or deposit failed
                    pendingRewardsConfig.set(key + ".exp", 0);
                    pendingRewardsConfig.set(key + ".commands", java.util.Collections.emptyList());
                } else {
                    pendingRewardsConfig.set(key, null);
                }
                try {
                    pendingRewardsConfig.save(pendingRewardsFile);
                } catch (IOException e) {
                    plugin.getLogger().severe("Could not save pending tournament rewards after claim: " + e.getMessage());
                }
            }
        });
    }

    /**
     * Mulai scheduler untuk mengecek turnamen terjadwal
     */
    private void startScheduler() {
        // Batalkan task yang berjalan jika ada
        if (schedulerTask != null) {
            schedulerTask.cancel();
        }

        // Jalankan scheduler setiap 10 detik (200 ticks) untuk toleransi TPS drift
        schedulerTask = new BukkitRunnable() {
            @Override
            public void run() {
                checkScheduledTournaments();
            }
        }.runTaskTimer(plugin, 200L, 200L);
    }

    /**
     * Cek apakah ada turnamen terjadwal yang harus dimulai
     */
    private void checkScheduledTournaments() {
        if (!autoSchedule || activeTournament != null) return;

        long nowMs = System.currentTimeMillis();
        if (lastTournamentEndTime > 0 && minTimeBetweenTournaments > 0) {
            long minGapMs = minTimeBetweenTournaments * 60L * 1000L;
            if ((nowMs - lastTournamentEndTime) < minGapMs) {
                return;
            }
        }

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDate[] candidateDates = new java.time.LocalDate[] {
                now.toLocalDate(),
                now.toLocalDate().minusDays(1) // Handle 23:56-23:59 schedules checked past midnight
        };

        for (Tournament tournament : scheduledTournaments.values()) {
            if (!tournament.isAutoStart() || tournament.getDaysOfWeek() == null) continue;

            for (java.time.LocalDate date : candidateDates) {
                String dayName = date.getDayOfWeek().toString();
                boolean dayMatches = tournament.getDaysOfWeek().stream()
                        .anyMatch(d -> d.equalsIgnoreCase(dayName));
                if (!dayMatches) continue;

                if (date.equals(lastTournamentRunDates.get(tournament.getId()))) {
                    continue;
                }

                java.time.LocalDateTime scheduledDateTime = date.atTime(tournament.getHourOfDay(), tournament.getMinuteOfHour());
                if (!now.isBefore(scheduledDateTime) && now.isBefore(scheduledDateTime.plusMinutes(5))) {
                    lastTournamentRunDates.put(tournament.getId(), date);
                    startTournament(tournament);
                    return;
                }
            }
        }
    }
    
    /**
     * Mulai turnamen baru
     * @param tournament Turnamen yang akan dimulai
     * @return true jika berhasil dimulai
     */
    public boolean startTournament(Tournament tournament) {
        if (activeTournament != null) {
            return false; // Ada turnamen yang sedang berlangsung
        }
        
        // Set turnamen aktif
        activeTournament = tournament;
        entries.clear();
        
        // Set waktu mulai dan selesai
        activeTournament.setStartTime(System.currentTimeMillis());
        long endTime = activeTournament.getStartTime() + ((long) activeTournament.getDurationMinutes() * 60L * 1000L);
        activeTournament.setEndTime(endTime);
        
        // Umumkan turnamen dimulai
        broadcastTournamentStart();
        
        // Jadwalkan task untuk update leaderboard secara berkala (setiap 2 menit)
        updateTask = new BukkitRunnable() {
            @Override
            public void run() {
                broadcastLeaderboard(false);
            }
        }.runTaskTimer(plugin, 20L * 60L * 2L, 20L * 60L * 2L);
        
        // Jadwalkan task untuk mengakhiri turnamen
        endTask = new BukkitRunnable() {
            @Override
            public void run() {
                endTournament();
            }
        }.runTaskLater(plugin, 20L * 60L * (long) activeTournament.getDurationMinutes());
        
        return true;
    }
    
    /**
     * Akhiri turnamen yang sedang berjalan
     */
    public void endTournament() {
        if (activeTournament == null) return;
        
        // Batalkan task update leaderboard
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        
        // Batalkan task penghentian turnamen
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        
        // Umumkan hasil turnamen
        broadcastLeaderboard(true);
        
        // Berikan hadiah kepada pemenang
        distributeRewards();
        
        // Reset turnamen aktif
        lastTournamentEndTime = System.currentTimeMillis();
        activeTournament = null;
        entries.clear();
    }
    
    /**
     * Batalkan turnamen yang sedang berjalan
     */
    public void cancelTournament() {
        if (activeTournament == null) return;
        
        // Batalkan task update leaderboard
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        
        // Batalkan task penghentian turnamen
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        
        // Umumkan pembatalan turnamen
        Bukkit.broadcastMessage("§c§l[TURNAMEN] §fTurnamen §b" + activeTournament.getName() + " §fdibatalkan!");
        
        // Reset turnamen aktif
        lastTournamentEndTime = System.currentTimeMillis();
        activeTournament = null;
        entries.clear();
    }
    
    /**
     * Cek dan catat ikan yang ditangkap untuk turnamen
     * @param player Pemain yang menangkap ikan
     * @param fish Ikan yang ditangkap
     */
    public void recordCatch(Player player, CustomFish fish) {
        if (activeTournament == null || player == null || fish == null) return;

        // Only register entry if fish actually qualifies for SPECIFIC_SPECIES
        if (activeTournament.getType() == TournamentType.SPECIFIC_SPECIES) {
            if (activeTournament.getTargetSpecies() == null
                    || !activeTournament.getTargetSpecies().contains(fish.getId())) {
                return;
            }
        }

        UUID playerId = player.getUniqueId();
        TournamentEntry entry = entries.computeIfAbsent(playerId, id -> new TournamentEntry(player.getName(), id));

        switch (activeTournament.getType()) {
            case MOST_FISH:
            case SPECIFIC_SPECIES:
                entry.incrementFishCount();
                break;

            case HEAVIEST_FISH:
                if (fish.getWeight() > entry.getHeaviestFishWeight()) {
                    entry.setHeaviestFish(fish);
                }
                break;

            case HIGHEST_QUALITY:
                if (fish.getQuality() > entry.getHighestQualityFishQuality()) {
                    entry.setHighestQualityFish(fish);
                }
                break;

            case TOTAL_WEIGHT:
                entry.addToTotalWeight(fish.getWeight());
                entry.incrementFishCount();
                break;
        }

        sendTournamentEntryMessage(player, fish);
    }

    private boolean hasQualifyingScore(TournamentEntry entry) {
        if (activeTournament == null || entry == null) return false;
        return switch (activeTournament.getType()) {
            case MOST_FISH, SPECIFIC_SPECIES -> entry.getFishCount() > 0;
            case HEAVIEST_FISH -> entry.getHeaviestFishWeight() > 0.0;
            case HIGHEST_QUALITY -> entry.getHighestQualityFishQuality() > 0;
            case TOTAL_WEIGHT -> entry.getTotalWeight() > 0.0;
        };
    }
    
    /**
     * Kirim pesan ke pemain tentang entri turnamen mereka
     * @param player Pemain
     * @param fish Ikan yang ditangkap
     */
    private void sendTournamentEntryMessage(Player player, CustomFish fish) {
        if (activeTournament == null) return;
        
        UUID playerId = player.getUniqueId();
        TournamentEntry entry = entries.get(playerId);
        if (entry == null) return;
        
        String message = "";
        switch (activeTournament.getType()) {
            case MOST_FISH:
                message = "§e§l[TURNAMEN] §fTotal ikan tertangkap: §b" + entry.getFishCount();
                break;
                
            case HEAVIEST_FISH:
                message = "§e§l[TURNAMEN] §fIkan terberat: §b" + 
                        entry.getHeaviestFishName() + " §f(" + 
                        String.format("%.2f", entry.getHeaviestFishWeight()) + " kg)";
                break;
                
            case HIGHEST_QUALITY:
                message = "§e§l[TURNAMEN] §fIkan kualitas tertinggi: §b" + 
                        entry.getHighestQualityFishName() + " §f(Kualitas: §b" + 
                        entry.getHighestQualityFishQuality() + "§f)";
                break;
                
            case TOTAL_WEIGHT:
                message = "§e§l[TURNAMEN] §fTotal berat ikan: §b" + 
                        String.format("%.2f", entry.getTotalWeight()) + " kg §f(Jumlah: §b" + 
                        entry.getFishCount() + "§f)";
                break;
                
            case SPECIFIC_SPECIES:
                if (activeTournament.getTargetSpecies().contains(fish.getId())) {
                    message = "§e§l[TURNAMEN] §fIkan target tertangkap: §b" + 
                            fish.getName() + " §f(Total: §b" + entry.getFishCount() + "§f)";
                } else {
                    // Bukan ikan target, jangan kirim pesan
                    return;
                }
                break;
        }
        
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(message));
    }
    
    /**
     * Distribusikan hadiah ke pemenang turnamen
     */
    private void distributeRewards() {
        if (activeTournament == null || entries.isEmpty()) return;
        
        // Dapatkan leaderboard peserta yang memiliki skor > 0
        List<TournamentEntry> leaderboard = getLeaderboard().stream()
                .filter(this::hasQualifyingScore)
                .toList();
        if (leaderboard.isEmpty()) return;

        // Daftar hadiah dan penerimanya
        StringBuilder rewardSummary = new StringBuilder();
        rewardSummary.append("\n§8§l§m------------------------------§r\n");
        rewardSummary.append("§e§l✦ HADIAH TURNAMEN ✦\n");

        // Berikan hadiah berdasarkan posisi
        int position = 1;
        for (TournamentEntry entry : leaderboard) {
            if (position > 3) break; // Hanya berikan hadiah untuk 3 teratas

            String placeName = switch (position) {
                case 1 -> "first_place";
                case 2 -> "second_place";
                case 3 -> "third_place";
                default -> "other";
            };

            double money = activeTournament.getRewardMoney(placeName);
            int exp = activeTournament.getRewardExp(placeName);
            List<String> commands = activeTournament.getRewardCommands(placeName);

            Player player = Bukkit.getPlayer(entry.getPlayerId());

            double pendingMoney = 0.0;
            if (money > 0) {
                boolean deposited = false;
                if (plugin.getEconomyManager().isEconomyEnabled()) {
                    if (player != null) {
                        deposited = plugin.getEconomyManager().depositMoney(player, money);
                    } else {
                        deposited = plugin.getEconomyManager().depositMoney(Bukkit.getOfflinePlayer(entry.getPlayerId()), money);
                    }
                }
                if (!deposited) {
                    pendingMoney = money;
                }
            }

            rewardSummary.append("§6").append(position).append(". §f").append(entry.getPlayerName())
                    .append(money > 0 ? " §7- §a" + plugin.getEconomyManager().formatMoney(money) : "")
                    .append("\n");

            int pendingExp = 0;
            List<String> pendingCommands = java.util.Collections.emptyList();

            if (player != null) {
                if (exp > 0) {
                    plugin.getSkillManager().addFishingExp(player, exp);
                    if (plugin.getAuraSkillsHook() != null) {
                        plugin.getAuraSkillsHook().addXp(player, exp);
                    }
                }
                if (commands != null && !commands.isEmpty()) {
                    for (String cmd : commands) {
                        String finalCmd = cmd.replace("%player%", entry.getPlayerName());
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCmd);
                    }
                }
            } else {
                pendingExp = exp;
                pendingCommands = commands != null ? commands : java.util.Collections.emptyList();
            }

            // Queue any undelivered rewards (offline player OR failed economy deposit)
            if (pendingExp > 0 || pendingMoney > 0 || !pendingCommands.isEmpty()) {
                queueOfflineReward(entry.getPlayerId(), entry.getPlayerName(), pendingExp, pendingCommands, pendingMoney);
            }

            position++;
        }
        
        rewardSummary.append("§8§l§m------------------------------§r");
        
        // Broadcast reward summary
        Bukkit.broadcastMessage(rewardSummary.toString());
    }
    
    /**
     * Dapatkan leaderboard untuk turnamen yang sedang berjalan
     * @return List peserta yang diurutkan berdasarkan peringkat
     */
    public List<TournamentEntry> getLeaderboard() {
        if (activeTournament == null) return new ArrayList<>();
        
        // Sort entries berdasarkan jenis turnamen
        return entries.values().stream()
                .sorted((e1, e2) -> {
                    switch (activeTournament.getType()) {
                        case MOST_FISH:
                        case SPECIFIC_SPECIES:
                            return Integer.compare(e2.getFishCount(), e1.getFishCount()); // Descending
                            
                        case HEAVIEST_FISH:
                            return Double.compare(e2.getHeaviestFishWeight(), e1.getHeaviestFishWeight()); // Descending
                            
                        case HIGHEST_QUALITY:
                            return Integer.compare(e2.getHighestQualityFishQuality(), e1.getHighestQualityFishQuality()); // Descending
                            
                        case TOTAL_WEIGHT:
                            return Double.compare(e2.getTotalWeight(), e1.getTotalWeight()); // Descending
                            
                        default:
                            return 0;
                    }
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Broadcast pesan tentang dimulainya turnamen
     */
    private void broadcastTournamentStart() {
        if (activeTournament == null) return;
        
        // Title untuk semua pemain
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle(
                    "§e§l✦ TURNAMEN MEMANCING ✦",
                    "§f" + activeTournament.getName(),
                    10, 70, 20);
            
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        }
        
        // Pesan di chat dengan format fancy
        String message = "\n§8§l§m------------------------------§r\n" +
                "§e§l✦ TURNAMEN MEMANCING DIMULAI ✦\n" +
                "§f" + activeTournament.getName() + "\n" +
                "§7" + activeTournament.getDescription() + "\n" +
                "§fMode: §b" + formatTournamentType(activeTournament.getType()) + "\n" +
                "§fDurasi: §b" + activeTournament.getDurationMinutes() + " menit\n" +
                "§fBerakhir: §b" + TimeUtils.formatTime(activeTournament.getDurationMinutes() * 60) + "\n" +
                "§8§l§m------------------------------§r";
        
        Bukkit.broadcastMessage(message);
        
        // Tambahkan pesan klik untuk bergabung (tutorial)
        TextComponent joinMessage = new TextComponent("§a§l[KLIK DI SINI] §funtuk mengatur posisi peringkat Anda!");
        joinMessage.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/nf tournament join"));
        joinMessage.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                new ComponentBuilder("§eBergabung dengan turnamen").create()));
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.spigot().sendMessage(joinMessage);
        }
    }
    
    /**
     * Broadcast leaderboard turnamen
     * @param isFinal Apakah ini adalah leaderboard akhir
     */
    public void sendLeaderboard(org.bukkit.command.CommandSender sender) {
        if (activeTournament == null || sender == null) return;
        String message = formatLeaderboardMessage(false);
        if (message == null) {
            sender.sendMessage("§e§l[TURNAMEN] §fBelum ada peserta yang tercatat.");
            return;
        }
        sender.sendMessage(message);
    }

    private String formatLeaderboardMessage(boolean isFinal) {
        if (activeTournament == null) return null;
        List<TournamentEntry> leaderboard = getLeaderboard();
        if (leaderboard.isEmpty()) return null;

        String headerTitle = isFinal ? "§e§l✦ HASIL AKHIR TURNAMEN ✦" : "§e§l✦ PERINGKAT SEMENTARA ✦";
        StringBuilder message = new StringBuilder();
        message.append("\n§8§l§m------------------------------§r\n")
                .append(headerTitle).append("\n")
                .append("§f").append(activeTournament.getName()).append(" - §b")
                .append(formatTournamentType(activeTournament.getType())).append("\n");

        int position = 1;
        for (TournamentEntry entry : leaderboard) {
            if (position > 10) break;
            String rankPrefix = switch (position) {
                case 1 -> "§e§l1. ";
                case 2 -> "§7§l2. ";
                case 3 -> "§6§l3. ";
                default -> "§f" + position + ". ";
            };

            String entryDetails = switch (activeTournament.getType()) {
                case MOST_FISH, SPECIFIC_SPECIES -> "§b" + entry.getFishCount() + " ikan";
                case HEAVIEST_FISH -> "§b" + String.format("%.2f", entry.getHeaviestFishWeight()) + " kg §7(" + entry.getHeaviestFishName() + ")";
                case HIGHEST_QUALITY -> "§bKualitas " + entry.getHighestQualityFishQuality() + " §7(" + entry.getHighestQualityFishName() + ")";
                case TOTAL_WEIGHT -> "§b" + String.format("%.2f", entry.getTotalWeight()) + " kg §7(" + entry.getFishCount() + " ikan)";
            };

            message.append(rankPrefix).append("§f").append(entry.getPlayerName()).append(" §7- ").append(entryDetails).append("\n");
            position++;
        }

        if (!isFinal) {
            long timeRemaining = Math.max(0, (activeTournament.getEndTime() - System.currentTimeMillis()) / 1000);
            message.append("§fWaktu tersisa: §b").append(TimeUtils.formatTime((int) timeRemaining)).append("\n");
        }
        message.append("§8§l§m------------------------------§r");
        return message.toString();
    }

    public void broadcastLeaderboard(boolean isFinal) {
        if (activeTournament == null) return;
        String message = formatLeaderboardMessage(isFinal);
        if (message == null) {
            if (isFinal) {
                Bukkit.broadcastMessage("§e§l[TURNAMEN SELESAI] §fTidak ada peserta yang berpartisipasi dalam turnamen.");
            }
            return;
        }
        Bukkit.broadcastMessage(message);
        
        // Play sound untuk semua pemain
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), isFinal ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.0f);
        }
    }
    
    /**
     * Format jenis turnamen untuk ditampilkan
     * @param type Jenis turnamen
     * @return Nama tipe yang diformat
     */
    private String formatTournamentType(TournamentType type) {
        switch (type) {
            case MOST_FISH:
                return "Ikan Terbanyak";
            case HEAVIEST_FISH:
                return "Ikan Terberat";
            case HIGHEST_QUALITY:
                return "Kualitas Tertinggi";
            case TOTAL_WEIGHT:
                return "Berat Total Terbanyak";
            case SPECIFIC_SPECIES:
                return "Spesies Tertentu";
            default:
                return type.toString();
        }
    }
    
    /**
     * Metode untuk pemain bergabung ke turnamen (tidak wajib, hanya untuk tracking)
     * @param player Pemain yang bergabung
     * @return true jika berhasil bergabung
     */
    public boolean joinTournament(Player player) {
        if (activeTournament == null) {
            player.sendMessage("§c§l[TURNAMEN] §fTidak ada turnamen yang sedang berlangsung.");
            return false;
        }
        
        UUID playerId = player.getUniqueId();
        if (entries.containsKey(playerId)) {
            player.sendMessage("§c§l[TURNAMEN] §fAnda sudah bergabung dalam turnamen ini.");
            return false;
        }
        
        // Tambahkan pemain ke daftar peserta
        entries.put(playerId, new TournamentEntry(player.getName(), playerId));
        
        // Beri informasi ke pemain
        player.sendMessage("§e§l[TURNAMEN] §fAnda telah bergabung dalam turnamen §b" + 
                activeTournament.getName() + "§f! Mulailah memancing untuk berkompetisi.");
        
        switch (activeTournament.getType()) {
            case MOST_FISH:
                player.sendMessage("§e§l[TURNAMEN] §fMode: §bIkan Terbanyak §f- Tangkap sebanyak mungkin ikan!");
                break;
            case HEAVIEST_FISH:
                player.sendMessage("§e§l[TURNAMEN] §fMode: §bIkan Terberat §f- Tangkap ikan dengan berat terbesar!");
                break;
            case HIGHEST_QUALITY:
                player.sendMessage("§e§l[TURNAMEN] §fMode: §bKualitas Tertinggi §f- Tangkap ikan dengan kualitas terbaik!");
                break;
            case TOTAL_WEIGHT:
                player.sendMessage("§e§l[TURNAMEN] §fMode: §bBerat Total §f- Tangkap ikan dengan total berat terbanyak!");
                break;
            case SPECIFIC_SPECIES:
                player.sendMessage("§e§l[TURNAMEN] §fMode: §bSpesies Tertentu §f- Tangkap ikan dari jenis tertentu!");
                break;
        }
        
        return true;
    }
    
    /**
     * Cek apakah ada turnamen yang sedang berlangsung
     * @return true jika ada turnamen aktif
     */
    public boolean isTournamentActive() {
        return activeTournament != null;
    }
    
    /**
     * Dapatkan turnamen yang sedang berlangsung
     * @return Tournament yang aktif, atau null jika tidak ada
     */
    public Tournament getActiveTournament() {
        return activeTournament;
    }
    
    /**
     * Dapatkan daftar semua turnamen terjadwal
     * @return Map dari ID turnamen ke objek Tournament
     */
    public Map<String, Tournament> getScheduledTournaments() {
        return new HashMap<>(scheduledTournaments);
    }
    
    /**
     * Lakukan cleanup saat plugin dinonaktifkan
     */
    public void shutdown() {
        if (schedulerTask != null) {
            schedulerTask.cancel();
            schedulerTask = null;
        }
        
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        
        // Simpan turnamen yang aktif ke file temporary jika perlu
        if (activeTournament != null) {
            endTournament();
        }
    }
}