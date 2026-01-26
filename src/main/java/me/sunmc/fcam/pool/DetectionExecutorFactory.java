package me.sunmc.fcam.pool;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Factory for creating optimized thread pools for detection processing
 * <p>
 * Features:
 * - Work-stealing pool for better CPU utilization
 * - Custom thread factory with proper naming
 * - Bounded queue to prevent memory issues
 * - Rejection policy to handle overload
 *
 * @author SunMC
 * @since 1.0.0
 */
public final class DetectionExecutorFactory {

    private DetectionExecutorFactory() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Create an optimized thread pool for detection processing
     *
     * @param threadCount      Number of threads
     * @param queueSize        Maximum queue size
     * @param threadNamePrefix Thread name prefix
     * @return Configured ExecutorService
     */
    @NotNull
    public static ExecutorService create(int threadCount, int queueSize, @NotNull String threadNamePrefix) {
        // Use work-stealing pool for better CPU utilization
        if (threadCount <= 0) {
            // Auto-detect: use half of available processors
            threadCount = Math.max(2, Runtime.getRuntime().availableProcessors() / 2);
        }

        // For work-stealing, use ForkJoinPool
        if (queueSize <= 0) {
            return createWorkStealingPool(threadCount, threadNamePrefix);
        }

        // For bounded queue, use ThreadPoolExecutor
        return createBoundedPool(threadCount, queueSize, threadNamePrefix);
    }

    /**
     * Create a work-stealing pool (unbounded)
     */
    @NotNull
    private static ExecutorService createWorkStealingPool(int parallelism, @NotNull String threadNamePrefix) {
        return new ForkJoinPool(
                parallelism,
                new DetectionForkJoinWorkerThreadFactory(threadNamePrefix),
                new DetectionUncaughtExceptionHandler(),
                true // Enable async mode for better throughput
        );
    }

    /**
     * Create a bounded thread pool with rejection policy
     */
    @NotNull
    private static ExecutorService createBoundedPool(int coreThreads, int queueSize, @NotNull String threadNamePrefix) {
        final int maxThreads = coreThreads * 2; // Allow burst capacity
        final BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(queueSize);

        return new ThreadPoolExecutor(
                coreThreads,
                maxThreads,
                60L,
                TimeUnit.SECONDS,
                workQueue,
                new DetectionThreadFactory(threadNamePrefix),
                new CallerRunsPolicy() // Run on caller thread if queue is full
        );
    }

    /**
     * Custom thread factory for naming and daemon status
     */
    private static final class DetectionThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        DetectionThreadFactory(@NotNull String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public @NotNull Thread newThread(@NotNull Runnable r) {
            final Thread thread = new Thread(r, namePrefix + "-" + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY);
            thread.setUncaughtExceptionHandler(new DetectionUncaughtExceptionHandler());
            return thread;
        }
    }

    /**
     * Custom ForkJoinWorkerThreadFactory
     */
    private static final class DetectionForkJoinWorkerThreadFactory implements ForkJoinPool.ForkJoinWorkerThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        DetectionForkJoinWorkerThreadFactory(@NotNull String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public @NotNull ForkJoinWorkerThread newThread(@NotNull ForkJoinPool pool) {
            final ForkJoinWorkerThread thread = ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(pool);
            thread.setName(namePrefix + "-FJ-" + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        }
    }

    /**
     * Uncaught exception handler for detection threads
     */
    private static final class DetectionUncaughtExceptionHandler implements Thread.UncaughtExceptionHandler {
        @Override
        public void uncaughtException(@NotNull Thread t, @NotNull Throwable e) {
            System.err.println("Uncaught exception in thread " + t.getName() + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Rejection policy that runs task on caller thread
     */
    private static final class CallerRunsPolicy implements RejectedExecutionHandler {
        @Override
        public void rejectedExecution(@NotNull Runnable r, @NotNull ThreadPoolExecutor executor) {
            if (!executor.isShutdown()) {
                r.run(); // Run on caller thread
            }
        }
    }
}