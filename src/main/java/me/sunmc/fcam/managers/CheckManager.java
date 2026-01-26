package me.sunmc.fcam.managers;

import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.api.check.Check;
import me.sunmc.fcam.api.check.CheckType;
import me.sunmc.fcam.impl.CheckImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages all detection checks
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class CheckManager {

    private final AntiCam plugin;
    private final Map<CheckType, Check> checks = new ConcurrentHashMap<>();

    public CheckManager(@NotNull AntiCam plugin) {
        this.plugin = plugin;
        initializeChecks();
    }

    private void initializeChecks() {
        // Initialize all built-in checks
        registerCheck(new CheckImpl(
                CheckType.CHUNK_LOAD,
                plugin.getConfigManager().isChunkDetectionEnabled(),
                plugin.getConfigManager().getChunkLoadVL(),
                plugin.getConfigManager().getMaxChunkDistance()
        ));

        registerCheck(new CheckImpl(
                CheckType.CHUNK_UNLOAD,
                plugin.getConfigManager().isChunkDetectionEnabled(),
                plugin.getConfigManager().getChunkUnloadVL(),
                plugin.getConfigManager().getMaxChunkDistance()
        ));

        registerCheck(new CheckImpl(
                CheckType.BULK_CHUNK,
                plugin.getConfigManager().isBulkChunkDetectionEnabled(),
                plugin.getConfigManager().getBulkChunkVL(),
                plugin.getConfigManager().getBulkChunkThreshold()
        ));

        registerCheck(new CheckImpl(
                CheckType.LIGHT_UPDATE,
                plugin.getConfigManager().isLightDetectionEnabled(),
                plugin.getConfigManager().getLightUpdateVL(),
                plugin.getConfigManager().getLightUpdateThreshold()
        ));

        registerCheck(new CheckImpl(
                CheckType.ENTITY_INTERACTION,
                plugin.getConfigManager().isEntityInteractionDetectionEnabled(),
                plugin.getConfigManager().getEntityInteractionVL(),
                plugin.getConfigManager().getMaxEntityReach()
        ));

        registerCheck(new CheckImpl(
                CheckType.BLOCK_INTERACTION,
                plugin.getConfigManager().isBlockInteractionDetectionEnabled(),
                plugin.getConfigManager().getBlockInteractionVL(),
                plugin.getConfigManager().getMaxBlockReach()
        ));

        registerCheck(new CheckImpl(
                CheckType.TELEPORT_ANOMALY,
                plugin.getConfigManager().isTeleportDetectionEnabled(),
                plugin.getConfigManager().getTeleportAnomalyVL(),
                plugin.getConfigManager().getMaxTeleportSpeed()
        ));

        registerCheck(new CheckImpl(
                CheckType.CAMERA_DESYNC,
                plugin.getConfigManager().isCameraDesyncDetectionEnabled(),
                plugin.getConfigManager().getCameraDesyncVL(),
                plugin.getConfigManager().getCameraDesyncThreshold()
        ));

        plugin.getLogger().info("Initialized " + checks.size() + " checks");
    }

    public boolean registerCheck(@NotNull Check check) {
        checks.put(check.getType(), check);
        return true;
    }

    public boolean unregisterCheck(@NotNull Check check) {
        return checks.remove(check.getType()) != null;
    }

    @Nullable
    public Check getCheck(@NotNull CheckType type) {
        return checks.get(type);
    }

    @NotNull
    public Collection<Check> getChecks() {
        return checks.values();
    }

    public void shutdown() {
        checks.clear();
    }
}