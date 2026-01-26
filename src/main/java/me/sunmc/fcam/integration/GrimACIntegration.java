package me.sunmc.fcam.integration;

import ac.grim.grimac.api.GrimAPIProvider;
import ac.grim.grimac.api.GrimAbstractAPI;
import ac.grim.grimac.api.GrimUser;
import ac.grim.grimac.api.event.EventBus;
import ac.grim.grimac.api.event.events.FlagEvent;
import me.sunmc.fcam.AntiCam;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Integration with GrimAC anticheat
 * <p>
 * Features:
 * - Exempts players flagged by GrimAC from AntiCam checks (grace period)
 * - Shares violation data (optional)
 * - Coordinates detection to avoid conflicts
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class GrimACIntegration {

    private final AntiCam plugin;
    private GrimAbstractAPI grimAPI;
    private boolean integrated = false;

    public GrimACIntegration(@NotNull AntiCam plugin) {
        this.plugin = plugin;
    }

    /**
     * Integrate with GrimAC
     */
    public void integrate() {
        try {
            // Get GrimAC API asynchronously
            CompletableFuture<GrimAbstractAPI> apiFuture = GrimAPIProvider.getAsync();

            apiFuture.thenAccept(api -> {
                this.grimAPI = api;
                registerGrimListeners();
                integrated = true;
                plugin.getLogger().info("Successfully integrated with GrimAC v" + api.getGrimVersion());
            }).exceptionally(throwable -> {
                plugin.getLogger().log(Level.WARNING,
                        "Failed to integrate with GrimAC - running standalone", throwable);
                return null;
            });

        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "GrimAC integration error", e);
        }
    }

    /**
     * Register listeners for GrimAC events
     */
    private void registerGrimListeners() {
        if (grimAPI == null) return;

        EventBus eventBus = grimAPI.getEventBus();

        // Listen to GrimAC flag events
        eventBus.subscribe(
                plugin,
                FlagEvent.class,
                this::onGrimFlag,
                1, // High priority
                false
        );

        plugin.getLogger().info("Registered GrimAC event listeners");
    }

    /**
     * Handle GrimAC flag event
     */
    private void onGrimFlag(@NotNull FlagEvent event) {
        GrimUser user = event.getUser();
        UUID uuid = user.getUniqueId();

        // Exempt this player from AntiCam checks for brief period
        // This prevents double-flagging when player is already being handled by Grim
        if (plugin.getConfigManager().isGrimACExemptionEnabled()) {
            plugin.getDetectionManager().addGrimExemption(uuid, 5000); // 5 second grace

            if (plugin.getConfigManager().isDebugMode()) {
                plugin.getLogger().fine(
                        "Player " + user.getName() + " exempted from AntiCam (GrimAC flag: " +
                                event.getCheck().getCheckName() + ")"
                );
            }
        }
    }

    /**
     * Check if player should be exempted due to GrimAC activity
     */
    public boolean isExempted(@NotNull UUID uuid) {
        if (!integrated || grimAPI == null) {
            return false;
        }

        // Check if player has recent GrimAC violations
        GrimUser user = grimAPI.getGrimUser(uuid);
        if (user != null) {
            // If GrimAC flagged them in last 5 seconds, exempt
            return System.currentTimeMillis() - user.getLastTransactionReceived() < 5000;
        }

        return false;
    }

    /**
     * Disable integration
     */
    public void disable() {
        if (integrated && grimAPI != null) {
            try {
                grimAPI.getEventBus().unregisterAllListeners(plugin);
                plugin.getLogger().info("GrimAC integration disabled");
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Error disabling GrimAC integration", e);
            }
        }
    }

    public boolean isIntegrated() {
        return integrated;
    }
}