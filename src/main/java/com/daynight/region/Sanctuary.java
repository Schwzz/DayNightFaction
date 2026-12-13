package com.daynight.region;

import org.bukkit.Location;

public class Sanctuary {
    private final String name;
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final double radius;

    public Sanctuary(String name, String worldName, double x, double y, double z, double radius) {
        this.name = name;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
    }

    public String getName() { return name; }
    public String getWorldName() { return worldName; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public double getRadius() { return radius; }

    public boolean contains(Location location) {
        if (location.getWorld() == null || !this.worldName.equals(location.getWorld().getName())) {
            return false;
        }
        double dx = location.getX() - this.x;
        double dy = location.getY() - this.y;
        double dz = location.getZ() - this.z;
        return dx * dx + dy * dy + dz * dz <= this.radius * this.radius;
    }
}