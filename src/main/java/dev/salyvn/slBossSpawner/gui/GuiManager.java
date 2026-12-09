package dev.salyvn.slBossSpawner.gui;

import dev.salyvn.slBossSpawner.SLBossSpawner;
import dev.salyvn.slBossSpawner.boss.BossConfig;
import dev.salyvn.slBossSpawner.boss.BossInstance;
import dev.salyvn.slBossSpawner.config.MenuConfigManager;
import dev.salyvn.slBossSpawner.statistics.LeaderboardCache;
import dev.salyvn.slBossSpawner.statistics.LeaderboardRow;
import dev.salyvn.slBossSpawner.statistics.PeriodType;
import dev.salyvn.slBossSpawner.statistics.PlayerStatsRow;
import dev.salyvn.slBossSpawner.statistics.SeasonResolver;
import dev.salyvn.slBossSpawner.statistics.StatisticsStore;
import dev.salyvn.slBossSpawner.utils.ColorUtils;
import dev.salyvn.slBossSpawner.utils.TimeUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Builds and opens all config-driven Chest GUIs (Player Schedule, Leaderboards, Admin Panel).
 */
public class GuiManager {
    public static final List<PeriodType> LEADERBOARD_PERIODS = List.of(
            PeriodType.ALL_TIME,
            PeriodType.DAILY,
            PeriodType.WEEKLY,
            PeriodType.MONTHLY,
            PeriodType.SEASONAL
    );

    private final SLBossSpawner plugin;

    public GuiManager(SLBossSpawner plugin) {
        this.plugin = plugin;
    }

    public void openBossList(Player player, int page) {
        MenuConfigManager menu = plugin.getMenuConfigManager();
        int rows = menu.getRows("boss-list", 6);
        int size = rows * 9;
        List<Integer> bossSlots = menu.getSlots("boss-list.boss-slots", size);

        List<Map.Entry<String, BossInstance>> bosses = getSortedBossInstances();
        int perPage = Math.max(1, bossSlots.size());
        int maxPage = Math.max(1, (bosses.size() + perPage - 1) / perPage);
        int safePage = Math.max(0, Math.min(page, maxPage - 1));

        BossGuiHolder holder = new BossGuiHolder(BossGuiHolder.GuiType.BOSS_LIST, safePage, "damage", PeriodType.ALL_TIME);
        Component title = ColorUtils.toComponent(menu.getString("boss-list.title", "&#FF6B6B&lSLBossSpawner &#8B8B8B- Boss Schedule"));
        Inventory inv = Bukkit.createInventory(holder, size, title);
        holder.setInventory(inv);

        applyFiller(inv, menu, "boss-list.filler", Material.GRAY_STAINED_GLASS_PANE);

        int startIndex = safePage * perPage;
        for (int i = 0; i < bossSlots.size(); i++) {
            int dataIndex = startIndex + i;
            if (dataIndex >= bosses.size()) {
                break;
            }
            Map.Entry<String, BossInstance> entry = bosses.get(dataIndex);
            int slot = bossSlots.get(i);
            inv.setItem(slot, buildPlayerBossCard(menu, entry.getKey(), entry.getValue()));
            holder.bindBossSlot(slot, entry.getKey());
        }

        // Personal stats item
        int statsSlot = menu.getInt("boss-list.buttons.personal-stats.slot", 45);
        if (isValidSlot(statsSlot, size)) {
            inv.setItem(statsSlot, buildPersonalStatsItem(menu, player));
        }

        // Pagination buttons when multiple pages exist
        Map<String, String> pagePlaceholders = Map.of(
                "page", String.valueOf(safePage + 1),
                "max_page", String.valueOf(maxPage)
        );
        if (safePage > 0) {
            placeButton(inv, menu, "boss-list.buttons.prev-page", 46, Material.ARROW, "&#FFD93DPrevious Page", pagePlaceholders);
        }
        if (safePage < maxPage - 1) {
            placeButton(inv, menu, "boss-list.buttons.next-page", 47, Material.ARROW, "&#FFD93DNext Page", pagePlaceholders);
        }

        placeButton(inv, menu, "boss-list.buttons.leaderboard-damage", 48, Material.DIAMOND_SWORD, "&#FF6B6B&lTop DPS Leaderboard", Map.of());
        placeButton(inv, menu, "boss-list.buttons.leaderboard-tank", 49, Material.SHIELD, "&#4D96FF&lTop Tank Leaderboard", Map.of());
        placeButton(inv, menu, "boss-list.buttons.leaderboard-support", 50, Material.GOLDEN_APPLE, "&#6BCB77&lTop Support Leaderboard", Map.of());
        placeButton(inv, menu, "boss-list.buttons.refresh", 52, Material.SUNFLOWER, "&#6BCB77&lRefresh", Map.of());
        placeButton(inv, menu, "boss-list.buttons.close", 53, Material.BARRIER, "&#FF6B6B&lClose", Map.of());

        player.openInventory(inv);
    }

    public void openLeaderboard(Player player, String metric, PeriodType period) {
        MenuConfigManager menu = plugin.getMenuConfigManager();
        String safeMetric = normalizeMetric(metric);
        PeriodType safePeriod = period == null ? PeriodType.ALL_TIME : period;

        String metricLabel = menu.getString("leaderboard.metric-labels." + safeMetric, capitalize(safeMetric));
        String periodLabel = menu.getString("leaderboard.period-labels." + safePeriod.name(), safePeriod.name());

        Map<String, String> headerVars = Map.of(
                "metric", safeMetric,
                "metric_label", metricLabel,
                "period", safePeriod.name().toLowerCase(Locale.ROOT),
                "period_label", periodLabel
        );

        int rows = menu.getRows("leaderboard", 6);
        int size = rows * 9;
        List<Integer> entrySlots = menu.getSlots("leaderboard.entry-slots", size);

        BossGuiHolder holder = new BossGuiHolder(BossGuiHolder.GuiType.LEADERBOARD, 0, safeMetric, safePeriod);
        String rawTitle = applyPlaceholders(
                menu.getString("leaderboard.title", "&#FF6B6B&lTop {metric_label} &#8B8B8B({period_label})"),
                headerVars
        );
        Inventory inv = Bukkit.createInventory(holder, size, ColorUtils.toComponent(rawTitle));
        holder.setInventory(inv);

        applyFiller(inv, menu, "leaderboard.filler", Material.GRAY_STAINED_GLASS_PANE);

        List<LeaderboardRow> rowsData = fetchLeaderboardRows(safeMetric, safePeriod);
        if (rowsData.isEmpty()) {
            int emptySlot = menu.getInt("leaderboard.empty-item.slot", 22);
            if (isValidSlot(emptySlot, size)) {
                Material emptyMat = menu.getMaterial("leaderboard.empty-item.material", Material.PAPER);
                String emptyName = menu.getString("leaderboard.empty-item.name", "&#FFD93DNo Leaderboard Data");
                List<String> emptyLore = menu.getStringList("leaderboard.empty-item.lore",
                        List.of("&#8B8B8BNo player entries recorded for this period yet."));
                inv.setItem(emptySlot, buildItem(emptyMat, emptyName, emptyLore, headerVars, null));
            }
        } else {
            Material entryMat = menu.getMaterial("leaderboard.entry-item.material", Material.PLAYER_HEAD);
            String entryName = menu.getString("leaderboard.entry-item.name", "&#FFD93D#{rank} &#FFFFFF{player_name}");
            List<String> entryLore = menu.getStringList("leaderboard.entry-item.lore", List.of(
                    "&#8B8B8BCategory: &#FFFFFF{metric_label}",
                    "&#8B8B8BPeriod: &#4D96FF{period_label}",
                    "&#8B8B8BScore: &#6BCB77{value}"
            ));

            for (int i = 0; i < entrySlots.size() && i < rowsData.size(); i++) {
                LeaderboardRow row = rowsData.get(i);
                Map<String, String> vars = new HashMap<>(headerVars);
                vars.put("rank", String.valueOf(row.rank()));
                vars.put("player_name", row.playerName());
                vars.put("value", formatNumber(row.value()));

                OfflinePlayer skullOwner = resolveOfflinePlayer(row.playerUuid());
                inv.setItem(entrySlots.get(i), buildItem(entryMat, entryName, entryLore, vars, skullOwner));
            }
        }

        placeButton(inv, menu, "leaderboard.buttons.back", 45, Material.ARROW, "&#FFD93D&lBack to Boss Schedule", headerVars);
        placeButton(inv, menu, "leaderboard.buttons.tab-damage", 47, Material.DIAMOND_SWORD, "&#FF6B6B&lTop DPS", headerVars);
        placeButton(inv, menu, "leaderboard.buttons.tab-tank", 48, Material.SHIELD, "&#4D96FF&lTop Tank", headerVars);
        placeButton(inv, menu, "leaderboard.buttons.tab-support", 49, Material.GOLDEN_APPLE, "&#6BCB77&lTop Support", headerVars);
        placeButton(inv, menu, "leaderboard.buttons.cycle-period", 50, Material.CLOCK, "&#FFD93D&lPeriod: &#FFFFFF{period_label}", headerVars);
        placeButton(inv, menu, "leaderboard.buttons.refresh", 52, Material.SUNFLOWER, "&#6BCB77&lRefresh", headerVars);
        placeButton(inv, menu, "leaderboard.buttons.close", 53, Material.BARRIER, "&#FF6B6B&lClose", headerVars);

        player.openInventory(inv);
    }

    public void openAdminPanel(Player player, int page) {
        MenuConfigManager menu = plugin.getMenuConfigManager();
        int rows = menu.getRows("admin-panel", 6);
        int size = rows * 9;
        List<Integer> bossSlots = menu.getSlots("admin-panel.boss-slots", size);

        List<Map.Entry<String, BossInstance>> bosses = getSortedBossInstances();
        int perPage = Math.max(1, bossSlots.size());
        int maxPage = Math.max(1, (bosses.size() + perPage - 1) / perPage);
        int safePage = Math.max(0, Math.min(page, maxPage - 1));

        BossGuiHolder holder = new BossGuiHolder(BossGuiHolder.GuiType.ADMIN_PANEL, safePage, "damage", PeriodType.ALL_TIME);
        Component title = ColorUtils.toComponent(menu.getString("admin-panel.title", "&#FF6B6B&lSLBossSpawner &#8B8B8B- Admin Panel"));
        Inventory inv = Bukkit.createInventory(holder, size, title);
        holder.setInventory(inv);

        applyFiller(inv, menu, "admin-panel.filler", Material.BLACK_STAINED_GLASS_PANE);

        int startIndex = safePage * perPage;
        for (int i = 0; i < bossSlots.size(); i++) {
            int dataIndex = startIndex + i;
            if (dataIndex >= bosses.size()) {
                break;
            }
            Map.Entry<String, BossInstance> entry = bosses.get(dataIndex);
            int slot = bossSlots.get(i);
            inv.setItem(slot, buildAdminBossCard(menu, entry.getKey(), entry.getValue()));
            holder.bindBossSlot(slot, entry.getKey());
        }

        Map<String, String> pageVars = Map.of(
                "page", String.valueOf(safePage + 1),
                "max_page", String.valueOf(maxPage)
        );
        placeButton(inv, menu, "admin-panel.buttons.player-view", 45, Material.BOOK, "&#4D96FF&lPlayer Schedule View", pageVars);
        if (safePage > 0) {
            placeButton(inv, menu, "admin-panel.buttons.prev-page", 46, Material.ARROW, "&#FFD93DPrevious Page", pageVars);
        }
        if (safePage < maxPage - 1) {
            placeButton(inv, menu, "admin-panel.buttons.next-page", 47, Material.ARROW, "&#FFD93DNext Page", pageVars);
        }
        placeButton(inv, menu, "admin-panel.buttons.reload-configs", 48, Material.REPEATER, "&#6BCB77&lReload Configs", pageVars);
        placeButton(inv, menu, "admin-panel.buttons.validate-configs", 50, Material.COMPASS, "&#FFD93D&lValidate Configs", pageVars);
        placeButton(inv, menu, "admin-panel.buttons.refresh", 52, Material.SUNFLOWER, "&#6BCB77&lRefresh", pageVars);
        placeButton(inv, menu, "admin-panel.buttons.close", 53, Material.BARRIER, "&#FF6B6B&lClose", pageVars);

        player.openInventory(inv);
    }

    private ItemStack buildPlayerBossCard(MenuConfigManager menu, String bossId, BossInstance instance) {
        boolean alive = instance.isAlive();
        boolean enabled = instance.isScheduleEnabled();

        Material material;
        String statusText;
        List<String> loreTemplate;
        if (alive) {
            material = menu.getMaterial("boss-list.boss-card.active-material", Material.NETHER_STAR);
            statusText = menu.getString("boss-list.boss-card.status-active", "&#6BCB77&lACTIVE");
            loreTemplate = menu.getStringList("boss-list.boss-card.active-lore", List.of(
                    "&#8B8B8BStatus: {status}",
                    "&#8B8B8BHealth: &#6BCB77{hp}&#8B8B8B/&#FFFFFF{max_hp}",
                    "&#8B8B8BLocation: &#FFFFFF{world} ({x}, {y}, {z})",
                    "&#8B8B8BParticipants: &#4D96FF{participants}",
                    "&#FFD93DRewards: &#FFFFFF{reward_summary}"
            ));
        } else if (!enabled) {
            material = menu.getMaterial("boss-list.boss-card.disabled-material", Material.BARRIER);
            statusText = menu.getString("boss-list.boss-card.status-disabled", "&#FF6B6B&lDISABLED");
            loreTemplate = menu.getStringList("boss-list.boss-card.disabled-lore", List.of(
                    "&#8B8B8BStatus: {status}",
                    "&#8B8B8BMob Pool: &#FFFFFF{mob_pool}",
                    "&#FFD93DRewards: &#FFFFFF{reward_summary}"
            ));
        } else {
            material = menu.getMaterial("boss-list.boss-card.scheduled-material", Material.CLOCK);
            statusText = menu.getString("boss-list.boss-card.status-scheduled", "&#FFD93D&lSCHEDULED");
            loreTemplate = menu.getStringList("boss-list.boss-card.scheduled-lore", List.of(
                    "&#8B8B8BStatus: {status}",
                    "&#8B8B8BNext Spawn: &#4D96FF{next_formatted} &#8B8B8B({next_time})",
                    "&#8B8B8BLocation: &#FFFFFF{world} ({x}, {y}, {z})",
                    "&#FFD93DRewards: &#FFFFFF{reward_summary}"
            ));
        }

        Map<String, String> vars = buildBossVariables(bossId, instance, statusText);
        String name = menu.getString("boss-list.boss-card.name", "&#FFD93D&l{display_name} &#8B8B8B({boss_id})");
        return buildItem(material, name, loreTemplate, vars, null);
    }

    private ItemStack buildAdminBossCard(MenuConfigManager menu, String bossId, BossInstance instance) {
        boolean alive = instance.isAlive();
        boolean enabled = instance.isScheduleEnabled();

        Material material;
        String statusText;
        if (alive) {
            material = menu.getMaterial("admin-panel.boss-card.active-material", Material.EMERALD_BLOCK);
            statusText = menu.getString("admin-panel.boss-card.status-active", "&#6BCB77&lACTIVE");
        } else if (!enabled) {
            material = menu.getMaterial("admin-panel.boss-card.disabled-material", Material.REDSTONE_BLOCK);
            statusText = menu.getString("admin-panel.boss-card.status-disabled", "&#FF6B6B&lDISABLED");
        } else {
            material = menu.getMaterial("admin-panel.boss-card.scheduled-material", Material.GOLD_BLOCK);
            statusText = menu.getString("admin-panel.boss-card.status-scheduled", "&#FFD93D&lSCHEDULED");
        }

        Map<String, String> vars = buildBossVariables(bossId, instance, statusText);
        String name = menu.getString("admin-panel.boss-card.name", "&#FFD93D&l{boss_id} &#8B8B8B- {status}");
        List<String> lore = menu.getStringList("admin-panel.boss-card.lore", List.of(
                "&#8B8B8BDisplay Name: &#FFFFFF{display_name}",
                "&#8B8B8BSchedule Enabled: {schedule_enabled}",
                "&#6BCB77Left-Click: &#FFFFFFForce-Spawn (or Teleport if Active)",
                "&#FF6B6BRight-Click: &#FFFFFFDespawn Active Boss",
                "&#FFD93DShift + Left-Click: &#FFFFFFToggle Schedule ON/OFF"
        ));
        return buildItem(material, name, lore, vars, null);
    }

    private Map<String, String> buildBossVariables(String bossId, BossInstance instance, String statusText) {
        BossConfig cfg = instance.getConfig();
        boolean alive = instance.isAlive();
        Location loc = alive ? instance.getEffectiveLocation() : null;

        String world = loc != null && loc.getWorld() != null ? loc.getWorld().getName() : cfg.getSpawnWorldName();
        int x = loc != null ? loc.getBlockX() : (int) Math.floor(cfg.getSpawnX());
        int y = loc != null ? loc.getBlockY() : (int) Math.floor(cfg.getSpawnY());
        int z = loc != null ? loc.getBlockZ() : (int) Math.floor(cfg.getSpawnZ());

        String currentBoss = alive && instance.getCurrentMythicMobId() != null
                ? instance.getCurrentMythicMobId()
                : cfg.getMythicMobId();

        long secUntilNext = instance.getSecondsUntilNext();
        String nextTime = secUntilNext >= 0 ? TimeUtils.formatDuration(secUntilNext) : "N/A";
        long secUntilExpire = instance.getSecondsUntilExpire();
        String expireTime = secUntilExpire >= 0 ? TimeUtils.formatDuration(secUntilExpire) : "N/A";

        int participants = (alive && instance.getEntityUuid() != null && plugin.getDamageTracker() != null)
                ? plugin.getDamageTracker().getParticipantCount(instance.getEntityUuid())
                : 0;

        String hp = alive ? formatNumber(instance.getCurrentHealth()) : "0";
        String maxHp = alive ? formatNumber(instance.getMaxHealth()) : "0";
        String scheduleFlag = instance.isScheduleEnabled()
                ? plugin.getMessageManager().getRawMessage("status-enabled")
                : plugin.getMessageManager().getRawMessage("status-disabled");

        Map<String, String> vars = new HashMap<>();
        vars.put("boss_id", bossId);
        vars.put("display_name", cfg.getDisplayName());
        vars.put("status", statusText);
        vars.put("current_boss", currentBoss);
        vars.put("mob_pool", formatMobPool(cfg));
        vars.put("hp", hp);
        vars.put("max_hp", maxHp);
        vars.put("world", world);
        vars.put("x", String.valueOf(x));
        vars.put("y", String.valueOf(y));
        vars.put("z", String.valueOf(z));
        vars.put("participants", String.valueOf(participants));
        vars.put("next_formatted", instance.getNextSpawnFormatted());
        vars.put("next_time", nextTime);
        vars.put("expire_time", expireTime);
        vars.put("reward_summary", formatRewardSummary(cfg));
        vars.put("schedule_enabled", scheduleFlag);
        return vars;
    }

    private ItemStack buildPersonalStatsItem(MenuConfigManager menu, Player player) {
        Material material = menu.getMaterial("boss-list.buttons.personal-stats.material", Material.PLAYER_HEAD);
        String name = menu.getString("boss-list.buttons.personal-stats.name", "&#FFD93D&lYour Boss Statistics");
        List<String> lore = menu.getStringList("boss-list.buttons.personal-stats.lore", List.of(
                "&#8B8B8BTotal Damage: &#FF6B6B{damage}",
                "&#8B8B8BTotal Kills: &#FFFFFF{kills}",
                "&#8B8B8BParticipations: &#FFFFFF{participations}"
        ));

        PlayerStatsRow row = null;
        StatisticsStore store = plugin.getStatisticsStore();
        if (store != null) {
            row = store.getPlayerStats(player.getUniqueId().toString(), "ALL_TIME", "all", "__global__");
        }

        Map<String, String> vars = new HashMap<>();
        vars.put("player_name", player.getName());
        vars.put("damage", row != null ? formatNumber(row.totalDamage()) : "0");
        vars.put("kills", row != null ? String.valueOf(row.kills()) : "0");
        vars.put("participations", row != null ? String.valueOf(row.participations()) : "0");
        vars.put("tank", row != null ? formatNumber(row.totalDamageTaken()) : "0");
        vars.put("support", row != null ? formatNumber(row.totalSupportScore()) : "0");
        vars.put("best_damage", row != null ? formatNumber(row.highestDamage()) : "0");
        vars.put("top1", row != null ? String.valueOf(row.top1Count()) : "0");

        return buildItem(material, name, lore, vars, player);
    }

    private List<LeaderboardRow> fetchLeaderboardRows(String metric, PeriodType period) {
        LeaderboardCache cache = plugin.getLeaderboardCache();
        if (cache == null) {
            return List.of();
        }
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        SeasonResolver resolver = plugin.getStatisticsManager() != null
                ? plugin.getStatisticsManager().getSeasonResolver()
                : date -> date.getYear() + "-S" + ((date.getMonthValue() - 1) / 3 + 1);
        String periodKey = period.computeKey(today, resolver);
        return cache.getTopPlayers(metric, period.name(), periodKey, "__global__");
    }

    private List<Map.Entry<String, BossInstance>> getSortedBossInstances() {
        List<Map.Entry<String, BossInstance>> list = new ArrayList<>(
                plugin.getBossScheduler().getAllBossInstances().entrySet());
        list.sort(Comparator.comparing(Map.Entry::getKey, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    private void applyFiller(Inventory inv, MenuConfigManager menu, String path, Material defaultMat) {
        if (!menu.getBoolean(path + ".enabled", true)) {
            return;
        }
        Material mat = menu.getMaterial(path + ".material", defaultMat);
        String name = menu.getString(path + ".name", " ");
        ItemStack filler = buildItem(mat, name, List.of(), Map.of(), null);
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler);
        }
    }

    private void placeButton(Inventory inv, MenuConfigManager menu, String path, int defaultSlot,
                             Material defaultMat, String defaultName, Map<String, String> vars) {
        int slot = menu.getInt(path + ".slot", defaultSlot);
        if (!isValidSlot(slot, inv.getSize())) {
            return;
        }
        Material mat = menu.getMaterial(path + ".material", defaultMat);
        String name = menu.getString(path + ".name", defaultName);
        List<String> lore = menu.getStringList(path + ".lore", List.of());
        inv.setItem(slot, buildItem(mat, name, lore, vars, null));
    }

    private ItemStack buildItem(Material material, String rawName, List<String> rawLore,
                                Map<String, String> vars, OfflinePlayer skullOwner) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ColorUtils.toItemComponent(applyPlaceholders(rawName, vars)));
            if (rawLore != null && !rawLore.isEmpty()) {
                List<Component> loreComponents = new ArrayList<>(rawLore.size());
                for (String line : rawLore) {
                    loreComponents.add(ColorUtils.toItemComponent(applyPlaceholders(line, vars)));
                }
                meta.lore(loreComponents);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            if (meta instanceof SkullMeta skullMeta && skullOwner != null) {
                skullMeta.setOwningPlayer(skullOwner);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private static String applyPlaceholders(String text, Map<String, String> vars) {
        if (text == null || text.isEmpty() || vars == null || vars.isEmpty()) {
            return text == null ? "" : text;
        }
        String result = text;
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }

    private static String formatMobPool(BossConfig cfg) {
        List<BossConfig.MobEntry> entries = cfg.getMythicMobEntries();
        if (entries.isEmpty()) {
            return cfg.getMythicMobId();
        }
        if (entries.size() == 1) {
            return entries.get(0).mobId();
        }
        List<String> names = new ArrayList<>(entries.size());
        for (BossConfig.MobEntry entry : entries) {
            names.add(entry.mobId());
        }
        return String.join(", ", names);
    }

    private static String formatRewardSummary(BossConfig cfg) {
        if (!cfg.isRewardsEnabled()) {
            return "Disabled";
        }
        List<String> parts = new ArrayList<>();
        if (cfg.isDamageRewardsEnabled() && !cfg.getDamageRewardTiers().isEmpty()) {
            parts.add("DPS x" + cfg.getDamageRewardTiers().size());
        }
        if (cfg.isTankRewardsEnabled() && !cfg.getTankRewardTiers().isEmpty()) {
            parts.add("Tank x" + cfg.getTankRewardTiers().size());
        }
        if (cfg.isSupportRewardsEnabled() && !cfg.getSupportRewardTiers().isEmpty()) {
            parts.add("Support x" + cfg.getSupportRewardTiers().size());
        }
        return parts.isEmpty() ? "Configured" : String.join(", ", parts);
    }

    private static OfflinePlayer resolveOfflinePlayer(String uuidString) {
        if (uuidString == null || uuidString.isBlank()) return null;
        try {
            return Bukkit.getOfflinePlayer(UUID.fromString(uuidString));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String normalizeMetric(String metric) {
        if ("tank".equalsIgnoreCase(metric)) return "tank";
        if ("support".equalsIgnoreCase(metric)) return "support";
        return "damage";
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) return "";
        return Character.toUpperCase(value.charAt(0)) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    private static boolean isValidSlot(int slot, int size) {
        return slot >= 0 && slot < size;
    }

    private static String formatNumber(double value) {
        if (value >= 1_000_000.0) {
            return String.format(Locale.US, "%.1fM", value / 1_000_000.0);
        }
        if (value >= 10_000.0) {
            return String.format(Locale.US, "%.1fk", value / 1_000.0);
        }
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }
}
