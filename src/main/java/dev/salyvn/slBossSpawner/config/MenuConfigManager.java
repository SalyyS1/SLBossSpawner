package dev.salyvn.slBossSpawner.config;

import dev.salyvn.slBossSpawner.SLBossSpawner;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Loads menus.yml with automatic extraction and bundled default fallbacks.
 * Keeps all GUI titles, sizes, slots, materials, names, and lore templates config-driven.
 */
public class MenuConfigManager {
    private static final List<Integer> DEFAULT_CONTENT_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    );

    private final SLBossSpawner plugin;
    private YamlConfiguration menuConfig;
    private YamlConfiguration bundledDefaults;

    public MenuConfigManager(SLBossSpawner plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "menus.yml");
        if (!file.exists()) {
            plugin.saveResource("menus.yml", false);
        }

        bundledDefaults = new YamlConfiguration();
        try (InputStream stream = plugin.getResource("menus.yml")) {
            if (stream != null) {
                bundledDefaults = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(stream, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Could not read bundled menus.yml defaults: " + e.getMessage());
        }

        menuConfig = YamlConfiguration.loadConfiguration(file);
        menuConfig.setDefaults(bundledDefaults);
    }

    public void reload() {
        load();
    }

    public String getString(String path, String fallback) {
        String value = menuConfig.getString(path);
        if (value != null) return value;
        String bundled = bundledDefaults.getString(path);
        return bundled != null ? bundled : fallback;
    }

    public boolean getBoolean(String path, boolean fallback) {
        if (menuConfig.contains(path)) {
            return menuConfig.getBoolean(path, fallback);
        }
        return bundledDefaults.getBoolean(path, fallback);
    }

    public int getInt(String path, int fallback) {
        if (menuConfig.contains(path)) {
            return menuConfig.getInt(path, fallback);
        }
        return bundledDefaults.getInt(path, fallback);
    }

    public int getRows(String section, int defaultRows) {
        int rows = getInt(section + ".rows", defaultRows);
        return Math.max(1, Math.min(6, rows));
    }

    public List<Integer> getSlots(String path, int inventorySize) {
        List<Integer> raw = menuConfig.isList(path)
                ? menuConfig.getIntegerList(path)
                : bundledDefaults.getIntegerList(path);
        if (raw.isEmpty()) {
            raw = DEFAULT_CONTENT_SLOTS;
        }
        List<Integer> valid = new ArrayList<>();
        for (int slot : raw) {
            if (slot >= 0 && slot < inventorySize) {
                valid.add(slot);
            }
        }
        return valid;
    }

    public List<String> getStringList(String path, List<String> fallback) {
        if (menuConfig.isList(path)) {
            return menuConfig.getStringList(path);
        }
        if (bundledDefaults.isList(path)) {
            return bundledDefaults.getStringList(path);
        }
        return fallback;
    }

    public Material getMaterial(String path, Material fallback) {
        String name = getString(path, fallback.name());
        if (name == null || name.isBlank()) return fallback;
        Material parsed = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
        if (parsed == null || !parsed.isItem()) {
            return fallback;
        }
        return parsed;
    }
}
