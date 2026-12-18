package dev.visualclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path MAIN = FabricLoader.getInstance().getConfigDir().resolve("visualclient.json");
    private static final Path PROFILES = FabricLoader.getInstance().getConfigDir().resolve("visualclient");

    public static final String[] THEMES = {"Aqua", "Purple", "Red", "Green", "Rainbow"};
    private static final int[] COLORS = {0xFF35D0FF, 0xFFB06CFF, 0xFFFF5566, 0xFF55E080};
    public static final int[] ZOOMS = {2, 3, 4, 6, 8};
    public static final String[] KILLER_MODES = {"Players", "Animals", "Both"};
    public static final double KILLER_RANGE = 6.0;

    public static int theme = 0;
    public static int zoom = 4;
    public static int killerMode = 0;
    public static String discordId = "";

    private static final class Data {
        int theme;
        int zoom = 4;
        int killerMode;
        String discordId = "";
        Map<String, Entry> modules = new HashMap<>();
    }

    private static final class Entry {
        boolean enabled;
        int x, y;
        Integer key;
    }

    public static int accent() {
        if (theme < COLORS.length) return COLORS[theme];
        float hue = (System.currentTimeMillis() % 4000L) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    public static int accentDark() {
        return Ui.mix(accent(), 0xFF000000, 0.55f);
    }

    public static void load() {
        read(MAIN);
    }

    public static void save() {
        write(MAIN);
    }

    private static String clean(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]{1,32}") ? name : "default";
    }

    public static String saveProfile(String name) {
        name = clean(name);
        try {
            Files.createDirectories(PROFILES);
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось создать папку конфигов", e);
        }
        write(PROFILES.resolve(name + ".json"));
        write(MAIN);
        return name;
    }

    public static boolean loadProfile(String name) {
        Path file = PROFILES.resolve(clean(name) + ".json");
        if (!Files.exists(file)) return false;
        read(file);
        write(MAIN);
        return true;
    }

    public static List<String> profiles() {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(PROFILES)) return names;
        try (Stream<Path> files = Files.list(PROFILES)) {
            files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .forEach(n -> names.add(n.substring(0, n.length() - 5)));
        } catch (IOException ignored) {
        }
        return names;
    }

    private static void read(Path file) {
        if (!Files.exists(file)) return;
        try {
            Data data = GSON.fromJson(Files.readString(file), Data.class);
            if (data == null) return;
            theme = Math.floorMod(data.theme, THEMES.length);
            zoom = Math.max(2, Math.min(8, data.zoom));
            killerMode = Math.floorMod(data.killerMode, KILLER_MODES.length);
            discordId = data.discordId == null ? "" : data.discordId.trim();
            for (Module m : Module.values()) {
                Entry e = data.modules.get(m.name());
                if (e == null) continue;
                m.enabled = e.enabled;
                m.x = e.x;
                m.y = e.y;
                if (e.key != null) m.key = e.key;
            }
        } catch (IOException | RuntimeException e) {
            VisualClient.LOGGER.warn("Не удалось прочитать конфиг {}", file, e);
        }
    }

    private static void write(Path file) {
        Data data = new Data();
        data.theme = theme;
        data.zoom = zoom;
        data.killerMode = killerMode;
        data.discordId = discordId;
        for (Module m : Module.values()) {
            Entry e = new Entry();
            e.enabled = m.enabled;
            e.x = m.x;
            e.y = m.y;
            e.key = m.key;
            data.modules.put(m.name(), e);
        }
        try {
            Files.writeString(file, GSON.toJson(data));
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось сохранить конфиг {}", file, e);
        }
    }
}
