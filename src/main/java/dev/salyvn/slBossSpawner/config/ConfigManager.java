package dev.salyvn.slBossSpawner.config;

import dev.salyvn.slBossSpawner.SLBossSpawner;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {
    private static final String DEFAULT_COMBAT_HUD_FORMAT =
            "&#FF6B6B{boss_name} &#8B8B8B| &#FFFFFFHP: &#6BCB77{hp}/{max_hp} "
            + "&#8B8B8B| &#FFD93DDmg: &#FFFFFF{damage} &#8B8B8B({percent}%) "
            + "&#8B8B8B| &#4D96FFRank #{rank}";

    private final SLBossSpawner plugin;
    private FileConfiguration config;

    private String prefix;
    private boolean debug;
    private String language;

    // GUI config
    private boolean openGuiOnBaseCommand;

    // Combat HUD config
    private boolean combatHudEnabled;
    private int combatHudIntervalTicks;
    private int combatHudActiveWindowSeconds;
    private String combatHudFormat;

    // Update checker config
    private boolean updateCheckerEnabled;
    private String modrinthProjectId;
    private int spigotResourceId;
    private boolean notifyAdminsOnJoin;

    // Statistics config
    private boolean statisticsEnabled;
    private int statisticsFlushSeconds;
    private int leaderboardSize;

    public ConfigManager(SLBossSpawner plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();

        prefix = config.getString("prefix", "&#FF6B6B[&#FFD93DSLBossSpawner&#FF6B6B] ");
        debug = config.getBoolean("debug", false);
        language = config.getString("language", "en");

        // GUI
        openGuiOnBaseCommand = config.getBoolean("gui.open-on-base-command", true);

        // Combat HUD
        combatHudEnabled = config.getBoolean("combat-hud.enabled", true);
        combatHudIntervalTicks = clamp(config.getInt("combat-hud.interval-ticks", 20), 5, 200);
        combatHudActiveWindowSeconds = clamp(config.getInt("combat-hud.active-window-seconds", 15), 3, 120);
        combatHudFormat = config.getString("combat-hud.format", DEFAULT_COMBAT_HUD_FORMAT);

        // Update checker
        updateCheckerEnabled = config.getBoolean("update-checker.enabled", true);
        modrinthProjectId = config.getString("update-checker.modrinth-project-id", "yl6DRGd1").trim();
        spigotResourceId = Math.max(0, config.getInt("update-checker.spigot-resource-id", 0));
        notifyAdminsOnJoin = config.getBoolean("update-checker.notify-admins-on-join", true);

        // Statistics
        statisticsEnabled = config.getBoolean("statistics.enabled", true);
        statisticsFlushSeconds = clamp(config.getInt("statistics.flush-seconds", 2), 1, 60);
        leaderboardSize = clamp(config.getInt("statistics.leaderboard-size",
                config.getInt("statistics.cache.leaderboard-size", 100)), 1, 500);

        if (config.isConfigurationSection("statistics.database")) {
            plugin.getLogger().warning("The legacy statistics.database section is ignored. "
                    + "Statistics are now stored in statistics.yml.");
        }
    }

    public String getPrefix() { return prefix; }
    public boolean isDebug() { return debug; }
    public String getLanguage() { return language; }

    public boolean isOpenGuiOnBaseCommand() { return openGuiOnBaseCommand; }

    public boolean isCombatHudEnabled() { return combatHudEnabled; }
    public int getCombatHudIntervalTicks() { return combatHudIntervalTicks; }
    public int getCombatHudActiveWindowSeconds() { return combatHudActiveWindowSeconds; }
    public String getCombatHudFormat() { return combatHudFormat; }

    public boolean isUpdateCheckerEnabled() { return updateCheckerEnabled; }
    public String getModrinthProjectId() { return modrinthProjectId; }
    public int getSpigotResourceId() { return spigotResourceId; }
    public boolean isNotifyAdminsOnJoin() { return notifyAdminsOnJoin; }

    public boolean isStatisticsEnabled() { return statisticsEnabled; }
    public int getStatisticsFlushSeconds() { return statisticsFlushSeconds; }
    public int getLeaderboardSize() { return leaderboardSize; }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public void reload() {
        loadConfig();
    }
}
