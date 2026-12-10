package ru.hellycore;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public final class ZoneSetup implements Listener, CommandExecutor {
    private final JavaPlugin plugin;
    private final Map<UUID, Location> first = new HashMap<>(), second = new HashMap<>();

    public ZoneSetup(JavaPlugin plugin) {
        this.plugin = plugin;
        if (plugin.getCommand("zone") != null) plugin.getCommand("zone").setExecutor(this);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Только игрок."); return true; }
        if (!p.hasPermission("hellycore.admin")) { p.sendMessage("§cНедостаточно прав."); return true; }
        if (args.length == 1 && (args[0].equalsIgnoreCase("pos1") || args[0].equalsIgnoreCase("pos2"))) {
            (args[0].equalsIgnoreCase("pos1") ? first : second).put(p.getUniqueId(), p.getLocation().getBlock().getLocation());
            p.sendMessage("§aТочка " + args[0] + " установлена.");
            return true;
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("arena")) && args[1].equalsIgnoreCase("set")) {
            Location a=first.get(p.getUniqueId()), b=second.get(p.getUniqueId());
            if (a==null||b==null||a.getWorld()==null||!a.getWorld().equals(b.getWorld())) {
                p.sendMessage("§cСначала установи /zone pos1 и /zone pos2 в одном мире."); return true;
            }
            String path="zones."+args[0].toLowerCase(Locale.ROOT)+".";
            plugin.getConfig().set(path+"world",a.getWorld().getName());
            plugin.getConfig().set(path+"x1",a.getBlockX()); plugin.getConfig().set(path+"y1",a.getBlockY()); plugin.getConfig().set(path+"z1",a.getBlockZ());
            plugin.getConfig().set(path+"x2",b.getBlockX()); plugin.getConfig().set(path+"y2",b.getBlockY()); plugin.getConfig().set(path+"z2",b.getBlockZ());
            plugin.saveConfig(); p.sendMessage("§aЗона "+args[0]+" сохранена."); return true;
        }
        if(args.length==2&&args[0].equalsIgnoreCase("clear")&&(args[1].equalsIgnoreCase("spawn")||args[1].equalsIgnoreCase("arena"))){
            plugin.getConfig().set("zones."+args[1].toLowerCase(Locale.ROOT),null);plugin.saveConfig();p.sendMessage("§aЗона удалена.");return true;
        }
        p.sendMessage("§e/zone pos1 §7— первая точка\n§e/zone pos2 §7— вторая точка\n§e/zone spawn set §7— сохранить спавн\n§e/zone arena set §7— сохранить арену\n§e/zone clear <spawn|arena>");
        return true;
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker) || !(event.getEntity() instanceof Player victim)) return;
        if (inside(attacker.getLocation(),"spawn") || inside(victim.getLocation(),"spawn")) {
            event.setCancelled(true); attacker.sendMessage("§cНа спавне PvP выключено."); return;
        }
        if (plugin.getConfig().getBoolean("zones.pvp-only-in-arena",false)
            && (!inside(attacker.getLocation(),"arena") || !inside(victim.getLocation(),"arena"))) {
            event.setCancelled(true); attacker.sendMessage("§cPvP разрешено только на арене.");
        }
    }

    private boolean inside(Location l,String name) {
        String q="zones."+name+".";
        if(l.getWorld()==null||!plugin.getConfig().contains(q+"world")||!l.getWorld().getName().equals(plugin.getConfig().getString(q+"world")))return false;
        return between(l.getBlockX(),plugin.getConfig().getInt(q+"x1"),plugin.getConfig().getInt(q+"x2"))
            &&between(l.getBlockY(),plugin.getConfig().getInt(q+"y1"),plugin.getConfig().getInt(q+"y2"))
            &&between(l.getBlockZ(),plugin.getConfig().getInt(q+"z1"),plugin.getConfig().getInt(q+"z2"));
    }
    private boolean between(int n,int a,int b){return n>=Math.min(a,b)&&n<=Math.max(a,b);}
}