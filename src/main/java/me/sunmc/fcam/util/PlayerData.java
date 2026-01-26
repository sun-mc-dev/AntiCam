package me.sunmc.fcam.util;

import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe player data container
 * <p>
 * Uses:
 * - Volatile fields for simple reads/writes
 * - AtomicInteger/AtomicLong for counters
 * - ConcurrentHashMap.newKeySet() for chunk tracking
 * <p>
 * This class is immutable after construction except for tracked state.
 *
 * @author SunMC
 * @since 1.0.0
 */
public final class PlayerData {

    private final UUID uuid;
    private final boolean bypass;

    private final AtomicLong lastPacketTime;
    private final AtomicLong lastPositionUpdate;
    private final AtomicLong lastTeleportTime;

    private final Set<ChunkPosition> loadedChunks;
    private final AtomicInteger chunksLoadedThisSecond;

    private final AtomicInteger suspiciousLightUpdates;
    private final AtomicInteger cameraDesyncCount;
    private final AtomicInteger rotationWithoutMovement;

    private volatile double x;
    private volatile double y;
    private volatile double z;
    private volatile double lastX;
    private volatile double lastY;
    private volatile double lastZ;

    private volatile float yaw;
    private volatile float pitch;
    private volatile float lastYaw;
    private volatile float lastPitch;

    private volatile boolean onGround;
    private volatile long lastChunkCountReset;

    public PlayerData(@NotNull UUID uuid, boolean bypass) {
        this.uuid = uuid;
        this.bypass = bypass;

        this.x = 0.0;
        this.y = 0.0;
        this.z = 0.0;
        this.lastX = 0.0;
        this.lastY = 0.0;
        this.lastZ = 0.0;

        this.yaw = 0.0f;
        this.pitch = 0.0f;
        this.lastYaw = 0.0f;
        this.lastPitch = 0.0f;

        this.onGround = false;

        final long now = System.currentTimeMillis();
        this.lastPacketTime = new AtomicLong(now);
        this.lastPositionUpdate = new AtomicLong(now);
        this.lastTeleportTime = new AtomicLong(0L);

        this.loadedChunks = ConcurrentHashMap.newKeySet();
        this.chunksLoadedThisSecond = new AtomicInteger(0);
        this.lastChunkCountReset = now;

        this.suspiciousLightUpdates = new AtomicInteger(0);
        this.cameraDesyncCount = new AtomicInteger(0);
        this.rotationWithoutMovement = new AtomicInteger(0);
    }

    /**
     * Calculate 3D distance between two points
     */
    private static double calculateDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
        final double dx = x2 - x1;
        final double dy = y2 - y1;
        final double dz = z2 - z1;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * Update player position
     * Thread-safe: uses volatile writes
     */
    public void updatePosition(double x, double y, double z) {
        this.lastX = this.x;
        this.lastY = this.y;
        this.lastZ = this.z;

        this.x = x;
        this.y = y;
        this.z = z;

        this.lastPositionUpdate.set(System.currentTimeMillis());
        this.rotationWithoutMovement.set(0); // Reset on movement

        // Check if this was a large position change (teleport)
        final double distance = calculateDistance(lastX, lastY, lastZ, x, y, z);
        if (distance > 50.0) {
            markTeleport();
        }
    }

    /**
     * Update player rotation
     * Thread-safe: uses volatile writes
     */
    public void updateRotation(float yaw, float pitch) {
        this.lastYaw = this.yaw;
        this.lastPitch = this.pitch;

        this.yaw = yaw;
        this.pitch = pitch;

        // Track rotation without movement
        if (!hasMoved()) {
            this.rotationWithoutMovement.incrementAndGet();
        }
    }

    /**
     * Mark a teleport (grace period for detections)
     */
    public void markTeleport() {
        this.lastTeleportTime.set(System.currentTimeMillis());
    }

    /**
     * Calculate distance from last position
     */
    public double getDistanceFromLastPosition() {
        return calculateDistance(lastX, lastY, lastZ, x, y, z);
    }

    /**
     * Check if player has moved since last update
     */
    public boolean hasMoved() {
        return x != lastX || y != lastY || z != lastZ;
    }


    /**
     * Check if player is within grace period after teleport
     */
    public boolean isInTeleportGracePeriod() {
        return (System.currentTimeMillis() - lastTeleportTime.get()) < 2000L; // 2 seconds
    }

    /**
     * Add a loaded chunk
     */
    public void addLoadedChunk(int chunkX, int chunkZ) {
        loadedChunks.add(new ChunkPosition(chunkX, chunkZ));

        // Track chunks per second
        final long currentTime = System.currentTimeMillis();
        if (currentTime - lastChunkCountReset > 1000L) {
            chunksLoadedThisSecond.set(1);
            lastChunkCountReset = currentTime;
        } else {
            chunksLoadedThisSecond.incrementAndGet();
        }
    }

    /**
     * Remove a loaded chunk
     */
    public void removeLoadedChunk(int chunkX, int chunkZ) {
        loadedChunks.remove(new ChunkPosition(chunkX, chunkZ));
    }

    /**
     * Get chunks loaded in the last second
     */
    public int getChunksLoadedLastSecond() {
        // Auto-reset if more than 1 second has passed
        if (System.currentTimeMillis() - lastChunkCountReset > 1000L) {
            chunksLoadedThisSecond.set(0);
        }
        return chunksLoadedThisSecond.get();
    }

    /**
     * Check if chunk is loaded
     */
    public boolean hasLoadedChunk(int chunkX, int chunkZ) {
        return loadedChunks.contains(new ChunkPosition(chunkX, chunkZ));
    }

    /**
     * Get number of loaded chunks
     */
    public int getLoadedChunkCount() {
        return loadedChunks.size();
    }

    /**
     * Increment suspicious light updates counter
     */
    public void incrementSuspiciousLightUpdates() {
        suspiciousLightUpdates.incrementAndGet();
    }

    /**
     * Reset suspicious light updates counter
     */
    public void resetSuspiciousLightUpdates() {
        suspiciousLightUpdates.set(0);
    }

    /**
     * Get suspicious light updates count
     */
    public int getSuspiciousLightUpdates() {
        return suspiciousLightUpdates.get();
    }

    /**
     * Increment camera desync counter
     */
    public void incrementCameraDesyncCount() {
        cameraDesyncCount.incrementAndGet();
    }

    /**
     * Reset camera desync counter
     */
    public void resetCameraDesyncCount() {
        cameraDesyncCount.set(0);
    }

    /**
     * Get camera desync count
     */
    public int getCameraDesyncCount() {
        return cameraDesyncCount.get();
    }

    /**
     * Check if player has excessive rotation without movement
     */
    public boolean hasExcessiveRotationWithoutMovement(int threshold) {
        return rotationWithoutMovement.get() > threshold;
    }

    /**
     * Update last packet time
     */
    public void updateLastPacketTime() {
        lastPacketTime.set(System.currentTimeMillis());
    }

    /**
     * Get time since last packet (milliseconds)
     */
    public long getTimeSinceLastPacket() {
        return System.currentTimeMillis() - lastPacketTime.get();
    }

    /**
     * Get time since last position update (milliseconds)
     */
    public long getTimeSinceLastPositionUpdate() {
        return System.currentTimeMillis() - lastPositionUpdate.get();
    }

    @NotNull
    public UUID getUuid() {
        return uuid;
    }

    public boolean isBypass() {
        return bypass;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getLastX() {
        return lastX;
    }

    public double getLastY() {
        return lastY;
    }

    public double getLastZ() {
        return lastZ;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isOnGround() {
        return onGround;
    }

    public void setOnGround(boolean onGround) {
        this.onGround = onGround;
    }

    public long getLastPacketTime() {
        return lastPacketTime.get();
    }

    public long getLastPositionUpdate() {
        return lastPositionUpdate.get();
    }

    public long getLastTeleportTime() {
        return lastTeleportTime.get();
    }

    public boolean hasRotationWithoutMovement() {
        return !hasMoved() && (yaw != lastYaw || pitch != lastPitch);
    }

    /**
     * Immutable chunk position record
     */
    public record ChunkPosition(int x, int z) {
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof ChunkPosition(int x1, int z1))) return false;
            return x == x1 && z == z1;
        }

        @Override
        public int hashCode() {
            return 31 * x + z;
        }

        @Override
        public @NotNull String toString() {
            return "Chunk[" + x + "," + z + "]";
        }
    }
}