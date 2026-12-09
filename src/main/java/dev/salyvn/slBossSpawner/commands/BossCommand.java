package dev.salyvn.slBossSpawner.commands;

import dev.salyvn.slBossSpawner.SLBossSpawner;
import dev.salyvn.slBossSpawner.boss.BossInstance;
import dev.salyvn.slBossSpawner.boss.BossConfig;
import dev.salyvn.slBossSpawner.config.ConfigValidator;
import dev.salyvn.slBossSpawner.config.MessageManager;
import dev.salyvn.slBossSpawner.utils.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

public class BossCommand implements CommandExecutor, TabCompleter {
    private final SLBossSpawner plugin;
    private final MessageManager messageManager;
    private final StatsCommandHandler statsHandler;
    private final TopCommandHandler topHandler;

    public BossCommand(SLBossSpawner plugin, MessageManager messageManager) {
        this.plugin = plugin;
        this.messageManager = messageManager;
        this.statsHandler = new StatsCommandHandler(plugin, messageManager);
        this.topHandler = new TopCommandHandler(plugin, messageManager);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player
                    && plugin.getConfigManager().isOpenGuiOnBaseCommand()
                    && player.hasPermission("slboss.gui")) {
                plugin.getGuiManager().openBossList(player, 0);
                return true;
            }
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help" -> sendHelp(sender);
            case "gui", "menu" -> {
                if (!sender.hasPermission("slboss.gui")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(messageManager.getMessage("player-only"));
                    return true;
                }
                plugin.getGuiManager().openBossList(player, 0);
            }
            case "admin" -> {
                if (!sender.hasPermission("slboss.admin")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(messageManager.getMessage("player-only"));
                    return true;
                }
                plugin.getGuiManager().openAdminPanel(player, 0);
            }
            case "version" -> {
                if (!sender.hasPermission("slboss.version")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                plugin.getUpdateChecker().sendVersionInfo(sender);
            }
            case "reload" -> {
                if (!sender.hasPermission("slboss.reload")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                sender.sendMessage(messageManager.getMessage(
                        plugin.reload() ? "reload-success" : "reload-failed"));
            }
            case "state" -> {
                if (!sender.hasPermission("slboss.state")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                if (args.length != 3 || !"forget".equalsIgnoreCase(args[1])) {
                    sender.sendMessage(messageManager.getMessage("state-forget-usage"));
                    return true;
                }
                boolean forgotten = plugin.getBossScheduler().forgetSavedBossState(args[2]);
                sender.sendMessage(messageManager.getMessage(
                        forgotten ? "state-forget-success" : "state-forget-failed",
                        Map.of("boss_id", args[2])));
            }
            case "spawn" -> {
                if (!sender.hasPermission("slboss.spawn")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }

                if (args.length < 2) {
                    int total = plugin.getBossScheduler().getAllBossInstances().size();
                    int accepted = plugin.getBossScheduler().forceSpawnAll();
                    sender.sendMessage(messageManager.getMessage("boss-spawn-summary", Map.of(
                            "accepted", Integer.toString(accepted),
                            "total", Integer.toString(total),
                            "skipped", Integer.toString(total - accepted))));
                } else {
                    String bossId = args[1];
                    boolean spawned = plugin.getBossScheduler().forceSpawn(bossId);

                    if (spawned) {
                        Map<String, String> placeholders = new HashMap<>();
                        placeholders.put("boss_id", bossId);
                        sender.sendMessage(messageManager.getMessage("boss-spawned-single", placeholders));
                    } else {
                        Map<String, String> placeholders = new HashMap<>();
                        placeholders.put("boss_id", bossId);
                        sender.sendMessage(messageManager.getMessage("boss-spawn-failed", placeholders));
                    }
                }
            }
            case "despawn" -> {
                if (!sender.hasPermission("slboss.despawn")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }

                if (args.length < 2) {
                    int total = plugin.getBossScheduler().getAllBossInstances().size();
                    int processed = plugin.getBossScheduler().despawnAll();
                    sender.sendMessage(messageManager.getMessage("boss-despawn-summary", Map.of(
                            "processed", Integer.toString(processed),
                            "total", Integer.toString(total),
                            "skipped", Integer.toString(total - processed))));
                } else {
                    String bossId = args[1];
                    boolean despawned = plugin.getBossScheduler().despawn(bossId);

                    Map<String, String> placeholders = new HashMap<>();
                    placeholders.put("boss_id", bossId);
                    sender.sendMessage(messageManager.getMessage(
                            despawned ? "boss-despawned-single" : "boss-despawn-failed",
                            placeholders));
                }
            }
            case "list" -> {
                if (!sender.hasPermission("slboss.info")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                sendList(sender);
            }
            case "validate" -> {
                if (!sender.hasPermission("slboss.validate")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                sendValidation(sender, args);
            }
            case "info" -> {
                if (!sender.hasPermission("slboss.info")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                sendInfo(sender);
            }
            case "stats" -> {
                if (!sender.hasPermission("slboss.stats")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                statsHandler.handle(sender, args);
            }
            case "top" -> {
                if (!sender.hasPermission("slboss.top")) {
                    sender.sendMessage(messageManager.getMessage("no-permission"));
                    return true;
                }
                topHandler.handle(sender, args);
            }
            default -> sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        String version = plugin.getPluginMeta().getVersion();
        sender.sendMessage(messageManager.getMessage("help-header", Map.of("version", version)));
        sender.sendMessage(messageManager.getMessage("help-usage"));
        sender.sendMessage("");
        if (sender.hasPermission("slboss.gui"))
            sender.sendMessage(messageManager.getMessage("help-gui"));
        if (sender.hasPermission("slboss.admin"))
            sender.sendMessage(messageManager.getMessage("help-admin"));
        if (sender.hasPermission("slboss.version"))
            sender.sendMessage(messageManager.getMessage("help-version"));
        if (sender.hasPermission("slboss.reload"))
            sender.sendMessage(messageManager.getMessage("help-reload"));
        if (sender.hasPermission("slboss.state"))
            sender.sendMessage(messageManager.getMessage("help-state-forget"));
        if (sender.hasPermission("slboss.spawn"))
            sender.sendMessage(messageManager.getMessage("help-spawn"));
        if (sender.hasPermission("slboss.despawn"))
            sender.sendMessage(messageManager.getMessage("help-despawn"));
        if (sender.hasPermission("slboss.info")) {
            sender.sendMessage(messageManager.getMessage("help-info"));
            sender.sendMessage(messageManager.getMessage("help-list"));
        }
        if (sender.hasPermission("slboss.validate"))
            sender.sendMessage(messageManager.getMessage("help-validate"));
        if (sender.hasPermission("slboss.stats"))
            sender.sendMessage(messageManager.getMessage("help-stats"));
        if (sender.hasPermission("slboss.top"))
            sender.sendMessage(messageManager.getMessage("help-top"));
        sender.sendMessage(messageManager.getMessage("help-help"));
        sender.sendMessage(messageManager.getMessage("help-footer"));
    }

    private void sendList(CommandSender sender) {
        Map<String, BossInstance> instances = plugin.getBossScheduler().getAllBossInstances();

        sender.sendMessage(messageManager.getMessage("list-header"));

        for (Map.Entry<String, BossInstance> entry : instances.entrySet()) {
            String bossId = entry.getKey();
            BossInstance instance = entry.getValue();

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("boss_id", bossId);
            placeholders.put("mythicmob", instance.isAlive() && instance.getCurrentMythicMobId() != null
                    ? instance.getCurrentMythicMobId()
                    : instance.getConfig().getMythicMobId());
            String status = instance.isAlive()
                ? messageManager.getRawMessage("status-alive")
                : messageManager.getRawMessage("status-dead");
            placeholders.put("status", status);

            sender.sendMessage(messageManager.getMessage("list-entry", placeholders));
        }

        sender.sendMessage(messageManager.getMessage("list-footer"));
    }

    private void sendValidation(CommandSender sender, String[] args) {
        if (args.length > 2) {
            sender.sendMessage(messageManager.getMessage("validate-usage"));
            return;
        }

        Map<String, BossConfig> configs = plugin.getScheduleManager().getAllBossConfigs();
        if (args.length == 2) {
            BossConfig config = configs.get(args[1]);
            if (config == null) {
                sender.sendMessage(messageManager.getMessage("validate-boss-not-found",
                        Map.of("boss_id", args[1])));
                return;
            }
            configs = Map.of(args[1], config);
        }

        sender.sendMessage(messageManager.getMessage("validate-header"));
        if (configs.isEmpty()) {
            sender.sendMessage(messageManager.getMessage("validate-warning",
                    Map.of("boss_id", "*", "issue", "no boss configurations are loaded")));
        } else {
            configs.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                    .forEach(entry -> sendValidationResult(sender, entry.getKey(), entry.getValue()));
        }
        sender.sendMessage(messageManager.getMessage("validate-footer"));
    }

    private void sendValidationResult(CommandSender sender, String bossId, BossConfig config) {
        List<ConfigValidator.Issue> issues = ConfigValidator.validate(config);
        if (issues.isEmpty()) {
            sender.sendMessage(messageManager.getMessage("validate-ok", Map.of("boss_id", bossId)));
            return;
        }
        for (ConfigValidator.Issue issue : issues) {
            String key = issue.severity() == ConfigValidator.Severity.ERROR
                    ? "validate-error" : "validate-warning";
            sender.sendMessage(messageManager.getMessage(key, Map.of(
                    "boss_id", bossId,
                    "issue", issue.message())));
        }
    }

    private void sendInfo(CommandSender sender) {
        Map<String, BossInstance> instances = plugin.getBossScheduler().getAllBossInstances();

        sender.sendMessage(messageManager.getMessage("info-header"));

        for (Map.Entry<String, BossInstance> entry : instances.entrySet()) {
            String bossId = entry.getKey();
            BossInstance instance = entry.getValue();

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("boss_id", bossId);

            String currentBoss = instance.isAlive()
                    ? (instance.getCurrentMythicMobId() != null
                            ? instance.getCurrentMythicMobId()
                            : instance.getConfig().getMythicMobId())
                    : "None";
            placeholders.put("current_boss", currentBoss);

            long secondsUntilNext = instance.getSecondsUntilNext();
            String nextTime = secondsUntilNext >= 0 ? TimeUtils.formatDuration(secondsUntilNext) : "N/A";
            placeholders.put("next_time", nextTime);

            String nextFormatted = instance.getNextSpawnFormatted();
            placeholders.put("next_formatted", nextFormatted);

            long secondsUntilExpire = instance.getSecondsUntilExpire();
            String expireTimeStr = secondsUntilExpire >= 0 ? TimeUtils.formatDuration(secondsUntilExpire) : "N/A";
            placeholders.put("expire_time", expireTimeStr);

            sender.sendMessage(messageManager.getMessage("info-boss-header", placeholders));
            sender.sendMessage(messageManager.getMessage("info-current", placeholders));
            sender.sendMessage(messageManager.getMessage("info-next", placeholders));
            sender.sendMessage(messageManager.getMessage("info-expire", placeholders));
        }

        sender.sendMessage(messageManager.getMessage("info-footer"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            String input = args[0].toLowerCase();

            List<String> subcommands = Arrays.asList(
                    "gui", "menu", "admin", "version", "help", "reload",
                    "state", "spawn", "despawn", "info", "list", "validate", "stats", "top");
            for (String sub : subcommands) {
                boolean visible = switch (sub) {
                    case "gui", "menu" -> sender.hasPermission("slboss.gui");
                    case "admin" -> sender.hasPermission("slboss.admin");
                    case "version" -> sender.hasPermission("slboss.version");
                    case "reload" -> sender.hasPermission("slboss.reload");
                    case "state" -> sender.hasPermission("slboss.state");
                    case "spawn" -> sender.hasPermission("slboss.spawn");
                    case "despawn" -> sender.hasPermission("slboss.despawn");
                    case "info", "list" -> sender.hasPermission("slboss.info");
                    case "validate" -> sender.hasPermission("slboss.validate");
                    case "stats" -> sender.hasPermission("slboss.stats");
                    case "top" -> sender.hasPermission("slboss.top");
                    default -> true;
                };
                if (sub.startsWith(input) && visible) {
                    completions.add(sub);
                }
            }

            return completions;
        }

        if (args[0].equalsIgnoreCase("state") && sender.hasPermission("slboss.state")) {
            if (args.length == 2) {
                return "forget".startsWith(args[1].toLowerCase())
                        ? List.of("forget") : List.of();
            }
            if (args.length == 3 && "forget".equalsIgnoreCase(args[1])) {
                return plugin.getBossScheduler().getAllBossInstances().keySet().stream()
                        .filter(id -> id.toLowerCase().startsWith(args[2].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("despawn"))) {
            String input = args[1].toLowerCase();
            return plugin.getBossScheduler().getAllBossInstances().keySet().stream()
                .filter(id -> id.toLowerCase().startsWith(input))
                .collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("validate")
                && sender.hasPermission("slboss.validate")) {
            String input = args[1].toLowerCase();
            return plugin.getScheduleManager().getAllBossConfigs().keySet().stream()
                    .filter(id -> id.toLowerCase().startsWith(input))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .collect(Collectors.toList());
        }

        if (args[0].equalsIgnoreCase("top") && args.length >= 2) {
            return topHandler.tabComplete(args);
        }

        if (args[0].equalsIgnoreCase("stats") && args.length == 2) {
            String input = args[1].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                .map(p -> p.getName())
                .filter(name -> name.toLowerCase().startsWith(input))
                .collect(Collectors.toList());
        }

        return new ArrayList<>();
    }
}
