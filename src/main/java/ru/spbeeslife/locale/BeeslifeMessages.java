package ru.spbeeslife.locale;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Player-facing strings from {@code plugins/SPbeeslife/lang/messages_{en|ru}.yml}
 * (extracted from jar on first run). Missing keys fall back to defaults bundled in the jar.
 */
public final class BeeslifeMessages {

    private final YamlConfiguration yaml;

    private BeeslifeMessages(YamlConfiguration yaml) {
        this.yaml = yaml;
    }

    public static BeeslifeMessages load(JavaPlugin plugin, String requestedLang) {
        String code = normalize(requestedLang);
        if (!code.equals("en") && !code.equals("ru")) {
            plugin.getLogger().warning("general.language '" + requestedLang + "' is not supported; using en (use en or ru).");
            code = "en";
        }
        String resourcePath = "lang/messages_" + code + ".yml";
        File folder = new File(plugin.getDataFolder(), "lang");
        if (!folder.isDirectory() && !folder.mkdirs()) {
            plugin.getLogger().warning("Could not create folder: " + folder);
        }
        File file = new File(folder, "messages_" + code + ".yml");
        if (!file.isFile()) {
            plugin.saveResource(resourcePath, false);
        }
        YamlConfiguration user = YamlConfiguration.loadConfiguration(file);
        var defStream = plugin.getResource(resourcePath);
        if (defStream != null) {
            YamlConfiguration def = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8));
            user.setDefaults(def);
        }
        return new BeeslifeMessages(user);
    }

    private static String normalize(String lang) {
        if (lang == null || lang.isBlank()) {
            return "en";
        }
        return lang.trim().toLowerCase(Locale.ROOT);
    }

    /** Plain string; missing key returns the path for visibility in debug. */
    public String tr(String path) {
        String s = yaml.getString(path);
        if (s == null) {
            return path;
        }
        return s;
    }

    /** Replace {@code {0}}, {@code {1}}, … */
    public String tr(String path, Object... args) {
        String s = tr(path);
        for (int i = 0; i < args.length; i++) {
            s = s.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return s;
    }

    public String tierName(String tierId) {
        String s = yaml.getString("tier." + tierId);
        return s != null ? s : tierId;
    }

    public String eventDisplay(String eventId) {
        String s = yaml.getString("events." + eventId);
        return s != null ? s : eventId;
    }
}
