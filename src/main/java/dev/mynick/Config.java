package dev.mynick;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public String nick = "";
    public String nickFrom = "";
    public String nickTo = "";
    public String prefix = "";
    public String prefixFrom = "";
    public String prefixTo = "";
    public String title = "";
    public String titleFrom = "";
    public String titleTo = "";
    /** Название привилегии, которое сервер пишет в скорборде. */
    public String serverRank = "";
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
}
