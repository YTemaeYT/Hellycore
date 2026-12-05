package ru.hellycore.territories;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class HellyTerritories extends JavaPlugin implements Listener {
    private final Map<String, Claim> claims = new HashMap<>();
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();
    private File dataFile;
    private YamlConfiguration data;

    private record Claim(UUID owner, String ownerName, Set<UUID> trusted) {}

    @Override public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "claims.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        loadClaims();
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("land")).setExecutor(this);
        Objects.requireNonNull(getCommand("zone")).setExecutor(this);
        getLogger().info("HellyTerritories enabled: " + claims.size() + " claims loaded.");
    }

    @Override public void onDisable() { saveClaims(); }

    private String chunkKey(Location l) {
        return l.getWorld().getName() + ":" + l.getChunk().getX() + ":" + l.getChunk().getZ();
    }

    private void loadClaims() {
        ConfigurationSection section = data.getConfigurationSection("claims");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            String base = "claims." + key + ".";
            String ownerText = data.getString(base + "owner");
            if (ownerText == null) continue;
            try {
                UUID owner = UUID.fromString(ownerText);
                Set<UUID> trusted = new HashSet<>();
                for (String id : data.getStringList(base + "trusted")) {
                    try { trusted.add(UUID.fromString(id)); } catch (IllegalArgumentException ignored) {}
                }
                claims.put(key, new Claim(owner, data.getString(base + "owner-name", "Unknown"), trusted));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private void saveClaims() {
        data.set("claims", null);
        for (var entry : claims.entrySet()) {
            String base = "claims." + entry.getKey() + ".";
            Claim c = entry.getValue();
            data.set(base + "owner", c.owner().toString());
            data.set(base + "owner-name", c.ownerName());
            data.set(base + "trusted", c.trusted().stream().map(UUID::toString).toList());
        }
        try { data.save(dataFile); } catch (IOException ex) { getLogger().severe("Could not save claims: " + ex.getMessage()); }
    }

    private boolean inZone(Location l, String name) {
        String path = "zones." + name + ".";
        if (!getConfig().contains(path + "world")) return false;
        if (!Objects.equals(l.getWorld().getName(), getConfig().getString(path + "world"))) return false;
        int x1 = getConfig().getInt(path + "x1"), x2 = getConfig().getInt(path + "x2");
        int y1 = getConfig().getInt(path + "y1"), y2 = getConfig().getInt(path + "y2");
        int z1 = getConfig().getInt(path + "z1"), z2 = getConfig().getInt(path + "z2");
        return between(l.getBlockX(), x1, x2) && between(l.getBlockY(), y1, y2) && between(l.getBlockZ(), z1, z2);
    }

    private boolean between(int v, int a, int b) { return v >= Math.min(a,b) && v <= Math.max(a,b); }
    private boolean isSafeZone(Location l) { return inZone(l, "spawn"); }
    private boolean isArena(Location l) { return inZone(l, "arena"); }

    private boolean canBuild(Player p, Location l) {
        if (p.hasPermission("hellyterritories.admin") || p.hasPermission("hellyterritories.claims.bypass")) return true;
        if (isSafeZone(l)) return false;
        Claim c = claims.get(chunkKey(l));
        return c == null || c.owner().equals(p.getUniqueId()) || c.trusted().contains(p.getUniqueId());
    }

    @EventHandler public void onBreak(BlockBreakEvent e) {
        if (!canBuild(e.getPlayer(), e.getBlock().getLocation())) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("Здесь нельзя ломать блоки", NamedTextColor.RED));
        }
    }

    @EventHandler public void onPlace(BlockPlaceEvent e) {
        if (!canBuild(e.getPlayer(), e.getBlock().getLocation())) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("Здесь нельзя строить", NamedTextColor.RED));
        }
    }

    @EventHandler public void onInteract(PlayerInteractEvent e) {
        if (e.getClickedBlock() == null) return;
        if (!canBuild(e.getPlayer(), e.getClickedBlock().getLocation())) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("Чужая или защищённая территория", NamedTextColor.RED));
        }
    }

    @EventHandler public void onDamage(EntityDamageByEntityEvent e) {
        Player attacker = e.getDamager() instanceof Player p ? p : null;
        Player victim = e.getEntity() instanceof Player p ? p : null;
        if (attacker == null || victim == null) return;
        if (isSafeZone(attacker.getLocation()) || isSafeZone(victim.getLocation())) {
            e.setCancelled(true);
            attacker.sendActionBar(Component.text("На спавне PvP выключено", NamedTextColor.RED));
            return;
        }
        boolean arena = isArena(attacker.getLocation()) && isArena(victim.getLocation());
        if (!arena && getConfig().getBoolean("pvp-only-in-arena", false)) {
            e.setCancelled(true);
            attacker.sendActionBar(Component.text("PvP разрешено только на арене", NamedTextColor.RED));
        }
    }

    @EventHandler public void onMove(PlayerMoveEvent e) {
        if (e.getTo() == null || (e.getFrom().getBlockX() == e.getTo().getBlockX()
                && e.getFrom().getBlockY() == e.getTo().getBlockY()
                && e.getFrom().getBlockZ() == e.getTo().getBlockZ())) return;
        Player p = e.getPlayer();
        Location l = e.getTo();
        String status;
        NamedTextColor color;
        if (isSafeZone(l)) { status = "✦ Безопасная зона спавна"; color = NamedTextColor.GREEN; }
        else if (isArena(l)) { status = "⚔ PvP-арена"; color = NamedTextColor.RED; }
        else {
            Claim c = claims.get(chunkKey(l));
            if (c == null) { status = "Свободная территория"; color = NamedTextColor.GRAY; }
            else if (c.owner().equals(p.getUniqueId()) || c.trusted().contains(p.getUniqueId())) {
                status = "Ваша территория"; color = NamedTextColor.GREEN;
            } else { status = "Территория игрока: " + c.ownerName(); color = NamedTextColor.YELLOW; }
        }
        p.sendActionBar(Component.text(status, color));
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("zone")) return zoneCommand(sender, args);
        if (!(sender instanceof Player p)) { sender.sendMessage("Команда доступна игроку."); return true; }
        if (args.length == 0) { p.sendMessage("§e/land claim, abandon, trust <ник>, untrust <ник>, info"); return true; }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "claim" -> {
                if (isSafeZone(p.getLocation()) || isArena(p.getLocation())) { p.sendMessage("§cНельзя приватить специальные зоны."); return true; }
                String key = chunkKey(p.getLocation());
                Claim old = claims.get(key);
                if (old != null) { p.sendMessage(old.owner().equals(p.getUniqueId()) ? "§eЭтот чанк уже ваш." : "§cЭта территория занята."); return true; }
                int limit = getConfig().getInt("claims.default-limit", 3);
                for (String perm : getConfig().getConfigurationSection("claims.limits").getKeys(false)) {
                    if (p.hasPermission("hellyterritories.limit." + perm)) limit = Math.max(limit, getConfig().getInt("claims.limits." + perm));
                }
                long owned = claims.values().stream().filter(c -> c.owner().equals(p.getUniqueId())).count();
                if (owned >= limit && !p.hasPermission("hellyterritories.admin")) { p.sendMessage("§cЛимит приватов: " + limit); return true; }
                claims.put(key, new Claim(p.getUniqueId(), p.getName(), new HashSet<>()));
                saveClaims(); p.sendMessage("§aЧанк успешно заприватен.");
            }
            case "abandon" -> {
                String key = chunkKey(p.getLocation()); Claim c = claims.get(key);
                if (c == null || !c.owner().equals(p.getUniqueId())) { p.sendMessage("§cЭто не ваш приват."); return true; }
                claims.remove(key); saveClaims(); p.sendMessage("§aПриват удалён.");
            }
            case "trust", "untrust" -> {
                if (args.length < 2) { p.sendMessage("§cУкажите ник игрока."); return true; }
                Claim c = claims.get(chunkKey(p.getLocation()));
                if (c == null || !c.owner().equals(p.getUniqueId())) { p.sendMessage("§cВы не владелец этого привата."); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { p.sendMessage("§cИгрок должен быть онлайн."); return true; }
                Set<UUID> trusted = new HashSet<>(c.trusted());
                if (args[0].equalsIgnoreCase("trust")) trusted.add(target.getUniqueId()); else trusted.remove(target.getUniqueId());
                claims.put(chunkKey(p.getLocation()), new Claim(c.owner(), c.ownerName(), trusted));
                saveClaims(); p.sendMessage("§aСписок доступа обновлён.");
            }
            case "info" -> {
                Claim c = claims.get(chunkKey(p.getLocation()));
                p.sendMessage(c == null ? "§7Свободная территория." : "§eВладелец: §f" + c.ownerName());
            }
            default -> p.sendMessage("§e/land claim, abandon, trust <ник>, untrust <ник>, info");
        }
        return true;
    }

    private boolean zoneCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Команда доступна игроку."); return true; }
        if (!p.hasPermission("hellyterritories.admin")) { p.sendMessage("§cНедостаточно прав."); return true; }
        if (args.length == 1 && (args[0].equalsIgnoreCase("pos1") || args[0].equalsIgnoreCase("pos2"))) {
            (args[0].equalsIgnoreCase("pos1") ? pos1 : pos2).put(p.getUniqueId(), p.getLocation().getBlock().getLocation());
            p.sendMessage("§aТочка " + args[0] + " установлена."); return true;
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("arena")) && args[1].equalsIgnoreCase("set")) {
            Location a = pos1.get(p.getUniqueId()), b = pos2.get(p.getUniqueId());
            if (a == null || b == null || !a.getWorld().equals(b.getWorld())) { p.sendMessage("§cСначала задайте /zone pos1 и /zone pos2 в одном мире."); return true; }
            String path = "zones." + args[0].toLowerCase(Locale.ROOT) + ".";
            getConfig().set(path + "world", a.getWorld().getName());
            getConfig().set(path + "x1", a.getBlockX()); getConfig().set(path + "y1", a.getBlockY()); getConfig().set(path + "z1", a.getBlockZ());
            getConfig().set(path + "x2", b.getBlockX()); getConfig().set(path + "y2", b.getBlockY()); getConfig().set(path + "z2", b.getBlockZ());
            saveConfig(); p.sendMessage("§aЗона " + args[0] + " сохранена."); return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("clear") && (args[1].equalsIgnoreCase("spawn") || args[1].equalsIgnoreCase("arena"))) {
            getConfig().set("zones." + args[1].toLowerCase(Locale.ROOT), null); saveConfig();
            p.sendMessage("§aЗона удалена."); return true;
        }
        p.sendMessage("§e/zone pos1, /zone pos2, /zone spawn set, /zone arena set, /zone clear <spawn|arena>");
        return true;
    }
}
