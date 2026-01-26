package me.sunmc.fcam.commands;

import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.util.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Main command handler for AntiCam
 *
 * @author SunMC
 */
public class AntiCamCommand implements TabExecutor {

    private final AntiCam plugin;

    public AntiCamCommand(AntiCam plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("anticam.admin")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "info" -> handleInfo(sender, args);
            case "clear" -> handleClear(sender, args);
            case "debug" -> handleDebug(sender);
            case "stats" -> handleStats(sender);
            default -> sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(@NotNull CommandSender sender) {
        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("  AntiCam Commands", NamedTextColor.GOLD, TextDecoration.BOLD));
        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("  /anticam reload", NamedTextColor.YELLOW)
                .append(Component.text(" - Reload configuration", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("  /anticam info <player>", NamedTextColor.YELLOW)
                .append(Component.text(" - View player info", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("  /anticam clear <player>", NamedTextColor.YELLOW)
                .append(Component.text(" - Clear player violations", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("  /anticam debug", NamedTextColor.YELLOW)
                .append(Component.text(" - Toggle debug mode", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("  /anticam stats", NamedTextColor.YELLOW)
                .append(Component.text(" - View plugin statistics", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
    }

    private void handleReload(@NotNull CommandSender sender) {
        plugin.getConfigManager().reload();
        sender.sendMessage(Component.text("✓ ", NamedTextColor.GREEN)
                .append(Component.text("Configuration reloaded successfully!", NamedTextColor.GRAY)));
    }

    private void handleInfo(CommandSender sender, String @NotNull [] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /anticam info <player>", NamedTextColor.RED));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return;
        }

        UUID uuid = target.getUniqueId();
        PlayerData data = plugin.getDetectionManager().getPlayerData(uuid);
        int violations = plugin.getViolationManager().getViolations(uuid);

        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("  Player Info: ", NamedTextColor.GOLD)
                .append(Component.text(target.getName(), NamedTextColor.YELLOW)));
        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));

        if (data != null) {
            sender.sendMessage(Component.text("  Position: ", NamedTextColor.GRAY)
                    .append(Component.text(String.format("%.1f, %.1f, %.1f", data.getX(), data.getY(), data.getZ()), NamedTextColor.WHITE)));
            sender.sendMessage(Component.text("  Bypass: ", NamedTextColor.GRAY)
                    .append(Component.text(data.isBypass() ? "Yes" : "No", data.isBypass() ? NamedTextColor.GREEN : NamedTextColor.RED)));
        }

        sender.sendMessage(Component.text("  Violations: ", NamedTextColor.GRAY)
                .append(Component.text(violations + "/" + plugin.getConfigManager().getViolationThreshold(),
                        violations > 0 ? NamedTextColor.RED : NamedTextColor.GREEN)));
        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
    }

    private void handleClear(CommandSender sender, String @NotNull [] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /anticam clear <player>", NamedTextColor.RED));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found!", NamedTextColor.RED));
            return;
        }

        plugin.getViolationManager().clearViolations(target.getUniqueId());
        sender.sendMessage(Component.text("✓ ", NamedTextColor.GREEN)
                .append(Component.text("Cleared violations for ", NamedTextColor.GRAY))
                .append(Component.text(target.getName(), NamedTextColor.YELLOW)));
    }

    private void handleDebug(@NotNull CommandSender sender) {
        boolean currentDebug = plugin.getConfigManager().isDebugMode();
        plugin.getConfig().set("settings.debug-mode", !currentDebug);
        plugin.saveConfig();
        plugin.getConfigManager().reload();

        sender.sendMessage(Component.text("✓ ", NamedTextColor.GREEN)
                .append(Component.text("Debug mode ", NamedTextColor.GRAY))
                .append(Component.text(!currentDebug ? "enabled" : "disabled",
                        !currentDebug ? NamedTextColor.GREEN : NamedTextColor.RED)));
    }

    private void handleStats(@NotNull CommandSender sender) {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        long maxMemory = runtime.maxMemory() / 1024 / 1024;

        int threadCount = Thread.activeCount();
        int onlinePlayers = Bukkit.getOnlinePlayers().size();

        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("  AntiCam Statistics", NamedTextColor.GOLD, TextDecoration.BOLD));
        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("  Version: ", NamedTextColor.GRAY)
                .append(Component.text("1.0.0", NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  Online Players: ", NamedTextColor.GRAY)
                .append(Component.text(String.valueOf(onlinePlayers), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  Active Threads: ", NamedTextColor.GRAY)
                .append(Component.text(String.valueOf(threadCount), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  Memory Usage: ", NamedTextColor.GRAY)
                .append(Component.text(usedMemory + "MB / " + maxMemory + "MB", NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  Async Processing: ", NamedTextColor.GRAY)
                .append(Component.text(plugin.getConfigManager().isAsyncProcessing() ? "Enabled" : "Disabled",
                        plugin.getConfigManager().isAsyncProcessing() ? NamedTextColor.GREEN : NamedTextColor.RED)));

        // Cache stats
        if (plugin.getPlayerDataCache() != null) {
            final var cacheStats = plugin.getPlayerDataCache().getStats();
            sender.sendMessage(Component.text("  Cache Hit Rate: ", NamedTextColor.GRAY)
                    .append(Component.text(String.format("%.2f%%", cacheStats.hitRate() * 100), NamedTextColor.WHITE)));
        }

        sender.sendMessage(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String @NotNull [] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("reload");
            completions.add("info");
            completions.add("clear");
            completions.add("debug");
            completions.add("stats");
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("clear"))) {
            Bukkit.getOnlinePlayers().forEach(p -> completions.add(p.getName()));
        }

        return completions.stream()
                .filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase()))
                .toList();
    }
}