package dev.salyvn.slBossSpawner.hud;

import dev.salyvn.slBossSpawner.SLBossSpawner;
import dev.salyvn.slBossSpawner.boss.BossInstance;
import dev.salyvn.slBossSpawner.config.ConfigManager;
import dev.salyvn.slBossSpawner.listener.DamageResult;
import dev.salyvn.slBossSpawner.utils.ColorUtils;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Displays a live ActionBar HUD to players currently damaging an active scheduled boss.
 * Shows boss name, live HP / Max HP, player's dealt damage, contribution percentage, and DPS rank.
 */
public class CombatHudManager {
    private static final long MIN_INSTANT_PUSH_MS = 250L;

    private final SLBossSpawner plugin;
    private final Map<UUID, Engagement> engagements = new ConcurrentHashMap<>();
    private ScheduledTask refreshTask;

    public CombatHudManager(SLBossSpawner plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isCombatHudEnabled()) {
            return;
        }
        int interval = cfg.getCombatHudIntervalTicks();
        refreshTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> tickRefresh(), interval, interval);
    }

    public void stop() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        engagements.clear();
    }

    public void reload() {
        start();
    }

    public void onBossDamaged(UUID bossEntityUuid, Player player) {
        if (bossEntityUuid == null || player == null || !player.isOnline()) {
            return;
        }
        if (!plugin.getConfigManager().isCombatHudEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        Engagement existing = engagements.get(player.getUniqueId());
        long lastSent = (existing != null && existing.bossEntityUuid.equals(bossEntityUuid))
                ? existing.lastSentMillis : 0L;

        boolean pushNow = (now - lastSent) >= MIN_INSTANT_PUSH_MS;
        Engagement updated = new Engagement(bossEntityUuid, now, pushNow ? now : lastSent);
        engagements.put(player.getUniqueId(), updated);

        if (pushNow) {
            sendHud(player, bossEntityUuid);
        }
    }

    private void tickRefresh() {
        if (engagements.isEmpty()) {
            return;
        }
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isCombatHudEnabled()) {
            engagements.clear();
            return;
        }

        long now = System.currentTimeMillis();
        long maxAgeMs = cfg.getCombatHudActiveWindowSeconds() * 1000L;

        Iterator<Map.Entry<UUID, Engagement>> it = engagements.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Engagement> entry = it.next();
            Engagement engagement = entry.getValue();
            if ((now - engagement.lastHitMillis) > maxAgeMs) {
                it.remove();
                continue;
            }

            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) {
                it.remove();
                continue;
            }

            if (!sendHud(player, engagement.bossEntityUuid)) {
                it.remove();
            } else {
                entry.setValue(new Engagement(engagement.bossEntityUuid, engagement.lastHitMillis, now));
            }
        }
    }

    private boolean sendHud(Player player, UUID bossEntityUuid) {
        if (plugin.getBossScheduler() == null || plugin.getDamageTracker() == null) {
            return false;
        }
        BossInstance instance = plugin.getBossScheduler().findByEntityUuid(bossEntityUuid);
        if (instance == null || !instance.isAlive()) {
            return false;
        }

        DamageResult result = plugin.getDamageTracker().buildResult(bossEntityUuid);
        UUID playerUuid = player.getUniqueId();
        int rank = result.getRank(playerUuid);
        if (rank <= 0) {
            return false;
        }

        double dealtDamage = 0.0;
        for (DamageResult.PlayerDamageEntry e : result.rankings()) {
            if (e.playerUuid().equals(playerUuid)) {
                dealtDamage = e.damage();
                break;
            }
        }
        double percent = result.totalDamage() > 0.0 ? (dealtDamage / result.totalDamage()) * 100.0 : 0.0;
        double hp = instance.getCurrentHealth();
        double maxHp = instance.getMaxHealth();

        String template = plugin.getConfigManager().getCombatHudFormat();
        String bossName = instance.getConfig().getDisplayName();

        String formatted = template
                .replace("{boss_name}", bossName)
                .replace("{boss_id}", instance.getConfig().getId())
                .replace("{hp}", formatNumber(hp))
                .replace("{max_hp}", formatNumber(maxHp))
                .replace("{damage}", formatNumber(dealtDamage))
                .replace("{percent}", String.format(Locale.US, "%.1f", percent))
                .replace("{rank}", String.valueOf(rank));

        player.sendActionBar(ColorUtils.toComponent(formatted));
        return true;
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

    private record Engagement(UUID bossEntityUuid, long lastHitMillis, long lastSentMillis) {}
}
