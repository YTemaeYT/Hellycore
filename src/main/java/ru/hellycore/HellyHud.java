package ru.hellycore;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.List;
import java.util.Locale;

public final class HellyHud implements Listener {
    private static final String COIN = "\uE000", AMETHYST = "\uE001";
    private static final String SWORD = "\uE002", SKULL = "\uE003", CRYSTAL = "\uE004";
    private static final String BANNER = "\uE010", BOTTOM_BAR = "\uE011";
    private static final String BACK = "\uF001", FWD = "\uF002";
    private static final String PANEL_BACK = "\uF003", PANEL_PAD = "\uF004";
    private final JavaPlugin plugin;
    private final TerritoryStatus territory;
    private final File file;
    private YamlConfiguration hud;
    private BukkitTask task;

    public HellyHud(JavaPlugin plugin, TerritoryStatus territory) {
        this.plugin = plugin;
        this.territory = territory;
        this.file = new File(plugin.getDataFolder(), "hud.yml");
        if (!file.exists()) plugin.saveResource("hud.yml", false);
        reload();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        if (plugin.getCommand("hudreload") != null) {
            plugin.getCommand("hudreload").setExecutor((sender, command, label, args) -> {
                if (!sender.hasPermission("hellycore.admin")) {
                    sender.sendMessage("§cНет прав.");
                    return true;
                }
                reload();
                sender.sendMessage("§aНастройки HUD перезагружены.");
                return true;
            });
        }
    }

    public void reload() {
        hud = YamlConfiguration.loadConfiguration(file);
        if (task != null) task.cancel();
        long interval = Math.max(10L, hud.getLong("update-interval-ticks", 20L));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, 20L, interval);
    }

    private Component legacy(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text.replace('&', '§'));
    }

    private String rank(Player p) {
        String key = plugin.getConfig().getString("players." + p.getUniqueId() + ".rank", "player");
        String display = plugin.getConfig().getString("ranks." + key + ".display", "Игрок");
        return display == null || display.isBlank() ? "Игрок" : display;
    }

    private double money(Player p) {
        return plugin.getConfig().getDouble("players." + p.getUniqueId() + ".balance",
                plugin.getConfig().getDouble("settings.start-balance", 100.0));
    }

    private int gems(Player p) {
        return plugin.getConfig().getInt("players." + p.getUniqueId() + ".gems", 0);
    }

    private String fill(String source, Player p) {
        return source.replace("{player}", p.getName())
                .replace("{display_name}", p.getDisplayName())
                .replace("{rank}", rank(p))
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max_players}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{world}", p.getWorld().getName())
                .replace("{ping}", String.valueOf(p.getPing()))
                .replace("{main}", String.format(Locale.US, "%.2f", money(p)))
                .replace("{credit}", String.valueOf(gems(p)))
                .replace("{kills}", String.valueOf(p.getStatistic(Statistic.PLAYER_KILLS)))
                .replace("{deaths}", String.valueOf(p.getStatistic(Statistic.DEATHS)))
                .replace("{coin}", COIN).replace("{amethyst}", AMETHYST)
                .replace("{sword}", SWORD).replace("{skull}", SKULL)
                .replace("{crystal}", CRYSTAL);
    }

    private void refreshAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            updateActionBar(p);
            updateTab(p);
            updateScoreboard(p);
        }
    }

    private void updateActionBar(Player p) {
        if (!hud.getBoolean("actionbar.enabled", true)) return;
        String format = hud.getString("actionbar.format",
                "{coin} &e{main}$  &8|  {amethyst} &d{credit}  &8|  &7{territory}");
        String text = fill(format, p);
        Component territoryComponent = territory.componentFor(p);
        String status = territoryComponent == null ? "" :
                LegacyComponentSerializer.legacySection().serialize(territoryComponent);
        text = text.replace("{territory}", status);
        String background = hud.getBoolean("actionbar.resource-pack-background", true)
                ? BOTTOM_BAR + BACK + FWD : "";
        int offset = Math.max(0, Math.min(80, hud.getInt("actionbar.left-offset", 18)));
        p.sendActionBar(legacy(background + BACK.repeat(offset) + text));
    }

    private void updateTab(Player p) {
        if (!hud.getBoolean("tab.enabled", true)) {
            p.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            p.playerListName(null);
            return;
        }
        StringBuilder header = new StringBuilder();
        if (hud.getBoolean("tab.banner", true)) {
            header.append(BANNER);
            int n = Math.max(0, Math.min(20, hud.getInt("tab.banner-lines", 3)));
            for (int i = 0; i < n; i++) header.append("\n");
        }
        for (String line : hud.getStringList("tab.header")) {
            if (header.length() > 0) header.append("\n");
            header.append(fill(line, p));
        }
        StringBuilder footer = new StringBuilder();
        for (String line : hud.getStringList("tab.footer")) {
            if (footer.length() > 0) footer.append("\n");
            footer.append(fill(line, p));
        }
        p.sendPlayerListHeaderAndFooter(legacy(header.toString()), legacy(footer.toString()));
        p.playerListName(legacy(fill(hud.getString("tab.player-name-format", "&7[{rank}] &f{player}"), p)));
    }

    private static String row(int i) { return Character.toString((char) (0xE020 + i)); }

    private void updateScoreboard(Player p) {
        if (!hud.getBoolean("scoreboard.enabled", true)) {
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            return;
        }
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        String title = hud.getBoolean("scoreboard.resource-pack-title", true)
                ? row(0) : fill(hud.getString("scoreboard.title", "&a&lHELLYCORE"), p);
        Objective objective = board.registerNewObjective("hellyhud", "dummy", legacy(title));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(org.bukkit.scoreboard.NumberFormat.blank());
        List<String> lines = hud.getStringList("scoreboard.lines");
        int count = Math.min(14, lines.size());
        for (int i = 0; i < count; i++) {
            String line = fill(lines.get(i), p);
            if (hud.getBoolean("scoreboard.resource-pack-rows", true))
                line = row(i + 1) + PANEL_BACK + PANEL_PAD + line;
            objective.getScore(line + "§" + Integer.toHexString(i % 16)).setScore(count - i);
        }
        p.setScoreboard(board);
    }
}