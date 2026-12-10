package ru.hellycore;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Objects;

public final class TerritoryStatus {
    private final JavaPlugin plugin;
    private final Method regionAt;

    public TerritoryStatus(JavaPlugin plugin) {
        this.plugin = plugin;
        Method method = null;
        try {
            method = plugin.getClass().getDeclaredMethod("regionAt", Location.class);
            method.setAccessible(true);
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().severe("Territory status cannot access region system: " + ex.getMessage());
        }
        this.regionAt = method;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                Status status = resolve(player);
                player.sendActionBar(Component.text(status.text, status.color));
            }
        }, 1L, 10L);
    }

    private Status resolve(Player player) {
        Location location = player.getLocation();
        if (inZone(location, "spawn")) return new Status("✦ Зона спавна", NamedTextColor.GREEN);
        if (inZone(location, "arena")) return new Status("Зона испытаний", NamedTextColor.GOLD);

        if (regionAt != null) {
            try {
                Object region = regionAt.invoke(plugin, location);
                if (region == null) return new Status("Свободная территория", NamedTextColor.GRAY);
                Method ownerMethod = region.getClass().getDeclaredMethod("owner");
                ownerMethod.setAccessible(true);
                Object owner = ownerMethod.invoke(region);
                if (Objects.equals(owner, player.getUniqueId()))
                    return new Status("Ваша территория", NamedTextColor.GREEN);
                return new Status("Занятая территория", NamedTextColor.YELLOW);
            } catch (ReflectiveOperationException ex) {
                plugin.getLogger().fine("Territory status lookup failed: " + ex.getMessage());
            }
        }
        return new Status("Свободная территория", NamedTextColor.GRAY);
    }

    private boolean inZone(Location location, String name) {
        String path = "zones." + name + ".";
        if (location.getWorld() == null || !plugin.getConfig().contains(path + "world")) return false;
        if (!location.getWorld().getName().equals(plugin.getConfig().getString(path + "world"))) return false;
        return between(location.getBlockX(), plugin.getConfig().getInt(path + "x1"), plugin.getConfig().getInt(path + "x2"))
            && between(location.getBlockY(), plugin.getConfig().getInt(path + "y1"), plugin.getConfig().getInt(path + "y2"))
            && between(location.getBlockZ(), plugin.getConfig().getInt(path + "z1"), plugin.getConfig().getInt(path + "z2"));
    }

    private boolean between(int value, int a, int b) {
        return value >= Math.min(a, b) && value <= Math.max(a, b);
    }

    private record Status(String text, NamedTextColor color) {}
}