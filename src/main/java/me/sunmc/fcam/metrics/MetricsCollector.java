package me.sunmc.fcam.metrics;

import me.sunmc.fcam.AntiCam;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;

/**
 * Collects and tracks plugin performance metrics
 * <p>
 * Metrics tracked:
 * - Detection counts per check type
 * - Average detection time
 * - Memory usage
 * - Thread statistics
 * - Cache performance
 *
 * @author SunMC
 * @since 1.0.0
 */
public final class MetricsCollector {

    private final AntiCam plugin;

    private final ConcurrentHashMap<String, LongAdder> detectionCounts;
    private final ConcurrentHashMap<String, LongAdder> detectionTimes; // in nanoseconds

    private final LongAdder totalViolations;
    private final LongAdder totalActions;

    private final MemoryMXBean memoryMXBean;
    private final ThreadMXBean threadMXBean;

    private BukkitTask reportTask;

    private final long startTime;

    public MetricsCollector(@NotNull AntiCam plugin) {
        this.plugin = plugin;
        this.detectionCounts = new ConcurrentHashMap<>();
        this.detectionTimes = new ConcurrentHashMap<>();
        this.totalViolations = new LongAdder();
        this.totalActions = new LongAdder();
        this.memoryMXBean = ManagementFactory.getMemoryMXBean();
        this.threadMXBean = ManagementFactory.getThreadMXBean();
        this.startTime = System.currentTimeMillis();
    }

    /**
     * Start metrics collection
     */
    public void start() {
        // Report metrics every 5 minutes
        final int intervalTicks = 20 * 60 * 5;

        reportTask = plugin.getServer().getScheduler().runTaskTimerAsynchronously(
                plugin,
                this::reportMetrics,
                intervalTicks,
                intervalTicks
        );

        plugin.getLogger().info("Metrics collection started");
    }

    /**
     * Stop metrics collection
     */
    public void stop() {
        if (reportTask != null && !reportTask.isCancelled()) {
            reportTask.cancel();
        }

        // Final report
        reportMetrics();
        plugin.getLogger().info("Metrics collection stopped");
    }

    /**
     * Record a detection execution
     */
    public void recordDetection(@NotNull String checkName, long executionTimeNanos) {
        detectionCounts.computeIfAbsent(checkName, k -> new LongAdder()).increment();
        detectionTimes.computeIfAbsent(checkName, k -> new LongAdder()).add(executionTimeNanos);
    }

    /**
     * Record a violation
     */
    public void recordViolation() {
        totalViolations.increment();
    }

    /**
     * Record an action taken
     */
    public void recordAction() {
        totalActions.increment();
    }

    /**
     * Get detection count for a check
     */
    public long getDetectionCount(@NotNull String checkName) {
        final LongAdder adder = detectionCounts.get(checkName);
        return adder != null ? adder.sum() : 0;
    }

    /**
     * Get average detection time for a check (in milliseconds)
     */
    public double getAverageDetectionTime(@NotNull String checkName) {
        final LongAdder countAdder = detectionCounts.get(checkName);
        final LongAdder timeAdder = detectionTimes.get(checkName);

        if (countAdder == null || timeAdder == null) {
            return 0.0;
        }

        final long count = countAdder.sum();
        final long totalTimeNanos = timeAdder.sum();

        if (count == 0) {
            return 0.0;
        }

        return TimeUnit.NANOSECONDS.toMicros(totalTimeNanos / count) / 1000.0;
    }

    /**
     * Get current memory usage in MB
     */
    public long getMemoryUsageMB() {
        return memoryMXBean.getHeapMemoryUsage().getUsed() / 1024 / 1024;
    }

    /**
     * Get thread count
     */
    public int getThreadCount() {
        return threadMXBean.getThreadCount();
    }

    /**
     * Get uptime in seconds
     */
    public long getUptimeSeconds() {
        return (System.currentTimeMillis() - startTime) / 1000;
    }

    /**
     * Report metrics to console
     */
    private void reportMetrics() {
        final long uptime = getUptimeSeconds();
        final long memoryUsage = getMemoryUsageMB();
        final int threadCount = getThreadCount();

        final StringBuilder report = new StringBuilder();
        report.append("\n");
        report.append("═══════════════════════════════════════\n");
        report.append("  AntiCam Performance Metrics\n");
        report.append("═══════════════════════════════════════\n");
        report.append(String.format("  Uptime: %d seconds\n", uptime));
        report.append(String.format("  Memory: %d MB\n", memoryUsage));
        report.append(String.format("  Threads: %d\n", threadCount));
        report.append(String.format("  Total Violations: %d\n", totalViolations.sum()));
        report.append(String.format("  Total Actions: %d\n", totalActions.sum()));
        report.append("───────────────────────────────────────\n");

        // Detection statistics
        if (!detectionCounts.isEmpty()) {
            report.append("  Detection Statistics:\n");
            detectionCounts.forEach((checkName, count) -> {
                final long total = count.sum();
                final double avgTime = getAverageDetectionTime(checkName);
                report.append(String.format("    %s: %d (avg: %.3fms)\n", checkName, total, avgTime));
            });
            report.append("───────────────────────────────────────\n");
        }

        // Cache statistics
        if (plugin.getPlayerDataCache() != null) {
            final var cacheStats = plugin.getPlayerDataCache().getStats();
            report.append("  Cache Statistics:\n");
            report.append(String.format("    %s\n", cacheStats.formatted()));
            report.append("───────────────────────────────────────\n");
        }

        report.append("═══════════════════════════════════════");

        plugin.getLogger().info(report.toString());
    }

    /**
     * Get metrics summary
     */
    @NotNull
    public MetricsSummary getSummary() {
        return new MetricsSummary(
                getUptimeSeconds(),
                getMemoryUsageMB(),
                getThreadCount(),
                totalViolations.sum(),
                totalActions.sum(),
                detectionCounts.size()
        );
    }

    /**
     * Metrics summary record
     */
    public record MetricsSummary(
            long uptimeSeconds,
            long memoryUsageMB,
            int threadCount,
            long totalViolations,
            long totalActions,
            int uniqueChecksTriggered
    ) {
    }
}