package me.sunmc.fcam.api;

import me.sunmc.fcam.api.check.Check;
import me.sunmc.fcam.api.check.CheckType;
import me.sunmc.fcam.api.data.PlayerDataSnapshot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

/**
 * Main API interface for AntiCam
 * <p>
 * This API provides access to detection data, player information,
 * and allows external plugins to integrate with AntiCam.
 *
 * @author SunMC
 * @version 1.0.0
 */
public interface AntiCamAPI {

    /**
     * Get the API version
     *
     * @return API version string (e.g., "1.0.0")
     */
    @NotNull
    String getVersion();

    /**
     * Get player data snapshot for a specific player
     *
     * @param uuid Player UUID
     * @return PlayerDataSnapshot or null if player not found
     */
    @Nullable
    PlayerDataSnapshot getPlayerData(@NotNull UUID uuid);

    /**
     * Get violation level for a player
     *
     * @param uuid Player UUID
     * @return Current violation level, or 0 if player not found
     */
    int getViolationLevel(@NotNull UUID uuid);

    /**
     * Clear violations for a player
     *
     * @param uuid Player UUID
     * @return true if violations were cleared, false if player not found
     */
    boolean clearViolations(@NotNull UUID uuid);

    /**
     * Check if a player is currently being monitored
     *
     * @param uuid Player UUID
     * @return true if player is being monitored
     */
    boolean isMonitored(@NotNull UUID uuid);

    /**
     * Set whether a player should be monitored
     *
     * @param uuid      Player UUID
     * @param monitored true to monitor, false to ignore
     */
    void setMonitored(@NotNull UUID uuid, boolean monitored);

    /**
     * Get all active checks
     *
     * @return Collection of all check instances
     */
    @NotNull
    Collection<Check> getChecks();

    /**
     * Get a specific check by type
     *
     * @param type Check type
     * @return Check instance or null if not found
     */
    @Nullable
    Check getCheck(@NotNull CheckType type);

    /**
     * Register a custom check (for advanced users)
     *
     * @param check Custom check implementation
     * @return true if registered successfully
     */
    boolean registerCheck(@NotNull Check check);

    /**
     * Unregister a custom check
     *
     * @param check Check to unregister
     * @return true if unregistered successfully
     */
    boolean unregisterCheck(@NotNull Check check);

    /**
     * Get the configuration value
     *
     * @param path Configuration path (e.g., "detection.chunk-loading.max-distance")
     * @return Configuration value or null if not found
     */
    @Nullable
    Object getConfigValue(@NotNull String path);

    /**
     * Reload the plugin configuration
     *
     * @return true if reload was successful
     */
    boolean reloadConfig();
}