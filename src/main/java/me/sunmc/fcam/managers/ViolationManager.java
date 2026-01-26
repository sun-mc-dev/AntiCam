package me.sunmc.fcam.managers;

import me.sunmc.fcam.AntiCam;
import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe violation manager with automatic decay
 *
 * @author SunMC
 */
public class ViolationManager {

    private final AntiCam plugin;
    private final ConcurrentHashMap<UUID, ViolationData> violations;
    private BukkitTask decayTask;

    public ViolationManager(AntiCam plugin) {
        this.plugin = plugin;
        this.violations = new ConcurrentHashMap<>();
        startDecayTask();
    }

    /**
     * Adds violations for a player
     *
     * @param uuid   Player UUID
     * @param amount Amount of VL to add
     * @return Current total violation level
     */
    public int addViolation(UUID uuid, int amount) {
        ViolationData data = violations.computeIfAbsent(uuid, k -> new ViolationData());
        data.addViolations(amount);
        data.updateLastViolationTime();
        return data.getTotalViolations();
    }

    /**
     * Gets current violation level for a player
     *
     * @param uuid Player UUID
     * @return Total violation level
     */
    public int getViolations(UUID uuid) {
        ViolationData data = violations.get(uuid);
        return data != null ? data.getTotalViolations() : 0;
    }

    /**
     * Clears all violations for a player
     *
     * @param uuid Player UUID
     */
    public void clearViolations(UUID uuid) {
        violations.remove(uuid);
    }

    /**
     * Decay violations over time
     */
    private void startDecayTask() {
        int decayTime = plugin.getConfigManager().getDecayTime();
        int decayAmount = plugin.getConfigManager().getDecayAmount();

        if (decayTime <= 0) {
            return; // Decay disabled
        }

        // Run async every second
        decayTask = plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            long currentTime = System.currentTimeMillis();
            long decayMillis = decayTime * 1000L;

            violations.entrySet().removeIf(entry -> {
                ViolationData data = entry.getValue();

                if (currentTime - data.getLastViolationTime() > decayMillis) {
                    int newTotal = data.decreaseViolations(decayAmount);
                    data.updateLastViolationTime();

                    // Remove if no violations left
                    return newTotal <= 0;
                }
                return false;
            });
        }, 20L, 20L);
    }

    /**
     * Cleanup on plugin disable
     */
    public void cleanup() {
        if (decayTask != null && !decayTask.isCancelled()) {
            decayTask.cancel();
        }
        violations.clear();
    }

    /**
     * Thread-safe violation data container
     */
    private static class ViolationData {
        private final AtomicInteger totalViolations;
        private volatile long lastViolationTime;

        public ViolationData() {
            this.totalViolations = new AtomicInteger(0);
            this.lastViolationTime = System.currentTimeMillis();
        }

        public void addViolations(int amount) {
            totalViolations.addAndGet(amount);
        }

        public int decreaseViolations(int amount) {
            return totalViolations.updateAndGet(current -> Math.max(0, current - amount));
        }

        public int getTotalViolations() {
            return totalViolations.get();
        }

        public void updateLastViolationTime() {
            this.lastViolationTime = System.currentTimeMillis();
        }

        public long getLastViolationTime() {
            return lastViolationTime;
        }
    }
}