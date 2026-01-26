package me.sunmc.fcam.managers;

import com.github.retrooper.packetevents.util.Vector3i;
import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.util.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * High-performance multithreaded detection manager
 * All detections are processed asynchronously
 *
 * @author SunMC
 */
public class DetectionManager implements Listener {

    private final AntiCam plugin;
    private final Map<UUID, PlayerData> playerDataMap;
    private final Map<UUID, Long> grimExemptions;
    private final ViolationManager violationManager;

    public DetectionManager(@NotNull AntiCam plugin) {
        this.plugin = plugin;
        this.playerDataMap = new ConcurrentHashMap<>();
        this.grimExemptions = new ConcurrentHashMap<>();
        this.violationManager = plugin.getViolationManager();

        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        // Start cleanup task
        startCleanupTask();
    }

    @EventHandler
    public void onPlayerJoin(@NotNull PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        boolean bypass = player.hasPermission("anticam.bypass");
        PlayerData data = new PlayerData(uuid, bypass);

        // Initialize position
        Location loc = player.getLocation();
        data.updatePosition(loc.getX(), loc.getY(), loc.getZ());
        data.updateRotation((float) loc.getYaw(), (float) loc.getPitch());

        playerDataMap.put(uuid, data);
    }

    @EventHandler
    public void onPlayerQuit(@NotNull PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        playerDataMap.remove(uuid);
        grimExemptions.remove(uuid);
        violationManager.clearViolations(uuid);
    }

    public PlayerData getPlayerData(UUID uuid) {
        return playerDataMap.get(uuid);
    }

    /**
     * Add GrimAC exemption for a player
     *
     * @param uuid     Player UUID
     * @param duration Duration in milliseconds
     */
    public void addGrimExemption(@NotNull UUID uuid, long duration) {
        grimExemptions.put(uuid, System.currentTimeMillis() + duration);
    }

    /**
     * Check if player is currently exempted due to GrimAC
     *
     * @param uuid Player UUID
     * @return true if exempted
     */
    public boolean isGrimExempted(@NotNull UUID uuid) {
        Long exemptUntil = grimExemptions.get(uuid);
        if (exemptUntil == null) {
            return false;
        }

        if (System.currentTimeMillis() > exemptUntil) {
            grimExemptions.remove(uuid);
            return false;
        }

        return true;
    }

    /**
     * Check for chunk loading anomalies
     */
    public void checkChunkLoad(Player player, PlayerData data, int chunkX, int chunkZ) {
        if (!plugin.getConfigManager().isChunkDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        double playerX = data.getX();
        double playerZ = data.getZ();

        // Convert chunk coords to world coords (center of chunk)
        double chunkCenterX = (chunkX * 16) + 8;
        double chunkCenterZ = (chunkZ * 16) + 8;

        // Calculate distance
        double distance = Math.sqrt(
                Math.pow(chunkCenterX - playerX, 2) +
                        Math.pow(chunkCenterZ - playerZ, 2)
        );

        int maxDistance = plugin.getConfigManager().getMaxChunkDistance();

        if (distance > maxDistance) {
            // Verify this isn't a legitimate teleport
            if (System.currentTimeMillis() - data.getLastTeleportTime() < 2000) {
                return; // Grace period after teleport
            }

            flagViolation(player, "ChunkLoad",
                    String.format("Loading chunk %.0f blocks away (X:%d Z:%d)", distance, chunkX, chunkZ),
                    plugin.getConfigManager().getChunkLoadVL()
            );
        }
    }

    /**
     * Check for chunk unloading anomalies
     */
    public void checkChunkUnload(Player player, PlayerData data, int chunkX, int chunkZ) {
        if (!plugin.getConfigManager().isChunkDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        double playerX = data.getX();
        double playerZ = data.getZ();

        double chunkCenterX = (chunkX * 16) + 8;
        double chunkCenterZ = (chunkZ * 16) + 8;

        double distance = Math.sqrt(
                Math.pow(chunkCenterX - playerX, 2) +
                        Math.pow(chunkCenterZ - playerZ, 2)
        );

        int maxDistance = plugin.getConfigManager().getMaxChunkDistance();

        if (distance > maxDistance) {
            if (System.currentTimeMillis() - data.getLastTeleportTime() < 2000) {
                return;
            }

            flagViolation(player, "ChunkUnload",
                    String.format("Unloading chunk %.0f blocks away (X:%d Z:%d)", distance, chunkX, chunkZ),
                    plugin.getConfigManager().getChunkUnloadVL()
            );
        }
    }

    /**
     * Check for bulk chunk loading (suspicious behavior)
     */
    public void checkBulkChunkLoad(Player player, PlayerData data) {
        if (!plugin.getConfigManager().isBulkChunkDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        int chunksPerSecond = data.getChunksLoadedLastSecond();
        int threshold = plugin.getConfigManager().getBulkChunkThreshold();

        if (chunksPerSecond > threshold) {
            flagViolation(player, "BulkChunkLoad",
                    String.format("Loading %d chunks/second (threshold: %d)", chunksPerSecond, threshold),
                    plugin.getConfigManager().getBulkChunkVL()
            );
        }
    }

    /**
     * Check for light update anomalies
     */
    public void checkLightUpdate(Player player, PlayerData data, int chunkX, int chunkZ) {
        if (!plugin.getConfigManager().isLightDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        double playerX = data.getX();
        double playerZ = data.getZ();

        double chunkCenterX = (chunkX * 16) + 8;
        double chunkCenterZ = (chunkZ * 16) + 8;

        double distance = Math.sqrt(
                Math.pow(chunkCenterX - playerX, 2) +
                        Math.pow(chunkCenterZ - playerZ, 2)
        );

        int maxDistance = plugin.getConfigManager().getMaxChunkDistance() + 32; // More lenient

        if (distance > maxDistance) {
            data.incrementSuspiciousLightUpdates();

            if (data.getSuspiciousLightUpdates() > plugin.getConfigManager().getLightUpdateThreshold()) {
                flagViolation(player, "LightUpdate",
                        String.format("Suspicious light updates far from position (%.0f blocks)", distance),
                        plugin.getConfigManager().getLightUpdateVL()
                );
                data.resetSuspiciousLightUpdates();
            }
        }
    }

    /**
     * Check for entity interaction anomalies
     */
    public void checkEntityInteraction(Player player, PlayerData data, int entityId) {
        if (!plugin.getConfigManager().isEntityInteractionDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        // Get entity from server (must be on main thread)
        Bukkit.getScheduler().runTask(plugin, () -> {
            Entity entity = player.getWorld().getEntities().stream()
                    .filter(e -> e.getEntityId() == entityId)
                    .findFirst()
                    .orElse(null);

            if (entity == null) return;

            Location entityLoc = entity.getLocation();
            double distance = Math.sqrt(
                    Math.pow(entityLoc.getX() - data.getX(), 2) +
                            Math.pow(entityLoc.getY() - data.getY(), 2) +
                            Math.pow(entityLoc.getZ() - data.getZ(), 2)
            );

            double maxReach = plugin.getConfigManager().getMaxEntityReach();

            if (distance > maxReach) {
                // Offload flagging to async thread pool
                plugin.getDetectionExecutor().execute(() -> {
                    flagViolation(player, "EntityInteraction",
                            String.format("Interacting with entity %.2f blocks away", distance),
                            plugin.getConfigManager().getEntityInteractionVL()
                    );
                });
            }
        });
    }

    /**
     * Check for block interaction anomalies
     */
    public void checkBlockInteraction(Player player, PlayerData data, Vector3i blockPos) {
        if (!plugin.getConfigManager().isBlockInteractionDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        double distance = Math.sqrt(
                Math.pow(blockPos.getX() - data.getX(), 2) +
                        Math.pow(blockPos.getY() - data.getY(), 2) +
                        Math.pow(blockPos.getZ() - data.getZ(), 2)
        );

        double maxReach = plugin.getConfigManager().getMaxBlockReach();

        if (distance > maxReach) {
            flagViolation(player, "BlockInteraction",
                    String.format("Interacting with block %.2f blocks away", distance),
                    plugin.getConfigManager().getBlockInteractionVL()
            );
        }
    }

    /**
     * Check for teleportation anomalies (rapid position changes)
     */
    public void checkTeleportAnomaly(Player player, PlayerData data) {
        if (!plugin.getConfigManager().isTeleportDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        double distance = data.getDistanceFromLastPosition();
        long timeDiff = System.currentTimeMillis() - data.getLastPositionUpdate();

        // Ignore if too much time has passed (legitimate teleport/lag)
        if (timeDiff > 1000) {
            return;
        }

        double maxSpeed = plugin.getConfigManager().getMaxTeleportSpeed();
        double speed = distance / (timeDiff / 1000.0); // blocks per second

        if (speed > maxSpeed && distance > 10) {
            flagViolation(player, "TeleportAnomaly",
                    String.format("Moved %.2f blocks in %dms (%.2f blocks/s)", distance, timeDiff, speed),
                    plugin.getConfigManager().getTeleportAnomalyVL()
            );
        }
    }

    /**
     * Check for camera desynchronization (rotation without position change)
     */
    public void checkCameraDesync(Player player, PlayerData data) {
        if (!plugin.getConfigManager().isCameraDesyncDetectionEnabled()) return;
        if (shouldIgnoreGameMode(player)) return;
        if (isGrimExempted(player.getUniqueId())) return;

        if (data.hasRotationWithoutMovement()) {
            data.incrementCameraDesyncCount();

            if (data.getCameraDesyncCount() > plugin.getConfigManager().getCameraDesyncThreshold()) {
                flagViolation(player, "CameraDesync",
                        "Excessive camera rotation without body movement",
                        plugin.getConfigManager().getCameraDesyncVL()
                );
                data.resetCameraDesyncCount();
            }
        }
    }

    /**
     * Flag a violation
     */
    private void flagViolation(@NotNull Player player, String checkName, String details, int vl) {
        int totalVL = violationManager.addViolation(player.getUniqueId(), vl);
        int threshold = plugin.getConfigManager().getViolationThreshold();

        // Notify admins
        if (plugin.getConfigManager().shouldNotifyAdmins()) {
            Component message = Component.text("[AntiCam] ", NamedTextColor.RED)
                    .append(Component.text(player.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(" failed ", NamedTextColor.GRAY))
                    .append(Component.text(checkName, NamedTextColor.WHITE))
                    .append(Component.text(" [", NamedTextColor.DARK_GRAY))
                    .append(Component.text(totalVL + "/" + threshold, NamedTextColor.GOLD))
                    .append(Component.text("] ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(details, NamedTextColor.GRAY));

            Bukkit.getScheduler().runTask(plugin, () -> {
                plugin.getServer().getOnlinePlayers().stream()
                        .filter(p -> p.hasPermission("anticam.notify"))
                        .forEach(admin -> admin.sendMessage(message));
            });
        }

        // Debug mode
        if (plugin.getConfigManager().isDebugMode()) {
            plugin.getComponentLogger().info(Component.text("[DEBUG] ", NamedTextColor.AQUA)
                    .append(Component.text(player.getName() + " - " + checkName + ": " + details, NamedTextColor.WHITE)));
        }

        // Take action if threshold exceeded
        if (totalVL >= threshold) {
            Bukkit.getScheduler().runTask(plugin, () -> executeAction(player));
        }
    }

    /**
     * Execute punishment action
     */
    private void executeAction(Player player) {
        String action = plugin.getConfigManager().getAction();

        switch (action.toLowerCase()) {
            case "kick" -> {
                Component kickMessage = Component.text(plugin.getConfigManager().getKickMessage(), NamedTextColor.RED);
                player.kick(kickMessage);
            }
            case "ban" -> {
                // Use modern Paper API for banning
                player.ban(
                        plugin.getConfigManager().getBanMessage(),
                        (Duration) null,
                        null,
                        true
                );
                player.kick(Component.text(plugin.getConfigManager().getBanMessage(), NamedTextColor.RED));
            }
            case "command" -> {
                String command = plugin.getConfigManager().getCustomCommand()
                        .replace("%player%", player.getName())
                        .replace("%uuid%", player.getUniqueId().toString());
                plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), command);
            }
            default -> {
                Component warning = Component.text(plugin.getConfigManager().getWarnMessage(), NamedTextColor.RED);
                player.sendMessage(warning);
            }
        }

        violationManager.clearViolations(player.getUniqueId());
    }

    /**
     * Check if player's gamemode should be ignored
     */
    private boolean shouldIgnoreGameMode(@NotNull Player player) {
        if (player.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
            return true;
        }

        if (player.getGameMode() == org.bukkit.GameMode.CREATIVE &&
                !plugin.getConfigManager().checkCreativeMode()) {
            return true;
        }

        return false;
    }

    /**
     * Start cleanup task for old data
     */
    private void startCleanupTask() {
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            long currentTime = System.currentTimeMillis();

            // Clean up old player data
            playerDataMap.values().removeIf(data ->
                    currentTime - data.getLastPacketTime() > TimeUnit.MINUTES.toMillis(5)
            );

            // Clean up expired GrimAC exemptions
            grimExemptions.entrySet().removeIf(entry ->
                    currentTime > entry.getValue()
            );
        }, 6000L, 6000L); // Every 5 minutes
    }

    public void shutdown() {
        playerDataMap.clear();
        grimExemptions.clear();
    }
}