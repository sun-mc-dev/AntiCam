package me.sunmc.fcam.config;

import com.github.retrooper.packetevents.event.PacketListenerPriority;
import me.sunmc.fcam.AntiCam;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

/**
 * Manages plugin configuration with extensive customization
 *
 * @author SunMC
 */
public class ConfigManager {

    private final AntiCam plugin;
    private FileConfiguration config;

    public ConfigManager(@NotNull AntiCam plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
        loadDefaults();
    }

    /**
     * Validate configuration values
     *
     * @throws IllegalArgumentException if config is invalid
     */
    public void validate() {
        validatePositive("violations.threshold", getViolationThreshold());
        validatePositive("detection.chunk-loading.max-distance", getMaxChunkDistance());
        validatePositive("detection.entity-interaction.max-reach", (int) getMaxEntityReach());
        validatePositive("detection.block-interaction.max-reach", (int) getMaxBlockReach());

        final String actionType = getAction().toLowerCase();
        if (!actionType.matches("kick|ban|warn|command")) {
            throw new IllegalArgumentException("Invalid action type: " + actionType);
        }
    }

    private void validatePositive(String path, int value) {
        if (value <= 0) {
            throw new IllegalArgumentException(path + " must be positive, got: " + value);
        }
    }

    private void loadDefaults() {
        // General settings
        config.addDefault("settings.debug-mode", false);
        config.addDefault("settings.check-creative-mode", false);
        config.addDefault("settings.async-processing", true);
        config.addDefault("settings.metrics-enabled", true);

        // Thread pool settings
        config.addDefault("settings.thread-pool-size", 0); // 0 = auto-detect
        config.addDefault("settings.thread-pool-queue-size", 0); // 0 = unbounded

        // Cache settings
        config.addDefault("settings.cache-expiration-minutes", 5);
        config.addDefault("settings.cache-max-size", 1000);

        // PacketEvents settings
        config.addDefault("settings.packet-priority", "NORMAL"); // LOW, NORMAL, HIGH

        // GrimAC Integration settings
        config.addDefault("integration.grimac.enabled", true);
        config.addDefault("integration.grimac.exemption-enabled", true);
        config.addDefault("integration.grimac.exemption-duration-ms", 5000);

        // Detection settings
        config.addDefault("detection.chunk-loading.enabled", true);
        config.addDefault("detection.chunk-loading.max-distance", 128);
        config.addDefault("detection.chunk-loading.load-vl", 5);
        config.addDefault("detection.chunk-loading.unload-vl", 3);

        config.addDefault("detection.bulk-chunks.enabled", true);
        config.addDefault("detection.bulk-chunks.threshold", 20);
        config.addDefault("detection.bulk-chunks.vl", 10);

        config.addDefault("detection.light-updates.enabled", true);
        config.addDefault("detection.light-updates.threshold", 10);
        config.addDefault("detection.light-updates.vl", 2);

        config.addDefault("detection.entity-interaction.enabled", true);
        config.addDefault("detection.entity-interaction.max-reach", 6.0);
        config.addDefault("detection.entity-interaction.vl", 8);

        config.addDefault("detection.block-interaction.enabled", true);
        config.addDefault("detection.block-interaction.max-reach", 6.0);
        config.addDefault("detection.block-interaction.vl", 8);

        config.addDefault("detection.teleport-anomaly.enabled", true);
        config.addDefault("detection.teleport-anomaly.max-speed", 100.0);
        config.addDefault("detection.teleport-anomaly.vl", 15);

        config.addDefault("detection.camera-desync.enabled", true);
        config.addDefault("detection.camera-desync.threshold", 20);
        config.addDefault("detection.camera-desync.vl", 5);

        // Violation system
        config.addDefault("violations.threshold", 50);
        config.addDefault("violations.decay-time", 30);
        config.addDefault("violations.decay-amount", 5);

        // Actions
        config.addDefault("actions.type", "kick");
        config.addDefault("actions.kick-message", "You have been kicked for suspected FreeCam/ESP usage!");
        config.addDefault("actions.ban-message", "You have been banned for FreeCam/ESP usage!");
        config.addDefault("actions.warn-message", "§c[AntiCam] §eWarning: Suspicious behavior detected!");
        config.addDefault("actions.custom-command", "ban %player% FreeCam/ESP Detection");

        // Notifications
        config.addDefault("notifications.notify-admins", true);
        config.addDefault("notifications.notify-console", true);

        config.options().copyDefaults(true);
        plugin.saveConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    // General settings
    public boolean isDebugMode() {
        return config.getBoolean("settings.debug-mode", false);
    }

    public boolean checkCreativeMode() {
        return config.getBoolean("settings.check-creative-mode", false);
    }

    public boolean isAsyncProcessing() {
        return config.getBoolean("settings.async-processing", true);
    }

    // GrimAC Integration settings
    public boolean isGrimACIntegrationEnabled() {
        return config.getBoolean("integration.grimac.enabled", true);
    }

    public boolean isGrimACExemptionEnabled() {
        return config.getBoolean("integration.grimac.exemption-enabled", true);
    }

    public long getGrimACExemptionDuration() {
        return config.getLong("integration.grimac.exemption-duration-ms", 5000L);
    }

    // Chunk detection
    public boolean isChunkDetectionEnabled() {
        return config.getBoolean("detection.chunk-loading.enabled", true);
    }

    public int getMaxChunkDistance() {
        return config.getInt("detection.chunk-loading.max-distance", 128);
    }

    public int getChunkLoadVL() {
        return config.getInt("detection.chunk-loading.load-vl", 5);
    }

    public int getChunkUnloadVL() {
        return config.getInt("detection.chunk-loading.unload-vl", 3);
    }

    // Bulk chunk detection
    public boolean isBulkChunkDetectionEnabled() {
        return config.getBoolean("detection.bulk-chunks.enabled", true);
    }

    public int getBulkChunkThreshold() {
        return config.getInt("detection.bulk-chunks.threshold", 20);
    }

    public int getBulkChunkVL() {
        return config.getInt("detection.bulk-chunks.vl", 10);
    }

    // Light update detection
    public boolean isLightDetectionEnabled() {
        return config.getBoolean("detection.light-updates.enabled", true);
    }

    public int getLightUpdateThreshold() {
        return config.getInt("detection.light-updates.threshold", 10);
    }

    public int getLightUpdateVL() {
        return config.getInt("detection.light-updates.vl", 2);
    }

    // Entity interaction detection
    public boolean isEntityInteractionDetectionEnabled() {
        return config.getBoolean("detection.entity-interaction.enabled", true);
    }

    public double getMaxEntityReach() {
        return config.getDouble("detection.entity-interaction.max-reach", 6.0);
    }

    public int getEntityInteractionVL() {
        return config.getInt("detection.entity-interaction.vl", 8);
    }

    // Block interaction detection
    public boolean isBlockInteractionDetectionEnabled() {
        return config.getBoolean("detection.block-interaction.enabled", true);
    }

    public double getMaxBlockReach() {
        return config.getDouble("detection.block-interaction.max-reach", 6.0);
    }

    public int getBlockInteractionVL() {
        return config.getInt("detection.block-interaction.vl", 8);
    }

    // Teleport anomaly detection
    public boolean isTeleportDetectionEnabled() {
        return config.getBoolean("detection.teleport-anomaly.enabled", true);
    }

    public double getMaxTeleportSpeed() {
        return config.getDouble("detection.teleport-anomaly.max-speed", 100.0);
    }

    public int getTeleportAnomalyVL() {
        return config.getInt("detection.teleport-anomaly.vl", 15);
    }

    // Camera desync detection
    public boolean isCameraDesyncDetectionEnabled() {
        return config.getBoolean("detection.camera-desync.enabled", true);
    }

    public int getCameraDesyncThreshold() {
        return config.getInt("detection.camera-desync.threshold", 20);
    }

    public int getCameraDesyncVL() {
        return config.getInt("detection.camera-desync.vl", 5);
    }

    // Violation settings
    public int getViolationThreshold() {
        return config.getInt("violations.threshold", 50);
    }

    public int getDecayTime() {
        return config.getInt("violations.decay-time", 30);
    }

    public int getDecayAmount() {
        return config.getInt("violations.decay-amount", 5);
    }

    // Action settings
    public String getAction() {
        return config.getString("actions.type", "kick");
    }

    public String getKickMessage() {
        return config.getString("actions.kick-message", "You have been kicked for suspected FreeCam/ESP usage!");
    }

    public String getBanMessage() {
        return config.getString("actions.ban-message", "You have been banned for FreeCam/ESP usage!");
    }

    public String getWarnMessage() {
        return config.getString("actions.warn-message", "§c[AntiCam] §eWarning: Suspicious behavior detected!");
    }

    public String getCustomCommand() {
        return config.getString("actions.custom-command", "ban %player% FreeCam/ESP Detection");
    }

    // Notification settings
    public boolean shouldNotifyAdmins() {
        return config.getBoolean("notifications.notify-admins", true);
    }

    public boolean shouldNotifyConsole() {
        return config.getBoolean("notifications.notify-console", true);
    }

    // Thread pool settings
    public int getThreadPoolSize() {
        return config.getInt("settings.thread-pool-size", 0);
    }

    public int getThreadPoolQueueSize() {
        return config.getInt("settings.thread-pool-queue-size", 0);
    }

    // Cache settings
    public int getCacheExpirationMinutes() {
        return config.getInt("settings.cache-expiration-minutes", 5);
    }

    public int getCacheMaxSize() {
        return config.getInt("settings.cache-max-size", 1000);
    }

    // Metrics
    public boolean isMetricsEnabled() {
        return config.getBoolean("settings.metrics-enabled", true);
    }

    // PacketEvents
    public PacketListenerPriority getPacketPriority() {
        final String priority = config.getString("settings.packet-priority", "NORMAL");
        return switch (priority.toUpperCase()) {
            case "LOW" -> PacketListenerPriority.LOW;
            case "HIGH" -> PacketListenerPriority.HIGH;
            default -> PacketListenerPriority.NORMAL;
        };
    }
}