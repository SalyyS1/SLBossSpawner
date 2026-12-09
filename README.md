# SLBossSpawner

A scheduled boss spawner plugin for Paper, Purpur, and Spigot 1.21+ servers with MythicMobs integration. Supports config-driven schedule and leaderboard GUIs, an in-game admin control panel, live ActionBar combat HUD, multi-category damage/tank/support reward tiers, offline reward queuing, async YAML statistics, and PlaceholderAPI placeholders.

**Version:** 3.2.0

## Requirements

- Paper, Purpur, or Spigot 1.21.0 - 1.21.11 / 26.1+ (`api-version: 1.21`)
- Java 21
- MythicMobs 5.13.0+ (required)
- PlaceholderAPI 2.12.3+ (optional)
- MMOItems 6.10+ with MythicLib 1.7+ (optional)

## Installation

1. Place `SLBossSpawner-3.2.0.jar` in your server's `plugins/` folder.
2. Restart the server so default configuration files are extracted.
3. Edit configuration files in `plugins/SLBossSpawner/`.
4. Run `/slboss validate` and `/slboss reload`.

## Configuration Files

| File | Purpose |
|---|---|
| `config.yml` | General settings, GUI toggle, combat HUD, update checker, statistics settings |
| `menus.yml` | Layouts, titles, icons, filler panes, and lore templates for all Chest GUIs |
| `schedules.yml` | Boss spawn schedules, `enabled` flags, locations, mob pools, broadcast settings |
| `reward.yml` | Reward tiers (damage, tank, support), items, commands, and random bonus loot per boss |
| `message.yml` | English messages |
| `message-vi.yml` | Vietnamese messages |
| `statistics.yml` | Auto-generated async YAML statistics snapshot |

Set `language` in `config.yml` to `en` or `vi`. Default is `en`.

## Commands

| Command | Permission | Description |
|---|---|---|
| `/slboss` | `slboss.use` | Open Boss Schedule GUI for players (if enabled), or show help |
| `/slboss gui` / `/slboss menu` | `slboss.gui` | Open Boss Schedule and Leaderboard GUI |
| `/slboss admin` | `slboss.admin` | Open In-Game Admin Boss Control Panel GUI |
| `/slboss version` | `slboss.version` | Check installed version and Modrinth/Spigot update status |
| `/slboss reload` | `slboss.reload` | Reload all configs including `menus.yml` |
| `/slboss state forget <id>` | `slboss.state` | Release an unresolved saved boss after checking the world |
| `/slboss spawn [id]` | `slboss.spawn` | Force spawn boss(es) |
| `/slboss despawn [id]` | `slboss.despawn` | Despawn boss(es) |
| `/slboss info` | `slboss.info` | Detailed boss status |
| `/slboss list` | `slboss.info` | List all bosses |
| `/slboss validate [id]` | `slboss.validate` | Check loaded boss configuration |
| `/slboss stats [player]` | `slboss.stats` | View all-time player statistics |
| `/slboss top <metric> [period] [boss]` | `slboss.top` | View a leaderboard |

Alias: `/slbs`

## Permissions

| Permission | Default | Description |
|---|---|---|
| `slboss.use` | true | Basic command access |
| `slboss.gui` | true | Open boss schedule and leaderboard GUI |
| `slboss.admin` | op | Open admin boss control panel GUI |
| `slboss.version` | true | View plugin version and update status |
| `slboss.reload` | op | Reload configuration |
| `slboss.state` | op | Forget unresolved boss state |
| `slboss.spawn` | op | Force spawn bosses |
| `slboss.despawn` | op | Despawn bosses |
| `slboss.info` | true | View boss info and list |
| `slboss.validate` | op | Validate boss configuration |
| `slboss.stats` | true | View player statistics |
| `slboss.top` | true | View leaderboards |
| `slboss.*` | op | All permissions |

## PlaceholderAPI

Prefix: `%slbs_<bossId>.<placeholder>%`

| Placeholder | Output |
|---|---|
| `<id>.current` | Current MythicMob name or "None" |
| `<id>.next` | Time until next spawn |
| `<id>.next_formatted` | Next spawn time (HH:mm) |
| `<id>.expire` | Time until expiry |
| `<id>.status` | "Alive" or "Dead" |
| `<id>.mob` | MythicMob ID |
| `count` | Total boss count |

## Features

- **Player Schedule and Leaderboard GUI** - Config-driven Chest menu (`menus.yml`) showing live active HP, coordinates, participant count, countdown timers, reward summaries, personal statistics, and Top DPS/Tank/Support leaderboards.
- **In-Game Admin Control Panel** - Manage bosses in-game (`/slboss admin`): force-spawn or teleport (Left-Click), despawn (Right-Click), toggle schedule enabled/disabled persisted to `schedules.yml` (Shift + Left-Click), reload, and validate.
- **Live Combat ActionBar HUD** - Real-time ActionBar showing boss name, HP / max HP, player dealt damage, contribution percentage, and live DPS rank.
- **Scheduled Spawning** - Time-based scheduling with timezone support and per-boss enable toggles.
- **Damage, Tank, and Support Tracking** - Per-player combat tracking across direct hits, projectiles, pets, TNT, and area skills.
- **Tiered Rewards and Random Bonus Loot** - Commands, vanilla items, MMOItems, and Mythic drop tables per rank with weighted or independent bonus loot pools.
- **Last-Hit Bonus and Item Protection** - Killing-blow multiplier and owner-only pickup protection with configurable expiry.
- **Offline Queuing** - Pending rewards delivered automatically on player join.
- **Spawn Warnings and Death Broadcasts** - Chat, title, and bossbar countdown warnings plus death announcements.
- **Leash and Chunk Tickets** - Boss leash teleport-back and plugin chunk tickets across boss movement and restarts.
- **Async YAML Statistics** - Lightweight in-memory statistics with debounced atomic snapshots in `statistics.yml` and zero bundled SQL drivers.
- **Update Checker** - Non-blocking Modrinth v2 and optional Spiget v2 version checks with admin join notifications and `/slboss version`.

## Documentation

- [Changelog](docs/CHANGELOG.md) - Version history and recent fixes
- [Security Fixes](docs/security-fixes.md) - Security implementation details
- [Codebase Summary](docs/codebase-summary.md) - Architecture and code overview
- [Code Standards](docs/code-standards.md) - Development guidelines
- [Wiki](docs/wiki.html) - Detailed feature documentation

## Building

Maven (primary build):

```bash
MAVEN_OPTS="-Xmx768m" mvn clean package
```

Output: `target/SLBossSpawner-3.2.0.jar`

Gradle (companion build and Modrinth / GitHub publish):

```bash
./gradlew --no-daemon build
```

## Author

SalyVn
