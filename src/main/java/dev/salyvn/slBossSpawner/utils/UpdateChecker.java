package dev.salyvn.slBossSpawner.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.salyvn.slBossSpawner.SLBossSpawner;
import dev.salyvn.slBossSpawner.config.ConfigManager;
import dev.salyvn.slBossSpawner.config.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Asynchronous update checker against Modrinth v2 and optional Spiget v2 APIs.
 * All network I/O runs off the server thread.
 */
public class UpdateChecker implements Listener {
    private static final String MODRINTH_API_TEMPLATE = "https://api.modrinth.com/v2/project/%s/version";
    private static final String MODRINTH_URL_TEMPLATE = "https://modrinth.com/plugin/%s";
    private static final String SPIGET_API_TEMPLATE = "https://api.spiget.org/v2/resources/%d/versions/latest";
    private static final String SPIGOT_URL_TEMPLATE = "https://www.spigotmc.org/resources/%d/";

    private final SLBossSpawner plugin;
    private final HttpClient httpClient;
    private volatile UpdateStatus status;

    public UpdateChecker(SLBossSpawner plugin) {
        this.plugin = plugin;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.status = UpdateStatus.pending(plugin.getPluginMeta().getVersion());
    }

    public void checkAsync() {
        ConfigManager cfg = plugin.getConfigManager();
        String currentVersion = plugin.getPluginMeta().getVersion();
        if (!cfg.isUpdateCheckerEnabled()) {
            this.status = UpdateStatus.disabled(currentVersion);
            return;
        }

        String modrinthId = cfg.getModrinthProjectId();
        int spigotId = cfg.getSpigotResourceId();
        this.status = UpdateStatus.pending(currentVersion);

        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            UpdateResult result = null;
            if (modrinthId != null && !modrinthId.isBlank()) {
                result = fetchModrinthLatest(modrinthId, currentVersion);
            }
            if (result == null && spigotId > 0) {
                result = fetchSpigetLatest(spigotId, currentVersion);
            }

            if (result == null) {
                this.status = UpdateStatus.failed(currentVersion);
                plugin.debug("Update check did not receive a valid version response.");
                return;
            }

            boolean outdated = isNewerVersion(result.version(), currentVersion);
            this.status = new UpdateStatus(
                    currentVersion,
                    result.version(),
                    result.source(),
                    result.url(),
                    true,
                    outdated,
                    true,
                    false
            );

            if (outdated) {
                plugin.getLogger().info("A new SLBossSpawner version is available: v"
                        + result.version() + " (installed: v" + currentVersion + "). Download: " + result.url());
            } else {
                plugin.getLogger().info("SLBossSpawner is up to date (v" + currentVersion
                        + ", latest via " + result.source() + ": v" + result.version() + ").");
            }
        });
    }

    private UpdateResult fetchModrinthLatest(String projectId, String currentVersion) {
        try {
            String apiUrl = String.format(MODRINTH_API_TEMPLATE, projectId);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", "SLBossSpawner/" + currentVersion + " (https://modrinth.com/plugin/" + projectId + ")")
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null || response.body().isBlank()) {
                return null;
            }

            JsonElement root = JsonParser.parseString(response.body());
            if (!root.isJsonArray()) return null;
            JsonArray versions = root.getAsJsonArray();
            if (versions.isEmpty()) return null;

            for (JsonElement element : versions) {
                if (!element.isJsonObject()) continue;
                JsonObject obj = element.getAsJsonObject();
                String versionType = obj.has("version_type") && !obj.get("version_type").isJsonNull()
                        ? obj.get("version_type").getAsString()
                        : "release";
                if (!"release".equalsIgnoreCase(versionType) && versions.size() > 1) {
                    continue;
                }
                if (obj.has("version_number") && !obj.get("version_number").isJsonNull()) {
                    String latest = obj.get("version_number").getAsString().trim();
                    if (!latest.isEmpty()) {
                        return new UpdateResult(latest, "Modrinth", String.format(MODRINTH_URL_TEMPLATE, projectId));
                    }
                }
            }

            // Fallback to first version entry if all versions are beta/alpha.
            JsonObject first = versions.get(0).getAsJsonObject();
            if (first.has("version_number") && !first.get("version_number").isJsonNull()) {
                String latest = first.get("version_number").getAsString().trim();
                if (!latest.isEmpty()) {
                    return new UpdateResult(latest, "Modrinth", String.format(MODRINTH_URL_TEMPLATE, projectId));
                }
            }
        } catch (Exception e) {
            plugin.debug("Modrinth update check failed: " + e.getMessage());
        }
        return null;
    }

    private UpdateResult fetchSpigetLatest(int resourceId, String currentVersion) {
        try {
            String apiUrl = String.format(SPIGET_API_TEMPLATE, resourceId);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", "SLBossSpawner/" + currentVersion)
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null || response.body().isBlank()) {
                return null;
            }

            JsonElement root = JsonParser.parseString(response.body());
            if (!root.isJsonObject()) return null;
            JsonObject obj = root.getAsJsonObject();
            if (obj.has("name") && !obj.get("name").isJsonNull()) {
                String latest = obj.get("name").getAsString().trim();
                if (!latest.isEmpty()) {
                    return new UpdateResult(latest, "SpigotMC", String.format(SPIGOT_URL_TEMPLATE, resourceId));
                }
            }
        } catch (Exception e) {
            plugin.debug("Spiget update check failed: " + e.getMessage());
        }
        return null;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!plugin.getConfigManager().isNotifyAdminsOnJoin()) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("slboss.reload") && !player.hasPermission("slboss.admin")) {
            return;
        }

        UpdateStatus current = this.status;
        if (!current.checked() || !current.updateAvailable()) {
            return;
        }

        player.getScheduler().runDelayed(plugin, task -> {
            if (!player.isOnline()) return;
            MessageManager mm = plugin.getMessageManager();
            player.sendMessage(mm.getMessage("update-available-join", Map.of(
                    "current", current.currentVersion(),
                    "latest", current.latestVersion(),
                    "url", current.downloadUrl()
            )));
        }, null, 40L);
    }

    public void sendVersionInfo(CommandSender sender) {
        MessageManager mm = plugin.getMessageManager();
        UpdateStatus current = this.status;

        sender.sendMessage(mm.getMessage("version-header"));
        sender.sendMessage(mm.getMessage("version-current", Map.of("current", current.currentVersion())));

        if (!current.enabled()) {
            sender.sendMessage(mm.getMessage("version-check-disabled"));
        } else if (!current.checked() || current.failed()) {
            sender.sendMessage(mm.getMessage("version-check-pending"));
        } else if (current.updateAvailable()) {
            sender.sendMessage(mm.getMessage("version-latest-outdated", Map.of(
                    "latest", current.latestVersion(),
                    "source", current.source()
            )));
            sender.sendMessage(mm.getMessage("version-download", Map.of("url", current.downloadUrl())));
        } else {
            sender.sendMessage(mm.getMessage("version-latest-uptodate", Map.of(
                    "latest", current.latestVersion(),
                    "source", current.source()
            )));
            if (current.downloadUrl() != null && !current.downloadUrl().isBlank()) {
                sender.sendMessage(mm.getMessage("version-download", Map.of("url", current.downloadUrl())));
            }
        }

        sender.sendMessage(mm.getMessage("version-footer"));
    }

    public UpdateStatus getStatus() {
        return status;
    }

    static boolean isNewerVersion(String remoteVersion, String localVersion) {
        int[] remote = parseSemver(remoteVersion);
        int[] local = parseSemver(localVersion);
        int length = Math.max(remote.length, local.length);
        for (int i = 0; i < length; i++) {
            int r = i < remote.length ? remote[i] : 0;
            int l = i < local.length ? local[i] : 0;
            if (r != l) {
                return r > l;
            }
        }
        return false;
    }

    private static int[] parseSemver(String raw) {
        if (raw == null || raw.isBlank()) return new int[]{0};
        String cleaned = raw.trim();
        if (cleaned.startsWith("v") || cleaned.startsWith("V")) {
            cleaned = cleaned.substring(1);
        }
        int dash = cleaned.indexOf('-');
        if (dash >= 0) {
            cleaned = cleaned.substring(0, dash);
        }
        String[] parts = cleaned.split("\\.");
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String digits = parts[i].replaceAll("[^0-9]", "");
            try {
                numbers[i] = digits.isEmpty() ? 0 : Integer.parseInt(digits);
            } catch (NumberFormatException ignored) {
                numbers[i] = 0;
            }
        }
        return numbers;
    }

    private record UpdateResult(String version, String source, String url) {}

    public record UpdateStatus(
            String currentVersion,
            String latestVersion,
            String source,
            String downloadUrl,
            boolean enabled,
            boolean updateAvailable,
            boolean checked,
            boolean failed
    ) {
        static UpdateStatus pending(String current) {
            return new UpdateStatus(current, "", "", "", true, false, false, false);
        }

        static UpdateStatus disabled(String current) {
            return new UpdateStatus(current, "", "", "", false, false, false, false);
        }

        static UpdateStatus failed(String current) {
            return new UpdateStatus(current, "", "", "", true, false, false, true);
        }
    }
}
