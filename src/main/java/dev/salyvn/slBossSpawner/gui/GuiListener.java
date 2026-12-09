package dev.salyvn.slBossSpawner.gui;

import dev.salyvn.slBossSpawner.SLBossSpawner;
import dev.salyvn.slBossSpawner.boss.BossConfig;
import dev.salyvn.slBossSpawner.boss.BossInstance;
import dev.salyvn.slBossSpawner.config.ConfigValidator;
import dev.salyvn.slBossSpawner.config.MenuConfigManager;
import dev.salyvn.slBossSpawner.config.MessageManager;
import dev.salyvn.slBossSpawner.statistics.PeriodType;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles clicks and drags inside SLBossSpawner Chest GUIs with permission checks and click throttling.
 */
public class GuiListener implements Listener {
    private static final long CLICK_COOLDOWN_MS = 200L;

    private final SLBossSpawner plugin;
    private final Map<UUID, Long> lastClickTimes = new ConcurrentHashMap<>();

    public GuiListener(SLBossSpawner plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof BossGuiHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        long now = System.currentTimeMillis();
        Long previous = lastClickTimes.put(player.getUniqueId(), now);
        if (previous != null && (now - previous) < CLICK_COOLDOWN_MS) {
            return;
        }

        int slot = event.getRawSlot();
        switch (holder.getType()) {
            case BOSS_LIST -> handleBossListClick(player, holder, slot);
            case LEADERBOARD -> handleLeaderboardClick(player, holder, slot);
            case ADMIN_PANEL -> handleAdminPanelClick(player, holder, slot, event.getClick());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof BossGuiHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastClickTimes.remove(event.getPlayer().getUniqueId());
    }

    private void handleBossListClick(Player player, BossGuiHolder holder, int slot) {
        if (!player.hasPermission("slboss.gui")) {
            player.closeInventory();
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return;
        }

        MenuConfigManager menu = plugin.getMenuConfigManager();
        GuiManager gui = plugin.getGuiManager();

        if (slot == menu.getInt("boss-list.buttons.prev-page.slot", 46) && holder.getPage() > 0) {
            gui.openBossList(player, holder.getPage() - 1);
            return;
        }
        if (slot == menu.getInt("boss-list.buttons.next-page.slot", 47)) {
            gui.openBossList(player, holder.getPage() + 1);
            return;
        }
        if (slot == menu.getInt("boss-list.buttons.leaderboard-damage.slot", 48)) {
            gui.openLeaderboard(player, "damage", PeriodType.ALL_TIME);
            return;
        }
        if (slot == menu.getInt("boss-list.buttons.leaderboard-tank.slot", 49)) {
            gui.openLeaderboard(player, "tank", PeriodType.ALL_TIME);
            return;
        }
        if (slot == menu.getInt("boss-list.buttons.leaderboard-support.slot", 50)) {
            gui.openLeaderboard(player, "support", PeriodType.ALL_TIME);
            return;
        }
        if (slot == menu.getInt("boss-list.buttons.refresh.slot", 52)) {
            gui.openBossList(player, holder.getPage());
            return;
        }
        if (slot == menu.getInt("boss-list.buttons.close.slot", 53)) {
            player.closeInventory();
        }
    }

    private void handleLeaderboardClick(Player player, BossGuiHolder holder, int slot) {
        if (!player.hasPermission("slboss.gui")) {
            player.closeInventory();
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return;
        }

        MenuConfigManager menu = plugin.getMenuConfigManager();
        GuiManager gui = plugin.getGuiManager();

        if (slot == menu.getInt("leaderboard.buttons.back.slot", 45)) {
            gui.openBossList(player, 0);
            return;
        }
        if (slot == menu.getInt("leaderboard.buttons.tab-damage.slot", 47)) {
            gui.openLeaderboard(player, "damage", holder.getPeriod());
            return;
        }
        if (slot == menu.getInt("leaderboard.buttons.tab-tank.slot", 48)) {
            gui.openLeaderboard(player, "tank", holder.getPeriod());
            return;
        }
        if (slot == menu.getInt("leaderboard.buttons.tab-support.slot", 49)) {
            gui.openLeaderboard(player, "support", holder.getPeriod());
            return;
        }
        if (slot == menu.getInt("leaderboard.buttons.cycle-period.slot", 50)) {
            List<PeriodType> periods = GuiManager.LEADERBOARD_PERIODS;
            int idx = periods.indexOf(holder.getPeriod());
            PeriodType next = periods.get((idx + 1) % periods.size());
            gui.openLeaderboard(player, holder.getMetric(), next);
            return;
        }
        if (slot == menu.getInt("leaderboard.buttons.refresh.slot", 52)) {
            gui.openLeaderboard(player, holder.getMetric(), holder.getPeriod());
            return;
        }
        if (slot == menu.getInt("leaderboard.buttons.close.slot", 53)) {
            player.closeInventory();
        }
    }

    private void handleAdminPanelClick(Player player, BossGuiHolder holder, int slot, ClickType click) {
        MessageManager mm = plugin.getMessageManager();
        if (!player.hasPermission("slboss.admin")) {
            player.closeInventory();
            player.sendMessage(mm.getMessage("no-permission"));
            return;
        }

        MenuConfigManager menu = plugin.getMenuConfigManager();
        GuiManager gui = plugin.getGuiManager();

        String bossId = holder.getBossAtSlot(slot);
        if (bossId != null) {
            handleAdminBossAction(player, holder, bossId, click);
            return;
        }

        if (slot == menu.getInt("admin-panel.buttons.player-view.slot", 45)) {
            gui.openBossList(player, 0);
            return;
        }
        if (slot == menu.getInt("admin-panel.buttons.prev-page.slot", 46) && holder.getPage() > 0) {
            gui.openAdminPanel(player, holder.getPage() - 1);
            return;
        }
        if (slot == menu.getInt("admin-panel.buttons.next-page.slot", 47)) {
            gui.openAdminPanel(player, holder.getPage() + 1);
            return;
        }
        if (slot == menu.getInt("admin-panel.buttons.reload-configs.slot", 48)) {
            boolean ok = plugin.reload();
            player.sendMessage(mm.getMessage(ok ? "reload-success" : "reload-failed"));
            gui.openAdminPanel(player, 0);
            return;
        }
        if (slot == menu.getInt("admin-panel.buttons.validate-configs.slot", 50)) {
            runValidationToPlayer(player);
            return;
        }
        if (slot == menu.getInt("admin-panel.buttons.refresh.slot", 52)) {
            gui.openAdminPanel(player, holder.getPage());
            return;
        }
        if (slot == menu.getInt("admin-panel.buttons.close.slot", 53)) {
            player.closeInventory();
        }
    }

    private void handleAdminBossAction(Player player, BossGuiHolder holder, String bossId, ClickType click) {
        MessageManager mm = plugin.getMessageManager();
        BossInstance instance = plugin.getBossScheduler().getBossInstance(bossId);
        if (instance == null) {
            plugin.getGuiManager().openAdminPanel(player, holder.getPage());
            return;
        }

        if (click == ClickType.SHIFT_LEFT) {
            Boolean updated = plugin.getBossScheduler().toggleScheduleEnabled(bossId);
            if (updated == null) {
                player.sendMessage(mm.getMessage("boss-schedule-toggle-failed", Map.of("boss_id", bossId)));
            } else {
                String state = mm.getRawMessage(updated ? "status-enabled" : "status-disabled");
                player.sendMessage(mm.getMessage("boss-schedule-toggled", Map.of(
                        "boss_id", bossId,
                        "state", state
                )));
            }
            plugin.getGuiManager().openAdminPanel(player, holder.getPage());
            return;
        }

        if (click == ClickType.LEFT) {
            if (instance.isAlive()) {
                Location target = instance.getEffectiveLocation();
                if (target == null || target.getWorld() == null) {
                    player.sendMessage(mm.getMessage("boss-teleport-failed", Map.of("boss_id", bossId)));
                } else {
                    player.closeInventory();
                    player.teleportAsync(target);
                    player.sendMessage(mm.getMessage("boss-teleport-success", Map.of("boss_id", bossId)));
                }
            } else {
                boolean spawned = plugin.getBossScheduler().forceSpawn(bossId);
                player.sendMessage(mm.getMessage(
                        spawned ? "boss-spawned-single" : "boss-spawn-failed",
                        Map.of("boss_id", bossId)
                ));
                plugin.getGuiManager().openAdminPanel(player, holder.getPage());
            }
            return;
        }

        if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
            if (!instance.isAlive()) {
                player.sendMessage(mm.getMessage("boss-not-active", Map.of("boss_id", bossId)));
                return;
            }
            boolean despawned = plugin.getBossScheduler().despawn(bossId);
            player.sendMessage(mm.getMessage(
                    despawned ? "boss-despawned-single" : "boss-despawn-failed",
                    Map.of("boss_id", bossId)
            ));
            plugin.getGuiManager().openAdminPanel(player, holder.getPage());
        }
    }

    private void runValidationToPlayer(Player player) {
        MessageManager mm = plugin.getMessageManager();
        Map<String, BossConfig> configs = plugin.getScheduleManager().getAllBossConfigs();
        player.sendMessage(mm.getMessage("validate-header"));
        if (configs.isEmpty()) {
            player.sendMessage(mm.getMessage("validate-warning",
                    Map.of("boss_id", "*", "issue", "no boss configurations are loaded")));
        } else {
            configs.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                    .forEach(entry -> {
                        List<ConfigValidator.Issue> issues = ConfigValidator.validate(entry.getValue());
                        if (issues.isEmpty()) {
                            player.sendMessage(mm.getMessage("validate-ok", Map.of("boss_id", entry.getKey())));
                        } else {
                            for (ConfigValidator.Issue issue : issues) {
                                String key = issue.severity() == ConfigValidator.Severity.ERROR
                                        ? "validate-error" : "validate-warning";
                                player.sendMessage(mm.getMessage(key, Map.of(
                                        "boss_id", entry.getKey(),
                                        "issue", issue.message())));
                            }
                        }
                    });
        }
        player.sendMessage(mm.getMessage("validate-footer"));
    }
}
