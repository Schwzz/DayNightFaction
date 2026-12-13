package com.daynight.event;

import com.daynight.DayNightPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ServerEventManager {
    private final DayNightPlugin plugin;
    private final File dataFile;
    private final FileConfiguration dataConfig;
    private EventType activeEvent;
    private long expiresAt;

    public ServerEventManager(DayNightPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "event.yml");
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
        String name = this.dataConfig.getString("event.type");
        if (name == null) return;
        try {
            this.activeEvent = EventType.valueOf(name);
            this.expiresAt = this.dataConfig.getLong("event.expires-at", 0L);
            if (this.expiresAt <= System.currentTimeMillis()) {
                this.activeEvent = null;
                this.expiresAt = 0L;
                this.saveData();
            }
        } catch (IllegalArgumentException ignored) {
            this.activeEvent = null;
            this.expiresAt = 0L;
        }
    }

    public boolean start(EventType event, long durationMillis) {
        if (durationMillis <= 0L) return false;
        try {
            this.expiresAt = Math.addExact(System.currentTimeMillis(), durationMillis);
        } catch (ArithmeticException e) {
            return false;
        }
        this.activeEvent = event;
        this.saveData();
        Bukkit.broadcastMessage(ChatColor.GOLD + "[DNF] " + ChatColor.YELLOW + event.getDisplayName()
                + " has started for " + this.formatDuration(durationMillis) + ".");
        return true;
    }

    public boolean stop() {
        if (this.activeEvent == null) return false;
        this.activeEvent = null;
        this.expiresAt = 0L;
        this.saveData();
        return true;
    }

    public void tick() {
        if (this.activeEvent != null && this.expiresAt <= System.currentTimeMillis()) {
            String displayName = this.activeEvent.getDisplayName();
            this.activeEvent = null;
            this.expiresAt = 0L;
            this.saveData();
            Bukkit.broadcastMessage(ChatColor.GOLD + "[DNF] " + ChatColor.GREEN + displayName + " has ended.");
        }
    }

    public EventType getActiveEvent() {
        return this.activeEvent;
    }

    public boolean isNeutral() {
        return this.activeEvent == EventType.NEUTRAL;
    }

    public int getLightOffset(int shift) {
        if (this.activeEvent == EventType.ETERNAL_NIGHT) return -shift;
        if (this.activeEvent == EventType.SOLAR_SURGE) return shift;
        return 0;
    }

    public long getRemainingMillis() {
        return this.activeEvent == null ? 0L : Math.max(0L, this.expiresAt - System.currentTimeMillis());
    }

    private String formatDuration(long millis) {
        long seconds = Math.max(1L, millis / 1000L);
        if (seconds >= 86400L) return (seconds / 86400L) + "d";
        if (seconds >= 3600L) return (seconds / 3600L) + "h";
        if (seconds >= 60L) return (seconds / 60L) + "m";
        return seconds + "s";
    }

    private void saveData() {
        this.dataConfig.set("event", null);
        if (this.activeEvent != null) {
            this.dataConfig.set("event.type", this.activeEvent.name());
            this.dataConfig.set("event.expires-at", this.expiresAt);
        }
        try {
            this.dataConfig.save(this.dataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public enum EventType {
        ETERNAL_NIGHT("Eternal Night"),
        SOLAR_SURGE("Solar Surge"),
        NEUTRAL("Neutral Cycle");

        private final String displayName;

        EventType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return this.displayName;
        }
    }
}