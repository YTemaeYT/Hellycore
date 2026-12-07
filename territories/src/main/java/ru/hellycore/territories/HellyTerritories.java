package ru.hellycore.territories;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class HellyTerritories extends JavaPlugin implements Listener {
    private final Map<String, Claim> claims = new HashMap<>();
    private final Map<UUID, Location> pos1 = new HashMap<>(), pos2 = new HashMap<>();
    private final Set<String> cases = new HashSet<>();
    private final Map<String, TextDisplay> spinningDisplays = new HashMap<>();
    private File dataFile;
    private YamlConfiguration data;
    private final Random random = new Random();

    private record Claim(UUID owner, String ownerName, Set<UUID> trusted) {}
    private record CaseMenu(Location location) implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }

    @Override public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "claims.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        loadClaims();
        cases.addAll(data.getStringList("cases"));
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("land")).setExecutor(this);
        Objects.requireNonNull(getCommand("zone")).setExecutor(this);
        Objects.requireNonNull(getCommand("case")).setExecutor(this);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) p.sendActionBar(statusFor(p.getLocation(), p));
        }, 0L, 10L);
        getLogger().info("HellyTerritories enabled: " + claims.size() + " claims, " + cases.size() + " cases.");
    }

    @Override public void onDisable() {
        for (TextDisplay display : spinningDisplays.values()) if (display.isValid()) display.remove();
        saveClaims();
    }

    private String chunkKey(Location l) { return l.getWorld().getName() + ":" + l.getChunk().getX() + ":" + l.getChunk().getZ(); }
    private String blockKey(Location l) { return l.getWorld().getName() + ":" + l.getBlockX() + ":" + l.getBlockY() + ":" + l.getBlockZ(); }

    private void loadClaims() {
        ConfigurationSection section = data.getConfigurationSection("claims");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            String ownerText = data.getString("claims." + key + ".owner");
            if (ownerText == null) continue;
            try {
                UUID owner = UUID.fromString(ownerText);
                Set<UUID> trusted = new HashSet<>();
                for (String id : data.getStringList("claims." + key + ".trusted")) {
                    try { trusted.add(UUID.fromString(id)); } catch (IllegalArgumentException ignored) {}
                }
                claims.put(key, new Claim(owner, data.getString("claims." + key + ".owner-name", "Unknown"), trusted));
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
        data.set("cases", new ArrayList<>(cases));
        try { data.save(dataFile); } catch (IOException ex) { getLogger().severe("Could not save data: " + ex.getMessage()); }
    }

    private boolean between(int v, int a, int b) { return v >= Math.min(a,b) && v <= Math.max(a,b); }
    private boolean inZone(Location l, String name) {
        String path = "zones." + name + ".";
        if (!getConfig().contains(path + "world") || l.getWorld() == null) return false;
        if (!Objects.equals(l.getWorld().getName(), getConfig().getString(path + "world"))) return false;
        return between(l.getBlockX(), getConfig().getInt(path + "x1"), getConfig().getInt(path + "x2"))
            && between(l.getBlockY(), getConfig().getInt(path + "y1"), getConfig().getInt(path + "y2"))
            && between(l.getBlockZ(), getConfig().getInt(path + "z1"), getConfig().getInt(path + "z2"));
    }
    private boolean isSafeZone(Location l) { return inZone(l, "spawn"); }
    private boolean isArena(Location l) { return inZone(l, "arena"); }

    private Component statusFor(Location l, Player p) {
        if (isSafeZone(l)) return Component.text("✦ Зона спавна", NamedTextColor.GREEN);
        if (isArena(l)) return Component.text("⚔ PvP-арена", NamedTextColor.RED);
        Claim c = claims.get(chunkKey(l));
        if (c == null) return Component.text("Свободная территория", NamedTextColor.GRAY);
        if (c.owner().equals(p.getUniqueId()) || c.trusted().contains(p.getUniqueId()))
            return Component.text("Ваша территория", NamedTextColor.GREEN);
        return Component.text("Занятая территория", NamedTextColor.YELLOW);
    }

    private boolean canBuild(Player p, Location l) {
        if (p.hasPermission("hellyterritories.admin") || p.hasPermission("hellyterritories.claims.bypass")) return true;
        if (isSafeZone(l)) return false;
        Claim c = claims.get(chunkKey(l));
        return c == null || c.owner().equals(p.getUniqueId()) || c.trusted().contains(p.getUniqueId());
    }

    @EventHandler public void onBreak(BlockBreakEvent e) {
        if (cases.contains(blockKey(e.getBlock().getLocation())) && !e.getPlayer().hasPermission("hellyterritories.admin")) {
            e.setCancelled(true); e.getPlayer().sendActionBar(Component.text("Кейс защищён", NamedTextColor.RED)); return;
        }
        if (!canBuild(e.getPlayer(), e.getBlock().getLocation())) {
            e.setCancelled(true); e.getPlayer().sendActionBar(Component.text("Здесь нельзя ломать блоки", NamedTextColor.RED));
        }
    }

    @EventHandler public void onPlace(BlockPlaceEvent e) {
        if (!canBuild(e.getPlayer(), e.getBlock().getLocation())) {
            e.setCancelled(true); e.getPlayer().sendActionBar(Component.text("Здесь нельзя строить", NamedTextColor.RED));
        }
    }

    @EventHandler public void onInteract(PlayerInteractEvent e) {
        if (e.getClickedBlock() == null) return;
        Location clicked = e.getClickedBlock().getLocation();
        if (e.getAction().isRightClick() && cases.contains(blockKey(clicked))) {
            e.setCancelled(true);
            openCaseMenu(e.getPlayer(), clicked);
            return;
        }
        if (!canBuild(e.getPlayer(), clicked)) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("Чужая или защищённая территория", NamedTextColor.RED));
        }
    }

    @EventHandler public void onDamage(EntityDamageByEntityEvent e) {
        Player attacker = e.getDamager() instanceof Player p ? p : null;
        Player victim = e.getEntity() instanceof Player p ? p : null;
        if (attacker == null || victim == null) return;
        if (isSafeZone(attacker.getLocation()) || isSafeZone(victim.getLocation())) {
            e.setCancelled(true); attacker.sendActionBar(Component.text("На спавне PvP выключено", NamedTextColor.RED)); return;
        }
        if (!isArena(attacker.getLocation()) || !isArena(victim.getLocation())) {
            if (getConfig().getBoolean("pvp-only-in-arena", false)) {
                e.setCancelled(true); attacker.sendActionBar(Component.text("PvP разрешено только на арене", NamedTextColor.RED));
            }
        }
    }

    private ItemStack item(Material material, String name, String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GOLD));
        meta.lore(List.of(Component.text(lore, NamedTextColor.GRAY)));
        stack.setItemMeta(meta);
        return stack;
    }

    private void openCaseMenu(Player p, Location loc) {
        Inventory inv = Bukkit.createInventory(new CaseMenu(loc), 27, Component.text("✦ Олимпийский кейс", NamedTextColor.DARK_PURPLE));
        for (int i = 0; i < 27; i++) inv.setItem(i, item(Material.BLACK_STAINED_GLASS_PANE, " ", " "));
        inv.setItem(10, item(Material.AMETHYST_SHARD, "Аметисты", "Ценная валюта"));
        inv.setItem(12, item(Material.GOLD_INGOT, "Монеты", "Игровая валюта"));
        inv.setItem(14, item(Material.CHEST, "Кейс с донатами", "Привилегии и донат-награды"));
        inv.setItem(16, item(Material.FIREWORK_STAR, "Косметика", "Эффекты и украшения"));
        inv.setItem(22, item(Material.LIME_DYE, "ОТКРЫТЬ КЕЙС", "Нажми, чтобы запустить колесо наград"));
        p.openInventory(inv);
    }

    @EventHandler public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof CaseMenu menu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getRawSlot() == 22) {
            p.closeInventory();
            spinCase(p, menu.location());
        }
    }

    private void spinCase(Player p, Location loc) {
        if (!loc.getBlock().getType().isSolid()) { p.sendMessage("§cКейс больше не существует."); return; }
        String key = blockKey(loc);
        if (spinningDisplays.containsKey(key)) { p.sendMessage("§cЭтот кейс уже открывают."); return; }
        TextDisplay display = loc.getWorld().spawn(loc.clone().add(0.5, 1.35, 0.5), TextDisplay.class, d -> {
            d.text(Component.text("✦ АМЕТИСТЫ ✦", NamedTextColor.LIGHT_PURPLE));
            d.setBillboard(Display.Billboard.CENTER);
            d.setSeeThrough(true);
            d.setShadowed(true);
            d.setPersistent(false);
        });
        spinningDisplays.put(key, display);
        String[] labels = {"✦ АМЕТИСТЫ ✦", "◈ МОНЕТЫ ◈", "♛ ДОНАТ-КЕЙС ♛", "✧ КОСМЕТИКА ✧"};
        NamedTextColor[] colors = {NamedTextColor.LIGHT_PURPLE, NamedTextColor.GOLD, NamedTextColor.AQUA, NamedTextColor.YELLOW};
        new BukkitRunnable() {
            int ticks = 0;
            @Override public void run() {
                if (!display.isValid() || !p.isOnline()) { display.remove(); spinningDisplays.remove(key); cancel(); return; }
                int index = (ticks / (ticks < 30 ? 2 : 5)) % labels.length;
                display.text(Component.text(labels[index], colors[index]));
                display.teleport(loc.clone().add(0.5, 1.35 + Math.sin(ticks * 0.25) * 0.08, 0.5));
                ticks++;
                if (ticks >= 60) {
                    cancel();
                    display.remove(); spinningDisplays.remove(key);
                    giveReward(p);
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void giveReward(Player p) {
        int reward = random.nextInt(4);
        switch (reward) {
            case 0 -> {
                int amount = 4 + random.nextInt(13);
                p.getInventory().addItem(new ItemStack(Material.AMETHYST_SHARD, amount));
                p.sendMessage("§d✦ Выпало: " + amount + " аметистов!");
            }
            case 1 -> {
                int amount = 250 + random.nextInt(1751);
                String command = getConfig().getString("cases.economy-command", "eco give %player% %amount%")
                    .replace("%player%", p.getName()).replace("%amount%", String.valueOf(amount));
                boolean ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                if (!ok) p.getInventory().addItem(item(Material.GOLD_NUGGET, amount + " монет", "Обменяй у администрации"));
                p.sendMessage("§6◈ Выпало: " + amount + " монет!");
            }
            case 2 -> {
                p.getInventory().addItem(item(Material.CHEST, "Кейс с донатами", "Бонусный донат-кейс"));
                p.sendMessage("§b♛ Выпал кейс с донатами!");
            }
            default -> {
                Material[] cosmetics = {Material.FIREWORK_STAR, Material.GLOW_INK_SAC, Material.PHANTOM_MEMBRANE, Material.PRISMARINE_CRYSTALS};
                p.getInventory().addItem(item(cosmetics[random.nextInt(cosmetics.length)], "Косметика", "Косметическая награда OlympMine"));
                p.sendMessage("§e✧ Выпала косметика!");
            }
        }
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        if (cmd.equals("zone")) return zoneCommand(sender, args);
        if (cmd.equals("case")) return caseCommand(sender, args);
        if (!(sender instanceof Player p)) { sender.sendMessage("Команда доступна игроку."); return true; }
        if (args.length == 0) { p.sendMessage("§e/land claim, abandon, trust <ник>, untrust <ник>, info"); return true; }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "claim" -> {
                if (isSafeZone(p.getLocation()) || isArena(p.getLocation())) { p.sendMessage("§cНельзя приватить специальные зоны."); return true; }
                String key = chunkKey(p.getLocation());
                Claim old = claims.get(key);
                if (old != null) { p.sendMessage(old.owner().equals(p.getUniqueId()) ? "§eЭтот чанк уже ваш." : "§cЭта территория занята."); return true; }
                int limit = getConfig().getInt("claims.default-limit", 3);
                ConfigurationSection limits = getConfig().getConfigurationSection("claims.limits");
                if (limits != null) for (String perm : limits.getKeys(false))
                    if (p.hasPermission("hellyterritories.limit." + perm)) limit = Math.max(limit, limits.getInt(perm));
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

    private boolean caseCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Only players."); return true; }
        if (!p.hasPermission("hellyterritories.admin")) { p.sendMessage("§cНедостаточно прав."); return true; }
        if (args.length == 1 && args[0].equalsIgnoreCase("set")) {
            Block target = p.getTargetBlockExact(6);
            if (target == null || target.getType().isAir()) { p.sendMessage("§cПосмотри на блок в радиусе 6 блоков."); return true; }
            cases.add(blockKey(target.getLocation())); saveClaims();
            p.sendMessage("§a✦ Блок превращён в кейс! ПКМ по нему — открыть меню.");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("remove")) {
            Block target = p.getTargetBlockExact(6);
            if (target == null) { p.sendMessage("§cПосмотри на кейс."); return true; }
            cases.remove(blockKey(target.getLocation())); saveClaims(); p.sendMessage("§aКейс удалён."); return true;
        }
        p.sendMessage("§e/case set §7— установить кейс на блок\n§e/case remove §7— убрать кейс");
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
            getConfig().set("zones." + args[1].toLowerCase(Locale.ROOT), null); saveConfig(); p.sendMessage("§aЗона удалена."); return true;
        }
        p.sendMessage("§e/zone pos1, /zone pos2, /zone spawn set, /zone arena set, /zone clear <spawn|arena>");
        return true;
    }
}
