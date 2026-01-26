package me.sunmc.fcam.impl;

import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.api.AntiCamAPI;
import me.sunmc.fcam.api.check.Check;
import me.sunmc.fcam.api.check.CheckType;
import me.sunmc.fcam.api.data.PlayerDataSnapshot;
import me.sunmc.fcam.util.PlayerData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

/**
 * Implementation of the AntiCam public API
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class AntiCamAPIImpl implements AntiCamAPI {

    private final AntiCam plugin;
    private final String version = "1.0.0";

    public AntiCamAPIImpl(@NotNull AntiCam plugin) {
        this.plugin = plugin;
    }

    @NotNull
    @Override
    public String getVersion() {
        return version;
    }

    @Nullable
    @Override
    public PlayerDataSnapshot getPlayerData(@NotNull UUID uuid) {
        PlayerData data = plugin.getPlayerDataCache().getIfPresent(uuid);
        return data != null ? new PlayerDataSnapshotImpl(data) : null;
    }

    @Override
    public int getViolationLevel(@NotNull UUID uuid) {
        return plugin.getViolationManager().getViolations(uuid);
    }

    @Override
    public boolean clearViolations(@NotNull UUID uuid) {
        if (plugin.getPlayerDataCache().getIfPresent(uuid) != null) {
            plugin.getViolationManager().clearViolations(uuid);
            return true;
        }
        return false;
    }

    @Override
    public boolean isMonitored(@NotNull UUID uuid) {
        PlayerData data = plugin.getPlayerDataCache().getIfPresent(uuid);
        return data != null && !data.isBypass();
    }

    @Override
    public void setMonitored(@NotNull UUID uuid, boolean monitored) {
        // Implementation: update bypass status
        PlayerData data = plugin.getPlayerDataCache().getIfPresent(uuid);
        if (data != null) {
            // Recreate with new bypass status
            PlayerData newData = new PlayerData(uuid, !monitored);
            newData.updatePosition(data.getX(), data.getY(), data.getZ());
            newData.updateRotation(data.getYaw(), data.getPitch());
            plugin.getPlayerDataCache().put(uuid, newData);
        }
    }

    @NotNull
    @Override
    public Collection<Check> getChecks() {
        return plugin.getCheckManager().getChecks();
    }

    @Nullable
    @Override
    public Check getCheck(@NotNull CheckType type) {
        return plugin.getCheckManager().getCheck(type);
    }

    @Override
    public boolean registerCheck(@NotNull Check check) {
        return plugin.getCheckManager().registerCheck(check);
    }

    @Override
    public boolean unregisterCheck(@NotNull Check check) {
        return plugin.getCheckManager().unregisterCheck(check);
    }

    @Nullable
    @Override
    public Object getConfigValue(@NotNull String path) {
        return plugin.getConfig().get(path);
    }

    @Override
    public boolean reloadConfig() {
        try {
            plugin.getConfigManager().reload();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}