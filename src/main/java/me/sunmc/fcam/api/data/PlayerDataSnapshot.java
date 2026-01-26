package me.sunmc.fcam.api.data;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Immutable snapshot of player data at a point in time
 * <p>
 * This is safe to use across threads and will not change
 * after creation.
 *
 * @author SunMC
 * @version 1.0.0
 */
public interface PlayerDataSnapshot {

    /**
     * Get player UUID
     *
     * @return Player UUID
     */
    @NotNull
    UUID getUuid();

    /**
     * Check if player has bypass permission
     *
     * @return true if bypassed
     */
    boolean isBypass();

    /**
     * Get player's X coordinate
     *
     * @return X coordinate
     */
    double getX();

    /**
     * Get player's Y coordinate
     *
     * @return Y coordinate
     */
    double getY();

    /**
     * Get player's Z coordinate
     *
     * @return Z coordinate
     */
    double getZ();

    /**
     * Get player's yaw rotation
     *
     * @return Yaw
     */
    float getYaw();

    /**
     * Get player's pitch rotation
     *
     * @return Pitch
     */
    float getPitch();

    /**
     * Get number of loaded chunks
     *
     * @return Chunk count
     */
    int getLoadedChunkCount();

    /**
     * Get time since last packet (milliseconds)
     *
     * @return Milliseconds since last packet
     */
    long getTimeSinceLastPacket();

    /**
     * Get time since last position update (milliseconds)
     *
     * @return Milliseconds since last position update
     */
    long getTimeSinceLastPositionUpdate();

    /**
     * Check if player is in teleport grace period
     *
     * @return true if in grace period
     */
    boolean isInTeleportGracePeriod();
}