package me.sunmc.fcam.api;

import org.jetbrains.annotations.NotNull;

/**
 * Provider class for accessing the AntiCam API
 * <p>
 * Usage:
 * <pre>{@code
 * AntiCamAPI api = AntiCamAPIProvider.get();
 * int violations = api.getViolationLevel(player.getUniqueId());
 * }</pre>
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class AntiCamAPIProvider {

    private static AntiCamAPI instance;

    private AntiCamAPIProvider() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Initialize the API (called by AntiCam on startup)
     *
     * @param api API implementation
     * @throws IllegalStateException if API is already initialized
     */
    public static void init(@NotNull AntiCamAPI api) {
        if (instance != null) {
            throw new IllegalStateException("AntiCamAPI is already initialized");
        }
        instance = api;
    }

    /**
     * Get the AntiCam API instance
     *
     * @return API instance
     * @throws IllegalStateException if API is not initialized (AntiCam not loaded)
     */
    @NotNull
    public static AntiCamAPI get() {
        if (instance == null) {
            throw new IllegalStateException(
                    "AntiCamAPI is not initialized. " +
                            "Ensure AntiCam is installed and loaded before accessing the API."
            );
        }
        return instance;
    }

    /**
     * Check if the API is initialized
     *
     * @return true if API is available
     */
    public static boolean isInitialized() {
        return instance != null;
    }

    /**
     * Unregister the API (called by AntiCam on shutdown)
     */
    public static void unregister() {
        instance = null;
    }
}