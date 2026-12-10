package ru.hellycore;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AdvancedCaseSystem implements Listener, CommandExecutor {
    private static final String TITLE = "§8КЕЙСЫ • HELLYCORE";
    private final JavaPlugin plugin;
    private final NamespacedKey keyType;

    private record CaseDef(String id, String title, Material icon, List<String> rewards,
                           double money, int gems) {}
    private static final List<CaseDef> CASES = List.of(
        new CaseDef("basic", "§aОбычный кейс", Material.CHEST,
            List.of("§fЖелезо ×32", "§6Золото ×16", "§aИзумруды ×4"), 500, 2),
        new CaseDef("donate", "§dДонат-кейс", Material.ENDER_CHEST,
            List.of("§bАлмазы ×8", "§6Золотые яблоки ×4"), 2500, 10),
        new CaseDef("premium", "§6Премиум-кейс", Material.SHULKER_BOX,
            List.of("§5Незеритовые слитки ×4", "§bАлмазные блоки ×2"), 7500, 25),
        new CaseDef("legendary", "§cЛегендарный кейс", Material.DRAGON_EGG,
            List.of("§5Незеритовый блок ×1", "§bАлмазные блоки ×4"), 15000, 50)
    );

    private static final class Holder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }

    public AdvancedCaseSystem(JavaPlugin plugin) {
        this.plugin = plugin;
        this.keyType = new NamespacedKey(plugin, "case_key_type");
        Bukkit.getPluginManager().registerEvents(this, plugin);
        if (plugin.getCommand("case") != null) plugin.getCommand("case").setExecutor(this);
    }

    private ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createKey(CaseDef def, int amount) {
        ItemStack item = icon(Material.TRIPWIRE_HOOK, "§eКлюч: " + def.title,
            List.of("§7Уникальный ключ кейса", "§7Открой через §f/cases"));
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(keyType, PersistentDataType.STRING, def.id);
        item.setItemMeta(meta);
        item.setAmount(Math.max(1, Math.min(amount, item.getMaxStackSize())));
        return item;
    }

    private CaseDef find(String id) {
        for (CaseDef def : CASES) if (def.id.equalsIgnoreCase(id)) return def;
        return null;
    }

    private void openMenu(Player player) {
        Holder holder = new Holder();
        Inventory inv = Bukkit.createInventory(holder, 27, TITLE);
        holder.inventory = inv;
        int[] slots = {10, 12, 14, 16};
        for (int i = 0; i < CASES.size(); i++) {
            CaseDef def = CASES.get(i);
            List<String> lore = new ArrayList<>(def.rewards);
            lore.add("");
            lore.add("§7Гарантированная награда:");
            lore.add("§a+" + (int) def.money + "$ §7и §d+" + def.gems + " аметистов");
            lore.add("");
            lore.add("§eНажми, чтобы открыть (нужен ключ)");
            inv.setItem(slots[i], icon(def.icon, def.title, lore));
        }
        player.openInventory(inv);
    }

    private int countKeys(Player player, String id) {
        int count = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String value = item.getItemMeta().getPersistentDataContainer()
                .get(keyType, PersistentDataType.STRING);
            if (id.equals(value)) count += item.getAmount();
        }
        return count;
    }

    private boolean consumeKey(Player player, String id) {
        for (int slot = 0; slot < player.getInventory().getStorageContents().length; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item == null || !item.hasItemMeta()) continue;
            String value = item.getItemMeta().getPersistentDataContainer()
                .get(keyType, PersistentDataType.STRING);
            if (!id.equals(value)) continue;
            if (item.getAmount() == 1) player.getInventory().setItem(slot, null);
            else item.setAmount(item.getAmount() - 1);
            return true;
        }
        return false;
    }

    private void give(Player player, Material material, int amount) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack(material, amount));
        for (ItemStack item : overflow.values()) player.getWorld().dropItemNaturally(player.getLocation(), item);
    }

    private void grant(Player player, CaseDef def) {
        switch (def.id) {
            case "basic" -> {
                give(player, Material.IRON_INGOT, 32);
                give(player, Material.GOLD_INGOT, 16);
                give(player, Material.EMERALD, 4);
            }
            case "donate" -> {
                give(player, Material.DIAMOND, 8);
                give(player, Material.GOLDEN_APPLE, 4);
            }
            case "premium" -> {
                give(player, Material.NETHERITE_INGOT, 4);
                give(player, Material.DIAMOND_BLOCK, 2);
            }
            case "legendary" -> {
                give(player, Material.NETHERITE_BLOCK, 1);
                give(player, Material.DIAMOND_BLOCK, 4);
            }
            default -> { return; }
        }
        String base = "players." + player.getUniqueId() + ".";
        plugin.getConfig().set(base + "balance", plugin.getConfig().getDouble(base + "balance", 100.0) + def.money);
        plugin.getConfig().set(base + "gems", plugin.getConfig().getInt(base + "gems", 0) + def.gems);
        plugin.saveConfig();
        player.sendMessage("§8[§dКейсы§8] §aПолучена гарантированная награда из " + def.title + "§a!");
        player.sendMessage("§7+" + (int) def.money + "$ §7и §d+" + def.gems + " аметистов");
    }

    private boolean handleCommand(CommandSender sender, String raw) {
        String[] parts = raw.trim().split("\\s+");
        if (!(sender instanceof Player) && parts.length == 0) return true;
        if (parts.length == 1 || (parts.length == 2 && parts[1].equalsIgnoreCase("open"))) {
            if (sender instanceof Player player) openMenu(player);
            else sender.sendMessage("Эта команда доступна игроку.");
            return true;
        }
        if (parts.length == 6 && parts[1].equalsIgnoreCase("key") && parts[2].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("hellycore.admin")) {
                sender.sendMessage("§cНедостаточно прав.");
                return true;
            }
            Player target = Bukkit.getPlayerExact(parts[3]);
            CaseDef def = find(parts[4].split(":")[0]);
            int amount = 1;
            if (parts.length == 6) {
                try { amount = Integer.parseInt(parts[5]); } catch (NumberFormatException ignored) { amount = 0; }
            }
            if (target == null || def == null || amount < 1 || amount > 576) {
                sender.sendMessage("§cИспользование: /case key give <игрок> <basic|donate|premium|legendary> <количество>");
                return true;
            }
            int left = amount;
            while (left > 0) {
                int stack = Math.min(left, 64);
                Map<Integer, ItemStack> overflow = target.getInventory().addItem(createKey(def, stack));
                for (ItemStack item : overflow.values()) target.getWorld().dropItemNaturally(target.getLocation(), item);
                left -= stack;
            }
            sender.sendMessage("§aВыдано ключей: " + amount + " (" + def.id + ") игроку " + target.getName());
            return true;
        }
        sender.sendMessage("§e/cases §7— открыть меню кейсов");
        sender.sendMessage("§e/case key give <игрок> <basic|donate|premium|legendary> <количество>");
        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String raw = "case" + (args.length == 0 ? "" : " " + String.join(" ", args));
        return handleCommand(sender, raw);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage();
        String[] args = message.substring(1).split("\\s+");
        if (args.length == 0) return;
        String command = args[0].toLowerCase(Locale.ROOT);
        if (command.startsWith("hellycore:")) command = command.substring("hellycore:".length());
        if (!command.equals("case") && !command.equals("cases")) return;
        event.setCancelled(true);
        handleCommand(event.getPlayer(), String.join(" ", args));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        int slot = event.getRawSlot();
        int[] slots = {10, 12, 14, 16};
        if (slot < 0 || slot >= event.getView().getTopInventory().getSize()) return;
        for (int i = 0; i < slots.length; i++) {
            if (slot != slots[i]) continue;
            CaseDef def = CASES.get(i);
            if (countKeys(player, def.id) < 1 || !consumeKey(player, def.id)) {
                player.sendMessage("§cДля этого кейса нужен соответствующий ключ.");
                return;
            }
            grant(player, def);
            player.closeInventory();
            return;
        }
    }
}