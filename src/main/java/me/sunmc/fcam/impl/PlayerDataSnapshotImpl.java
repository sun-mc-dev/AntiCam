package me.sunmc.fcam.impl;

import me.sunmc.fcam.api.data.PlayerDataSnapshot;
import me.sunmc.fcam.util.PlayerData;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Immutable snapshot implementation of player data
 * <p>
 * This class captures the state of PlayerData at a specific point in time
 * and is safe to pass across threads without synchronization.
 * All values are final and set during construction.
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class PlayerDataSnapshotImpl implements PlayerDataSnapshot {

    private final UUID uuid;
    private final boolean bypass;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final int loadedChunkCount;
    private final long timeSinceLastPacket;
    private final long timeSinceLastPositionUpdate;
    private final boolean inTeleportGracePeriod;

    /**
     * Create an immutable snapshot from mutable PlayerData
     *
     * @param data Source player data
     */
    public PlayerDataSnapshotImpl(@NotNull PlayerData data) {
        this.uuid = data.getUuid();
        this.bypass = data.isBypass();
        this.x = data.getX();
        this.y = data.getY();
        this.z = data.getZ();
        this.yaw = data.getYaw();
        this.pitch = data.getPitch();
        this.loadedChunkCount = data.getLoadedChunkCount();

        final long currentTime = System.currentTimeMillis();
        this.timeSinceLastPacket = currentTime - data.getLastPacketTime();
        this.timeSinceLastPositionUpdate = currentTime - data.getLastPositionUpdate();
        this.inTeleportGracePeriod = data.isInTeleportGracePeriod();
    }

    @NotNull
    @Override
    public UUID getUuid() {
        return uuid;
    }

    @Override
    public boolean isBypass() {
        return bypass;
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    @Override
    public double getZ() {
        return z;
    }

    @Override
    public float getYaw() {
        return yaw;
    }

    @Override
    public float getPitch() {
        return pitch;
    }

    @Override
    public int getLoadedChunkCount() {
        return loadedChunkCount;
    }

    @Override
    public long getTimeSinceLastPacket() {
        return timeSinceLastPacket;
    }

    @Override
    public long getTimeSinceLastPositionUpdate() {
        return timeSinceLastPositionUpdate;
    }

    @Override
    public boolean isInTeleportGracePeriod() {
        return inTeleportGracePeriod;
    }

    @Override
    public String toString() {
        return String.format("PlayerDataSnapshot{uuid=%s, bypass=%s, pos=(%.1f,%.1f,%.1f), chunks=%d}",
                uuid, bypass, x, y, z, loadedChunkCount);
    }
}