package me.sunmc.fcam.listeners;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.world.chunk.Column;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.*;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUnloadChunk;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateLight;
import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.managers.DetectionManager;
import me.sunmc.fcam.util.PlayerData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.ExecutorService;

/**
 * High-performance packet listener using PacketEvents
 * All packet processing is done asynchronously on the detection thread pool
 *
 * @author SunMC
 * @version 1.0.0
 */
public class PacketListenerImpl implements PacketListener {

    private final AntiCam plugin;
    private final DetectionManager detectionManager;
    private final ExecutorService executor;

    public PacketListenerImpl(@NotNull AntiCam plugin) {
        this.plugin = plugin;
        this.detectionManager = plugin.getDetectionManager();
        this.executor = plugin.getDetectionExecutor();
    }

    @Override
    public void onPacketReceive(@NotNull PacketReceiveEvent event) {
        if (event.isCancelled()) return;

        final Player player = (Player) event.getPlayer();
        if (player == null) return;

        final UUID uuid = player.getUniqueId();
        final PlayerData data = detectionManager.getPlayerData(uuid);

        if (data == null || data.isBypass()) return;

        // Process packets asynchronously on the detection thread pool
        final PacketType.Play.Client packetType = (PacketType.Play.Client) event.getPacketType();

        if (packetType == PacketType.Play.Client.PLAYER_POSITION) {
            handlePlayerPosition(event, player, data);
        } else if (packetType == PacketType.Play.Client.PLAYER_POSITION_AND_ROTATION) {
            handlePlayerPositionRotation(event, player, data);
        } else if (packetType == PacketType.Play.Client.PLAYER_ROTATION) {
            handlePlayerRotation(event, player, data);
        } else if (packetType == PacketType.Play.Client.PLAYER_FLYING) {
            handlePlayerFlying(event, player, data);
        } else if (packetType == PacketType.Play.Client.INTERACT_ENTITY) {
            handleInteractEntity(event, player, data);
        } else if (packetType == PacketType.Play.Client.PLAYER_DIGGING) {
            handlePlayerDigging(event, player, data);
        } else if (packetType == PacketType.Play.Client.PLAYER_BLOCK_PLACEMENT) {
            handleBlockPlacement(event, player, data);
        }
    }

    @Override
    public void onPacketSend(@NotNull PacketSendEvent event) {
        if (event.isCancelled()) return;

        final Player player = event.getPlayer();
        if (player == null) return;

        final UUID uuid = player.getUniqueId();
        final PlayerData data = detectionManager.getPlayerData(uuid);

        if (data == null || data.isBypass()) return;

        // Monitor server packets for chunk data
        final PacketType.Play.Server packetType = (PacketType.Play.Server) event.getPacketType();

        if (packetType == PacketType.Play.Server.CHUNK_DATA) {
            handleChunkData(event, player, data);
        } else if (packetType == PacketType.Play.Server.UNLOAD_CHUNK) {
            handleUnloadChunk(event, player, data);
        } else if (packetType == PacketType.Play.Server.UPDATE_LIGHT) {
            handleUpdateLight(event, player, data);
        }
    }

    private void handlePlayerPosition(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientPlayerPosition packet = new WrapperPlayClientPlayerPosition(event);

        executor.execute(() -> {
            data.updatePosition(
                    packet.getPosition().getX(),
                    packet.getPosition().getY(),
                    packet.getPosition().getZ()
            );

            // Check for teleportation anomalies
            detectionManager.checkTeleportAnomaly(player, data);
        });
    }

    private void handlePlayerPositionRotation(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientPlayerPositionAndRotation packet = new WrapperPlayClientPlayerPositionAndRotation(event);

        executor.execute(() -> {
            data.updatePosition(
                    packet.getPosition().getX(),
                    packet.getPosition().getY(),
                    packet.getPosition().getZ()
            );
            data.updateRotation(packet.getYaw(), packet.getPitch());

            detectionManager.checkTeleportAnomaly(player, data);
        });
    }

    private void handlePlayerRotation(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientPlayerRotation packet = new WrapperPlayClientPlayerRotation(event);

        executor.execute(() -> {
            data.updateRotation(packet.getYaw(), packet.getPitch());

            // Check for camera rotation without body movement
            detectionManager.checkCameraDesync(player, data);
        });
    }

    private void handlePlayerFlying(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientPlayerFlying packet = new WrapperPlayClientPlayerFlying(event);

        executor.execute(() -> {
            data.setOnGround(packet.isOnGround());
            data.updateLastPacketTime();
        });
    }

    private void handleInteractEntity(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientInteractEntity packet = new WrapperPlayClientInteractEntity(event);

        executor.execute(() -> {
            // Check if player is interacting with entities far from their position
            detectionManager.checkEntityInteraction(player, data, packet.getEntityId());
        });
    }

    private void handlePlayerDigging(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientPlayerDigging packet = new WrapperPlayClientPlayerDigging(event);

        executor.execute(() -> {
            // Check if player is breaking blocks far from their position
            detectionManager.checkBlockInteraction(player, data, packet.getBlockPosition());
        });
    }

    private void handleBlockPlacement(@NotNull PacketReceiveEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayClientPlayerBlockPlacement packet = new WrapperPlayClientPlayerBlockPlacement(event);

        executor.execute(() -> {
            // Check if player is placing blocks far from their position
            detectionManager.checkBlockInteraction(player, data, packet.getBlockPosition());
        });
    }

    private void handleChunkData(@NotNull PacketSendEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayServerChunkData packet = new WrapperPlayServerChunkData(event);
        final Column column = packet.getColumn();

        executor.execute(() -> {
            final int chunkX = column.getX();
            final int chunkZ = column.getZ();

            // Track chunk loads
            data.addLoadedChunk(chunkX, chunkZ);

            // Check if chunk is being loaded far from player's position
            detectionManager.checkChunkLoad(player, data, chunkX, chunkZ);
        });
    }

    private void handleUnloadChunk(@NotNull PacketSendEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayServerUnloadChunk packet = new WrapperPlayServerUnloadChunk(event);

        executor.execute(() -> {
            final int chunkX = packet.getChunkX();
            final int chunkZ = packet.getChunkZ();

            // Track chunk unloads
            data.removeLoadedChunk(chunkX, chunkZ);

            // Check if chunk is being unloaded far from player's position
            detectionManager.checkChunkUnload(player, data, chunkX, chunkZ);
        });
    }

    private void handleUpdateLight(@NotNull PacketSendEvent event, @NotNull Player player, @NotNull PlayerData data) {
        final WrapperPlayServerUpdateLight packet = new WrapperPlayServerUpdateLight(event);

        executor.execute(() -> {
            final com.github.retrooper.packetevents.protocol.world.chunk.ChunkPosition chunkPos = packet.getChunkPosition();
            final int chunkX = chunkPos.getChunkX();
            final int chunkZ = chunkPos.getChunkZ();

            // Light updates can indicate chunk exploration
            detectionManager.checkLightUpdate(player, data, chunkX, chunkZ);
        });
    }
}