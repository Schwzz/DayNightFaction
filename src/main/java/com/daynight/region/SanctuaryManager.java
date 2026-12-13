package com.daynight.region;

import com.daynight.DayNightPlugin;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class SanctuaryManager {
    private final File dataFile;
    private final FileConfiguration dataConfig;
    private final Map<String, Sanctuary> sanctuaries = new LinkedHashMap<>();

    public SanctuaryManager(DayNightPlugin plugin) {
        this.dataFile = new File(plugin.getDataFolder(), "sanctuaries.yml");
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
        ConfigurationSection section = this.dataConfig.getConfigurationSection("sanctuaries");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            String path = "sanctuaries." + key;
            String world = this.dataConfig.getString(path + ".world");
            double radius = this.dataConfig.getDouble(path + ".radius", 0.0);
            if (world == null || radius <= 0.0) continue;
            this.sanctuaries.put(key.toLowerCase(Locale.ROOT), new Sanctuary(
                    this.dataConfig.getString(path + ".name", key), world,
                    this.dataConfig.getDouble(path + ".x"), this.dataConfig.getDouble(path + ".y"),
                    this.dataConfig.getDouble(path + ".z"), radius));
        }
    }

    public boolean create(String name, Location center, double radius) {
        String key = name.toLowerCase(Locale.ROOT);
        if (this.sanctuaries.containsKey(key) || center.getWorld() == null || radius <= 0.0) return false;
        this.sanctuaries.put(key, new Sanctuary(name, center.getWorld().getName(), center.getX(),
                center.getY(), center.getZ(), radius));
        this.saveData();
        return true;
    }

    public boolean remove(String name) {
        Sanctuary removed = this.sanctuaries.remove(name.toLowerCase(Locale.ROOT));
        if (removed == null) return false;
        this.saveData();
        return true;
    }

    public Sanctuary findAt(Location location) {
        for (Sanctuary sanctuary : this.sanctuaries.values()) {
            if (sanctuary.contains(location)) return sanctuary;
        }
        return null;
    }

    public boolean isInSanctuary(Location location) {
        return this.findAt(location) != null;
    }

    public Collection<Sanctuary> getSanctuaries() {
        return this.sanctuaries.values();
    }

    private void saveData() {
        this.dataConfig.set("sanctuaries", null);
        this.sanctuaries.forEach((key, sanctuary) -> {
            String path = "sanctuaries." + key;
            this.dataConfig.set(path + ".name", sanctuary.getName());
            this.dataConfig.set(path + ".world", sanctuary.getWorldName());
            this.dataConfig.set(path + ".x", sanctuary.getX());
            this.dataConfig.set(path + ".y", sanctuary.getY());
            this.dataConfig.set(path + ".z", sanctuary.getZ());
            this.dataConfig.set(path + ".radius", sanctuary.getRadius());
        });
        try {
            this.dataConfig.save(this.dataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}