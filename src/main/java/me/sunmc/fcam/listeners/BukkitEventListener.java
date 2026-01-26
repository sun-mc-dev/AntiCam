package me.sunmc.fcam.listeners;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.cache.PlayerDataCache;
import me.sunmc.fcam.util.PlayerData;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Handles Bukkit events for player tracking
 * <p>
 * Responsibilities:
 * - Initialize player data on join
 * - Cleanup on quit
 * - Update position on teleport/respawn
 * - Handle permission changes
 *
 * @author SunMC
 * @since 1.0.0
 */
public final class BukkitEventListener implements Listener {

    private final AntiCam plugin;
    private final PlayerDataCache cache;

    public BukkitEventListener(@NotNull AntiCam plugin) {
        this.plugin = plugin;
        this.cache = plugin.getPlayerDataCache();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(@NotNull PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        final UUID uuid = player.getUniqueId();
        final boolean bypass = player.hasPermission("anticam.bypass");

        // Initialize player data
        final PlayerData data = cache.get(uuid, bypass);

        // Set initial position
        final Location loc = player.getLocation();
        data.updatePosition(loc.getX(), loc.getY(), loc.getZ());
        data.updateRotation((float) loc.getYaw(), (float) loc.getPitch());

        plugin.getLogger().fine("Initialized data for player: " + player.getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(@NotNull PlayerQuitEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();

        // Clear violations
        plugin.getViolationManager().clearViolations(uuid);

        // Invalidate cache entry (will expire naturally, but this is cleaner)
        cache.invalidate(uuid);

        plugin.getLogger().fine("Cleaned up data for player: " + event.getPlayer().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleport(@NotNull PlayerTeleportEvent event) {
        final Player player = event.getPlayer();
        final PlayerData data = cache.getIfPresent(player.getUniqueId());

        if (data != null) {
            final Location to = event.getTo();
            data.updatePosition(to.getX(), to.getY(), to.getZ());
            data.markTeleport(); // Mark as legitimate teleport
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(@NotNull PlayerPostRespawnEvent event) {
        final Player player = event.getPlayer();
        final PlayerData data = cache.getIfPresent(player.getUniqueId());

        if (data != null) {
            final Location loc = event.getRespawnedLocation();
            data.updatePosition(loc.getX(), loc.getY(), loc.getZ());
            data.markTeleport(); // Mark as legitimate position change
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(@NotNull PlayerChangedWorldEvent event) {
        final Player player = event.getPlayer();
        final PlayerData data = cache.getIfPresent(player.getUniqueId());

        if (data != null) {
            final Location loc = player.getLocation();
            data.updatePosition(loc.getX(), loc.getY(), loc.getZ());
            data.markTeleport(); // World change is a teleport

            // Clear violations on world change (fresh start)
            plugin.getViolationManager().clearViolations(player.getUniqueId());
        }
    }

    /**
     * Update bypass status when permissions change
     * Note: This requires a permission plugin that fires this event
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPermissionChange(@NotNull PlayerPermissionChangeEvent event) {
        final Player player = event.getPlayer();
        final PlayerData data = cache.getIfPresent(player.getUniqueId());

        if (data != null && event.getPermission().equals("anticam.bypass")) {
            // Recreate data with new bypass status
            final boolean bypass = player.hasPermission("anticam.bypass");
            final PlayerData newData = new PlayerData(player.getUniqueId(), bypass);

            // Copy position data
            newData.updatePosition(data.getX(), data.getY(), data.getZ());
            newData.updateRotation(data.getYaw(), data.getPitch());

            cache.put(player.getUniqueId(), newData);

            plugin.getLogger().fine("Updated bypass status for " + player.getName() + ": " + bypass);
        }
    }
}