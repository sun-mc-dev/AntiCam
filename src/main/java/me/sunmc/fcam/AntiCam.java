package me.sunmc.fcam;

import com.github.retrooper.packetevents.PacketEvents;
import com.mojang.brigadier.CommandDispatcher;
import me.sunmc.fcam.api.AntiCamAPI;
import me.sunmc.fcam.api.AntiCamAPIProvider;
import me.sunmc.fcam.cache.PlayerDataCache;
import me.sunmc.fcam.commands.AntiCamCommand;
import me.sunmc.fcam.config.ConfigManager;
import me.sunmc.fcam.impl.AntiCamAPIImpl;
import me.sunmc.fcam.integration.GrimACIntegration;
import me.sunmc.fcam.listeners.BukkitEventListener;
import me.sunmc.fcam.listeners.PacketListenerImpl;
import me.sunmc.fcam.managers.CheckManager;
import me.sunmc.fcam.managers.DetectionManager;
import me.sunmc.fcam.managers.ViolationManager;
import me.sunmc.fcam.metrics.MetricsCollector;
import me.sunmc.fcam.pool.DetectionExecutorFactory;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * AntiCam - High-Performance Anti FreeCam/ESP Detection Plugin
 * <p>
 * Features:
 * - PacketEvents for low-level packet interception
 * - Custom thread pool with work-stealing
 * - Caffeine cache for high-performance data storage
 * - Public API for third-party integration
 * - GrimAC compatibility and integration
 * - Metrics collection for performance monitoring
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class AntiCam extends JavaPlugin {

    private static AntiCam instance;
    private ConfigManager configManager;
    private PlayerDataCache playerDataCache;
    private ViolationManager violationManager;
    private DetectionManager detectionManager;
    private CheckManager checkManager;
    private MetricsCollector metricsCollector;
    private GrimACIntegration grimACIntegration;
    private AntiCamAPI api;
    private ExecutorService detectionExecutor;

    private volatile boolean shuttingDown = false;
    private volatile CommandDispatcher<Object> asyncCommandDispatcher;

    public static AntiCam getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        final long startTime = System.nanoTime();

        try {
            initializeConfiguration();
            checkGrimACCompatibility();
            initializeThreadPool();
            initializeComponents();
            initializePacketEvents();
            registerCommandsAndListeners();
            initializeAPI();

            if (configManager.isMetricsEnabled()) {
                metricsCollector = new MetricsCollector(this);
                metricsCollector.start();
            }

            if (grimACIntegration != null) {
                grimACIntegration.integrate();
            }

            final long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

            logStartupBanner(elapsedMs);

        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Failed to enable plugin", e);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        shuttingDown = true;

        final long startTime = System.nanoTime();

        shutdownAPI();
        shutdownGrimACIntegration();
        shutdownMetrics();
        shutdownDetectionManager();
        shutdownViolationManager();
        shutdownCheckManager();
        shutdownPlayerCache();
        shutdownThreadPool();

        final long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

        getComponentLogger().info(Component.text("AntiCam disabled in " + elapsedMs + "ms", NamedTextColor.GRAY));
    }

    private void initializeConfiguration() {
        saveDefaultConfig();
        configManager = new ConfigManager(this);
        configManager.validate();
        getLogger().info("Configuration loaded and validated");
    }

    private void checkGrimACCompatibility() {
        if (getServer().getPluginManager().getPlugin("Grim") != null) {
            getLogger().info("GrimAC detected! Enabling integration...");
            grimACIntegration = new GrimACIntegration(this);
        } else {
            getLogger().info("GrimAC not detected. Running standalone.");
        }
    }

    private void initializeThreadPool() {
        final int threadCount = configManager.getThreadPoolSize();
        detectionExecutor = DetectionExecutorFactory.create(
                threadCount,
                configManager.getThreadPoolQueueSize(),
                "AntiCam-Detection"
        );
        getLogger().info("Thread pool initialized with " + threadCount + " threads");
    }

    private void initializeComponents() {
        // Cache
        playerDataCache = new PlayerDataCache(
                configManager.getCacheExpirationMinutes(),
                configManager.getCacheMaxSize()
        );

        // Managers
        violationManager = new ViolationManager(this);
        checkManager = new CheckManager(this);
        detectionManager = new DetectionManager(this);

        getLogger().info("Core components initialized");
    }

    private void initializePacketEvents() {
        try {
            PacketEvents.getAPI().getEventManager().registerListener(
                    new PacketListenerImpl(this),
                    configManager.getPacketPriority()
            );
            getLogger().info("PacketEvents initialized");
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize PacketEvents", e);
        }
    }

    private void registerCommandsAndListeners() {
        // Bukkit events
        getServer().getPluginManager().registerEvents(new BukkitEventListener(this), this);

        // Commands
        final PluginCommand cmd = getCommand("anticam");
        if (cmd != null) {
            final AntiCamCommand handler = new AntiCamCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        } else {
            getLogger().warning("Failed to register /anticam command");
        }

        getLogger().info("Commands and listeners registered");
    }

    private void initializeAPI() {
        api = new AntiCamAPIImpl(this);
        AntiCamAPIProvider.init(api);
        getLogger().info("Public API initialized and registered");
    }

    private void shutdownAPI() {
        if (api != null) {
            try {
                AntiCamAPIProvider.unregister();
                getLogger().info("API unregistered");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error unregistering API", e);
            }
        }
    }

    private void shutdownGrimACIntegration() {
        if (grimACIntegration != null) {
            try {
                grimACIntegration.disable();
                getLogger().info("GrimAC integration disabled");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error disabling GrimAC integration", e);
            }
        }
    }

    private void shutdownMetrics() {
        if (metricsCollector != null) {
            try {
                metricsCollector.stop();
                getLogger().info("Metrics collector stopped");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error stopping metrics", e);
            }
        }
    }

    private void shutdownDetectionManager() {
        if (detectionManager != null) {
            try {
                detectionManager.shutdown();
                getLogger().info("Detection manager shutdown");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error shutting down detection manager", e);
            }
        }
    }

    private void shutdownViolationManager() {
        if (violationManager != null) {
            try {
                violationManager.cleanup();
                getLogger().info("Violation manager cleanup");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error cleaning up violations", e);
            }
        }
    }

    private void shutdownCheckManager() {
        if (checkManager != null) {
            try {
                checkManager.shutdown();
                getLogger().info("Check manager shutdown");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error shutting down check manager", e);
            }
        }
    }

    private void shutdownPlayerCache() {
        if (playerDataCache != null) {
            try {
                playerDataCache.invalidateAll();
                getLogger().info("Player cache cleared");
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Error clearing cache", e);
            }
        }
    }

    private void shutdownThreadPool() {
        if (detectionExecutor != null && !detectionExecutor.isShutdown()) {
            detectionExecutor.shutdown();
            try {
                if (!detectionExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                    getLogger().warning("Thread pool did not terminate gracefully");
                    detectionExecutor.shutdownNow();

                    if (!detectionExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                        getLogger().severe("Thread pool did not terminate");
                    }
                }
                getLogger().info("Thread pool shutdown");
            } catch (InterruptedException e) {
                detectionExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void logStartupBanner(long startupTimeMs) {
        final Runtime runtime = Runtime.getRuntime();
        final long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;

        getComponentLogger().info(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        getComponentLogger().info(Component.text("  AntiCam v1.0.0", NamedTextColor.GOLD));
        getComponentLogger().info(Component.text("  Author: SunMC", NamedTextColor.GRAY));
        getComponentLogger().info(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        getComponentLogger().info(Component.text("  Started in " + startupTimeMs + "ms", NamedTextColor.GREEN));
        getComponentLogger().info(Component.text("  Memory: " + usedMemory + "MB", NamedTextColor.YELLOW));
        getComponentLogger().info(Component.text("  Threads: " + configManager.getThreadPoolSize(), NamedTextColor.YELLOW));
        getComponentLogger().info(Component.text("  PacketEvents: Active", NamedTextColor.GREEN));
        if (grimACIntegration != null) {
            getComponentLogger().info(Component.text("  GrimAC: Integrated", NamedTextColor.GREEN));
        }
        getComponentLogger().info(Component.text("  Public API: Registered", NamedTextColor.GREEN));
        getComponentLogger().info(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerDataCache getPlayerDataCache() {
        return playerDataCache;
    }

    public ViolationManager getViolationManager() {
        return violationManager;
    }

    public DetectionManager getDetectionManager() {
        return detectionManager;
    }

    public CheckManager getCheckManager() {
        return checkManager;
    }

    public ExecutorService getDetectionExecutor() {
        return detectionExecutor;
    }

    public MetricsCollector getMetricsCollector() {
        return metricsCollector;
    }

    public GrimACIntegration getGrimACIntegration() {
        return grimACIntegration;
    }

    public boolean isShuttingDown() {
        return shuttingDown;
    }

    public AntiCamAPI getApi() {
        return api;
    }

    // For Brigadier async-friendly command registration
    public <S> CommandDispatcher<S> getAsyncCommandDispatcher() {
        if (asyncCommandDispatcher == null) {
            synchronized (this) {
                if (asyncCommandDispatcher == null) {
                    asyncCommandDispatcher = new CommandDispatcher<>();
                }
            }
        }
        return (CommandDispatcher<S>) asyncCommandDispatcher;
    }
}