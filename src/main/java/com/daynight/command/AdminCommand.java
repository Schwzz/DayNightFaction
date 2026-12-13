package com.daynight.command;

import com.daynight.DayNightPlugin;
import com.daynight.event.ServerEventManager;
import com.daynight.faction.Faction;
import com.daynight.inventory.impl.ChoiceGUI;
import com.daynight.stats.PlayerStats;
import com.daynight.region.Sanctuary;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class AdminCommand implements CommandExecutor, TabCompleter {
    private static final String PREFIX = ChatColor.GOLD + "[DNF] " + ChatColor.RESET;
    private static final String PERM = "daynightfactions.admin";

    private final DayNightPlugin plugin;

    public AdminCommand(DayNightPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0) {
            if (args[0].equalsIgnoreCase("info")) {
                handleInfo(sender);
                return true;
            }
            if (args[0].equalsIgnoreCase("stats")) {
                handleStats(sender, args);
                return true;
            }
            if (args[0].equalsIgnoreCase("top")) {
                handleTop(sender, args);
                return true;
            }
        }

        if (!sender.hasPermission(PERM)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "changefaction":
                handleChangeFaction(sender, args);
                break;
            case "reset":
                handleReset(sender, args);
                break;
            case "reload":
                handleReload(sender);
                break;
            case "off":
                handleExempt(sender, args, true);
                break;
            case "on":
                handleExempt(sender, args, false);
                break;
            case "status":
                handleStatus(sender, args);
                break;
            case "light":
                handleLight(sender, args);
                break;
            case "sanctuary":
                handleSanctuary(sender, args);
                break;
            case "balance":
                handleBalance(sender);
                break;
            case "event":
                handleEvent(sender, args);
                break;
            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void handleChangeFaction(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf changefaction <player> <sun/night>");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Player '" + args[1] + "' is not online.");
            return;
        }

        Faction faction;
        switch (args[2].toLowerCase()) {
            case "sun":
            case "sun_seeker":
            case "sunseeker":
                faction = Faction.SUN_SEEKER;
                break;
            case "night":
            case "night_stalker":
            case "nightstalker":
                faction = Faction.NIGHT_STALKER;
                break;
            default:
                sender.sendMessage(PREFIX + ChatColor.RED + "Invalid faction. Use 'sun' or 'night'.");
                return;
        }

        this.plugin.getFactionManager().setFaction(target.getUniqueId(), faction);
        this.plugin.getGameTask().resetScale(target.getUniqueId());

        String factionDisplay = faction == Faction.SUN_SEEKER
                ? ChatColor.YELLOW + "☀ Sun-Seeker"
                : ChatColor.DARK_PURPLE + "🌙 Night-Stalker";

        sender.sendMessage(PREFIX + ChatColor.GREEN + "Set " + target.getName() + "'s faction to " + factionDisplay + ChatColor.GREEN + ".");
        target.sendMessage(PREFIX + "Your faction has been changed to " + factionDisplay + ChatColor.RESET + " by an admin.");
    }

    private void handleReset(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf reset <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Player '" + args[1] + "' is not online.");
            return;
        }

        this.plugin.getFactionManager().removeFaction(target.getUniqueId());
        this.plugin.getGameTask().resetScale(target.getUniqueId());

        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
            ChoiceGUI gui = new ChoiceGUI(this.plugin);
            this.plugin.getGuiManager().openGUI(gui, target);
        }, 1L);

        sender.sendMessage(PREFIX + ChatColor.GREEN + "Reset " + target.getName() + "'s faction. They will now see the selection screen.");
        target.sendMessage(PREFIX + ChatColor.YELLOW + "Your faction has been reset by an admin. Please choose a new faction.");
    }

    private void handleReload(CommandSender sender) {
        this.plugin.getConfigManager().reload();
        sender.sendMessage(PREFIX + ChatColor.GREEN + "Configuration reloaded successfully.");
    }

    private void handleExempt(CommandSender sender, String[] args, boolean exempt) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf " + args[0].toLowerCase() + " <player>" + (exempt ? " [duration]" : ""));
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Player '" + args[1] + "' is not online.");
            return;
        }
        if (exempt) {
            long durationMillis = 0L;
            if (args.length >= 3) {
                durationMillis = parseDurationMillis(args[2]);
                if (durationMillis <= 0L) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Invalid duration. Use a number followed by s, m, h, or d (example: 30m).");
                    return;
                }
            }
            this.plugin.getFactionManager().exempt(target.getUniqueId(), durationMillis);
            this.plugin.getGameTask().resetScale(target.getUniqueId());
            for (org.bukkit.potion.PotionEffect effect : target.getActivePotionEffects()) {
                target.removePotionEffect(effect.getType());
            }
            String durationText = durationMillis > 0L ? " for " + formatDuration(durationMillis) : " permanently";
            sender.sendMessage(PREFIX + ChatColor.GREEN + target.getName() + " is now exempt from all faction mechanics" + durationText + ".");
            target.sendMessage(PREFIX + ChatColor.GRAY + "You have been exempted from faction mechanics by an admin" + durationText + ".");
        } else {
            this.plugin.getFactionManager().unexempt(target.getUniqueId());
            sender.sendMessage(PREFIX + ChatColor.GREEN + target.getName() + "'s faction mechanics have been re-enabled.");
            target.sendMessage(PREFIX + ChatColor.YELLOW + "Your faction mechanics have been re-enabled by an admin.");
        }
    }

    private void handleInfo(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Only players can use this command.");
            return;
        }
        sendStatus(sender, (Player) sender);
    }

    private void handleStatus(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf status <player>");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Player '" + args[1] + "' is not online.");
            return;
        }
        sendStatus(sender, target);
    }

    private void handleLight(CommandSender sender, String[] args) {
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayer(args[1]);
        } else if (sender instanceof Player) {
            target = (Player) sender;
        } else {
            sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf light <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Player not found online.");
            return;
        }
        int raw = this.plugin.getGameTask().getRawLightValue(target);
        int effective = this.plugin.getGameTask().getEffectiveLightValue(target);
        int threshold = this.plugin.getConfigManager().getLightThreshold();
        Faction faction = this.plugin.getFactionManager().getFaction(target.getUniqueId());
        boolean danger = this.plugin.getGameTask().isInDanger(target);
        Sanctuary sanctuary = this.plugin.getSanctuaryManager().findAt(target.getLocation());
        sender.sendMessage(ChatColor.GOLD + "--- Light Diagnostic: " + target.getName() + " ---");
        sender.sendMessage(ChatColor.YELLOW + "World: " + ChatColor.WHITE + target.getWorld().getName());
        sender.sendMessage(ChatColor.YELLOW + "Mode: " + ChatColor.WHITE + this.plugin.getConfigManager().getLightDetectionMode());
        sender.sendMessage(ChatColor.YELLOW + "Measured light: " + ChatColor.WHITE + raw + "/15"
                + (effective == raw ? "" : " (event-adjusted: " + effective + "/15)"));
        sender.sendMessage(ChatColor.YELLOW + "Threshold: " + ChatColor.WHITE + threshold + "/15");
        sender.sendMessage(ChatColor.YELLOW + "Faction: " + ChatColor.WHITE + (faction == null ? "None" : faction.name()));
        sender.sendMessage(ChatColor.YELLOW + "Mechanics: " + (this.plugin.getFactionManager().isExempted(target.getUniqueId())
                ? ChatColor.GRAY + "Exempt" : this.plugin.getGameTask().getGraceSeconds(target.getUniqueId()) > 0
                ? ChatColor.AQUA + "Grace period" : sanctuary != null ? ChatColor.GREEN + "Sanctuary: " + sanctuary.getName()
                : this.plugin.getEventManager().isNeutral() ? ChatColor.AQUA + "Neutral event"
                : danger ? ChatColor.RED + "In danger" : ChatColor.GREEN + "Safe"));
    }

    private void handleSanctuary(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + ChatColor.YELLOW + "Usage: /dnf sanctuary <add <name> <radius>|remove <name>|list>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "add":
                if (!(sender instanceof Player) || args.length < 4) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf sanctuary add <name> <radius> (in-game only)");
                    return;
                }
                double radius;
                try {
                    radius = Double.parseDouble(args[3]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Radius must be a positive number.");
                    return;
                }
                if (!this.plugin.getSanctuaryManager().create(args[2], ((Player) sender).getLocation(), radius)) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Could not create sanctuary. Check the name and radius, or remove the existing sanctuary first.");
                    return;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Created sanctuary '" + args[2] + "' with radius " + radius + " blocks.");
                break;
            case "remove":
                if (args.length < 3 || !this.plugin.getSanctuaryManager().remove(args[2])) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf sanctuary remove <name> (sanctuary not found)");
                    return;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Removed sanctuary '" + args[2] + "'.");
                break;
            case "list":
                sender.sendMessage(ChatColor.GOLD + "--- Sanctuaries ---");
                if (this.plugin.getSanctuaryManager().getSanctuaries().isEmpty()) {
                    sender.sendMessage(ChatColor.GRAY + "No sanctuaries have been created.");
                    return;
                }
                for (Sanctuary sanctuary : this.plugin.getSanctuaryManager().getSanctuaries()) {
                    sender.sendMessage(ChatColor.YELLOW + sanctuary.getName() + ChatColor.GRAY + " — "
                            + sanctuary.getWorldName() + " @ " + (int) sanctuary.getX() + ", "
                            + (int) sanctuary.getY() + ", " + (int) sanctuary.getZ()
                            + " (radius " + sanctuary.getRadius() + ")");
                }
                break;
            default:
                sender.sendMessage(PREFIX + ChatColor.YELLOW + "Usage: /dnf sanctuary <add <name> <radius>|remove <name>|list>");
        }
    }

    private void handleBalance(CommandSender sender) {
        int sun = this.plugin.getFactionManager().getFactionCount(Faction.SUN_SEEKER);
        int night = this.plugin.getFactionManager().getFactionCount(Faction.NIGHT_STALKER);
        sender.sendMessage(ChatColor.GOLD + "--- Faction Balance ---");
        sender.sendMessage(ChatColor.YELLOW + "Sun-Seekers: " + ChatColor.WHITE + sun);
        sender.sendMessage(ChatColor.YELLOW + "Night-Stalkers: " + ChatColor.WHITE + night);
        sender.sendMessage(ChatColor.YELLOW + "Maximum difference: " + ChatColor.WHITE
                + this.plugin.getConfigManager().getFactionBalanceMaxDifference() + " ("
                + this.plugin.getConfigManager().getFactionBalanceMode() + ")");
    }

    private void handleEvent(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + ChatColor.YELLOW + "Usage: /dnf event <start <eternal_night|solar_surge|neutral> <duration>|stop|status>");
            return;
        }
        ServerEventManager manager = this.plugin.getEventManager();
        switch (args[1].toLowerCase()) {
            case "start":
                if (args.length < 4) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf event start <eternal_night|solar_surge|neutral> <duration>");
                    return;
                }
                ServerEventManager.EventType eventType;
                try {
                    eventType = ServerEventManager.EventType.valueOf(args[2].toUpperCase());
                } catch (IllegalArgumentException e) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Unknown event. Choose eternal_night, solar_surge, or neutral.");
                    return;
                }
                long duration = parseDurationMillis(args[3]);
                if (duration <= 0L || !manager.start(eventType, duration)) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Invalid duration. Use a number followed by s, m, h, or d (example: 30m).");
                    return;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Started " + eventType.getDisplayName() + ".");
                break;
            case "stop":
                sender.sendMessage(PREFIX + (manager.stop() ? ChatColor.GREEN + "Stopped the active event." : ChatColor.RED + "No event is active."));
                break;
            case "status":
                if (manager.getActiveEvent() == null) {
                    sender.sendMessage(PREFIX + ChatColor.GRAY + "No server-wide event is active.");
                } else {
                    sender.sendMessage(PREFIX + ChatColor.YELLOW + manager.getActiveEvent().getDisplayName()
                            + " is active for " + formatDuration(manager.getRemainingMillis()) + ".");
                }
                break;
            default:
                sender.sendMessage(PREFIX + ChatColor.YELLOW + "Usage: /dnf event <start <eternal_night|solar_surge|neutral> <duration>|stop|status>");
        }
    }

    private void handleStats(CommandSender sender, String[] args) {
        if (!(sender instanceof Player) && args.length < 2) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /dnf stats <player>");
            return;
        }
        UUID uuid;
        String name;
        if (args.length >= 2) {
            if (!(sender instanceof Player) || sender.hasPermission(PERM)) {
                org.bukkit.OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                uuid = target.getUniqueId();
                name = target.getName() == null ? args[1] : target.getName();
            } else {
                sender.sendMessage(PREFIX + ChatColor.RED + "You may only view your own stats.");
                return;
            }
        } else {
            Player player = (Player) sender;
            uuid = player.getUniqueId();
            name = player.getName();
        }
        PlayerStats stats = this.plugin.getStatsManager().getStats(uuid);
        sender.sendMessage(ChatColor.GOLD + "--- DayNightFactions Stats: " + name + " ---");
        sender.sendMessage(ChatColor.YELLOW + "Safe time: " + ChatColor.WHITE + formatElapsedDuration(stats.getSafeSeconds() * 1000L));
        sender.sendMessage(ChatColor.YELLOW + "Danger time: " + ChatColor.WHITE + formatElapsedDuration(stats.getDangerSeconds() * 1000L));
        sender.sendMessage(ChatColor.YELLOW + "Escapes: " + ChatColor.WHITE + stats.getEscapes());
        sender.sendMessage(ChatColor.YELLOW + "Best danger streak: " + ChatColor.WHITE + formatElapsedDuration(stats.getBestDangerStreak() * 1000L));
    }

    private void handleTop(CommandSender sender, String[] args) {
        String category = args.length >= 2 ? args[1].toLowerCase() : "safe";
        if (!Arrays.asList("safe", "danger", "escapes", "streak").contains(category)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Choose a category: safe, danger, escapes, or streak.");
            return;
        }
        List<Map.Entry<UUID, PlayerStats>> leaderboard = this.plugin.getStatsManager().getLeaderboard(category, 10);
        sender.sendMessage(ChatColor.GOLD + "--- Top 10: " + category + " ---");
        if (leaderboard.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "No stats have been recorded yet.");
            return;
        }
        int rank = 1;
        for (Map.Entry<UUID, PlayerStats> entry : leaderboard) {
            String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();
            if (name == null) name = entry.getKey().toString().substring(0, 8);
            long value = this.plugin.getStatsManager().valueFor(entry.getValue(), category);
            sender.sendMessage(ChatColor.YELLOW + "#" + rank++ + " " + name + ChatColor.GRAY + " — "
                    + (category.equals("escapes") ? value + " escapes" : formatElapsedDuration(value * 1000L)));
        }
    }

    private String formatElapsedDuration(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long remainder = seconds % 60L;
        if (hours > 0L) return hours + "h " + minutes + "m";
        if (minutes > 0L) return minutes + "m " + remainder + "s";
        return remainder + "s";
    }

    private void sendStatus(CommandSender sender, Player target) {
        java.util.UUID uuid = target.getUniqueId();
        sender.sendMessage(ChatColor.GOLD + "--- DayNightFactions Status: " + target.getName() + " ---");
        if (this.plugin.getFactionManager().isExempted(uuid)) {
            long remaining = this.plugin.getFactionManager().getExemptionRemainingMillis(uuid);
            sender.sendMessage(ChatColor.YELLOW + "Mechanics: " + ChatColor.GRAY + "Exempted"
                    + (remaining < 0L ? " permanently" : " (" + formatDuration(remaining) + " remaining)"));
            return;
        }
        if (!this.plugin.getFactionManager().hasFaction(uuid)) {
            sender.sendMessage(ChatColor.YELLOW + "Faction: " + ChatColor.GRAY + "Not selected");
            return;
        }
        Faction faction = this.plugin.getFactionManager().getFaction(uuid);
        String factionDisplay = faction == Faction.SUN_SEEKER
                ? ChatColor.YELLOW + "☀ Sun-Seeker"
                : ChatColor.DARK_PURPLE + "🌙 Night-Stalker";
        int grace = this.plugin.getGameTask().getGraceSeconds(uuid);
        sender.sendMessage(ChatColor.YELLOW + "Faction: " + factionDisplay);
        sender.sendMessage(ChatColor.YELLOW + "State: " + (grace > 0
                ? ChatColor.AQUA + "Grace period (" + grace + "s remaining)"
                : this.plugin.getGameTask().isInDanger(target) ? ChatColor.RED + "In danger"
                : ChatColor.GREEN + "Safe"));
        sender.sendMessage(ChatColor.YELLOW + "Danger time: " + ChatColor.WHITE
                + this.plugin.getGameTask().getDangerSeconds(uuid) + "s");
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "--- DayNightFactions Commands ---");
        sender.sendMessage(ChatColor.YELLOW + "/dnf info" + ChatColor.GRAY + " - View your faction state.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf stats [player]" + ChatColor.GRAY + " - View persistent survival stats.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf top [safe|danger|escapes|streak]" + ChatColor.GRAY + " - View a leaderboard.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf light [player]" + ChatColor.GRAY + " - Diagnose measured light. (admin)");
        sender.sendMessage(ChatColor.YELLOW + "/dnf sanctuary <add|remove|list> ..." + ChatColor.GRAY + " - Manage safe areas. (admin)");
        sender.sendMessage(ChatColor.YELLOW + "/dnf balance" + ChatColor.GRAY + " - View faction population counts. (admin)");
        sender.sendMessage(ChatColor.YELLOW + "/dnf event <start|stop|status> ..." + ChatColor.GRAY + " - Manage timed events. (admin)");
        sender.sendMessage(ChatColor.YELLOW + "/dnf changefaction <player> <sun/night>" + ChatColor.GRAY + " - Set a player's faction.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf reset <player>" + ChatColor.GRAY + " - Reset a player's faction choice.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf reload" + ChatColor.GRAY + " - Reload the config.yml.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf off <player> [duration]" + ChatColor.GRAY + " - Exempt a player (example: 30m). ");
        sender.sendMessage(ChatColor.YELLOW + "/dnf on <player>" + ChatColor.GRAY + " - Re-enable faction mechanics for a player.");
        sender.sendMessage(ChatColor.YELLOW + "/dnf status <player>" + ChatColor.GRAY + " - View a player's faction state.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("changefaction", "reset", "reload", "off", "on", "status", "info",
                            "light", "sanctuary", "balance", "event", "stats", "top").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("top")) {
            return Arrays.asList("safe", "danger", "escapes", "streak").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase())).collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("sanctuary")) {
            return Arrays.asList("add", "remove", "list").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase())).collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("event")) {
            return Arrays.asList("start", "stop", "status").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase())).collect(Collectors.toList());
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("changefaction") || args[0].equalsIgnoreCase("reset")
                || args[0].equalsIgnoreCase("off") || args[0].equalsIgnoreCase("on")
                || args[0].equalsIgnoreCase("status") || args[0].equalsIgnoreCase("light")
                || args[0].equalsIgnoreCase("stats"))) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("changefaction")) {
            return Arrays.asList("sun", "night").stream()
                    .filter(s -> s.startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("sanctuary")
                && args[1].equalsIgnoreCase("remove")) {
            return this.plugin.getSanctuaryManager().getSanctuaries().stream()
                    .map(Sanctuary::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("event") && args[1].equalsIgnoreCase("start")) {
            return Arrays.asList("eternal_night", "solar_surge", "neutral").stream()
                    .filter(name -> name.startsWith(args[2].toLowerCase())).collect(Collectors.toList());
        }

        return Collections.emptyList();
    }

    private long parseDurationMillis(String input) {
        if (input.length() < 2) {
            return 0L;
        }
        char unit = Character.toLowerCase(input.charAt(input.length() - 1));
        long multiplier;
        switch (unit) {
            case 's': multiplier = 1000L; break;
            case 'm': multiplier = 60_000L; break;
            case 'h': multiplier = 3_600_000L; break;
            case 'd': multiplier = 86_400_000L; break;
            default: return 0L;
        }
        try {
            return Math.multiplyExact(Long.parseLong(input.substring(0, input.length() - 1)), multiplier);
        } catch (NumberFormatException | ArithmeticException ignored) {
            return 0L;
        }
    }

    private String formatDuration(long millis) {
        long totalSeconds = Math.max(1L, (millis + 999L) / 1000L);
        if (totalSeconds >= 86_400L) return (totalSeconds / 86_400L) + "d";
        if (totalSeconds >= 3_600L) return (totalSeconds / 3_600L) + "h";
        if (totalSeconds >= 60L) return (totalSeconds / 60L) + "m";
        return totalSeconds + "s";
    }
}