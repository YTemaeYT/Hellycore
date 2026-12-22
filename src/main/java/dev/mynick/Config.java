package dev.mynick;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public String nick = "";
    public String prefix = "";
    public int tabPosition = 0; // 0 = как на сервере, 1 = самый верх

    public static Config data = new Config();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("mynick.json");
    }

    public static void load() {
        try {
            if (Files.exists(file())) {
                Config c = new Gson().fromJson(Files.readString(file()), Config.class);
                if (c != null) data = c;
            }
        } catch (IOException | RuntimeException e) {
            data = new Config();
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), new Gson().toJson(data));
        } catch (IOException e) {
            System.err.println("MyNick: не удалось сохранить настройки: " + e);
        }
    }

    public static boolean changesName() {
        return !data.nick.isEmpty() || !data.prefix.isEmpty();
    }

    public static String realName() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    /** &a, &l и т.п. превращаются в цвета и стили. */
    private static String colors(String s) {
        return s.replaceAll("&([0-9a-fk-orA-FK-OR])", "\u00a7$1");
    }

    public static String shownNick() {
        return data.nick.isEmpty() ? realName() : colors(data.nick) + "\u00a7r";
    }

    public static String shownPrefix() {
        return data.prefix.isEmpty() ? "" : colors(data.prefix) + "\u00a7r ";
    }

    public static MutableText displayName() {
        return Text.literal(shownPrefix() + shownNick());
    }
}
