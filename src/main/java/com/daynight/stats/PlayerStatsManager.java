package com.daynight.stats;

import com.daynight.DayNightPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PlayerStatsManager {
    private final File dataFile;
    private final FileConfiguration dataConfig;
    private final Map<UUID, PlayerStats> stats = new HashMap<>();
    private boolean dirty;
    private int secondsSinceSave;

    public PlayerStatsManager(DayNightPlugin plugin) {
        this.dataFile = new File(plugin.getDataFolder(), "player-stats.yml");
        if (!this.dataFile.exists()) {
            this.dataFile.getParentFile().mkdirs();
            try {
                this.dataFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        this.dataConfig = YamlConfiguration.loadConfiguration(this.dataFile);
        this.loadData();
    }

    private void loadData() {
        ConfigurationSection section = this.dataConfig.getConfigurationSection("players");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String path = "players." + key;
                PlayerStats playerStats = new PlayerStats();
                playerStats.setSafeSeconds(this.dataConfig.getLong(path + ".safe-seconds"));
                playerStats.setDangerSeconds(this.dataConfig.getLong(path + ".danger-seconds"));
                playerStats.setEscapes(this.dataConfig.getLong(path + ".escapes"));
                playerStats.setBestDangerStreak(this.dataConfig.getLong(path + ".best-danger-streak"));
                this.stats.put(uuid, playerStats);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public PlayerStats getStats(UUID uuid) {
        return this.stats.computeIfAbsent(uuid, ignored -> new PlayerStats());
    }

    public void recordSafeSecond(UUID uuid) {
        PlayerStats playerStats = this.getStats(uuid);
        playerStats.setSafeSeconds(playerStats.getSafeSeconds() + 1L);
        this.dirty = true;
    }

    public void recordDangerSecond(UUID uuid) {
        PlayerStats playerStats = this.getStats(uuid);
        playerStats.setDangerSeconds(playerStats.getDangerSeconds() + 1L);
        playerStats.setCurrentDangerStreak(playerStats.getCurrentDangerStreak() + 1L);
        playerStats.setBestDangerStreak(Math.max(playerStats.getBestDangerStreak(), playerStats.getCurrentDangerStreak()));
        this.dirty = true;
    }

    public void recordEscape(UUID uuid) {
        PlayerStats playerStats = this.getStats(uuid);
        if (playerStats.getCurrentDangerStreak() > 0L) {
            playerStats.setEscapes(playerStats.getEscapes() + 1L);
            playerStats.setCurrentDangerStreak(0L);
            this.dirty = true;
        }
    }

    public List<Map.Entry<UUID, PlayerStats>> getLeaderboard(String category, int limit) {
        List<Map.Entry<UUID, PlayerStats>> entries = new ArrayList<>(this.stats.entrySet());
        entries.sort(Comparator.comparingLong((Map.Entry<UUID, PlayerStats> entry)
                -> this.valueFor(entry.getValue(), category)).reversed());
        List<Map.Entry<UUID, PlayerStats>> result = new ArrayList<>();
        for (Map.Entry<UUID, PlayerStats> entry : entries) {
            if (this.valueFor(entry.getValue(), category) > 0L) result.add(entry);
            if (result.size() >= limit) break;
        }
        return result;
    }

    public long valueFor(PlayerStats playerStats, String category) {
        switch (category.toLowerCase()) {
            case "safe": return playerStats.getSafeSeconds();
            case "danger": return playerStats.getDangerSeconds();
            case "escapes": return playerStats.getEscapes();
            default: return playerStats.getBestDangerStreak();
        }
    }

    public void tick() {
        if (this.dirty && ++this.secondsSinceSave >= 60) this.saveData();
    }

    public void saveData() {
        this.dataConfig.set("players", null);
        this.stats.forEach((uuid, playerStats) -> {
            String path = "players." + uuid;
            this.dataConfig.set(path + ".safe-seconds", playerStats.getSafeSeconds());
            this.dataConfig.set(path + ".danger-seconds", playerStats.getDangerSeconds());
            this.dataConfig.set(path + ".escapes", playerStats.getEscapes());
            this.dataConfig.set(path + ".best-danger-streak", playerStats.getBestDangerStreak());
        });
        try {
            this.dataConfig.save(this.dataFile);
            this.dirty = false;
            this.secondsSinceSave = 0;
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}