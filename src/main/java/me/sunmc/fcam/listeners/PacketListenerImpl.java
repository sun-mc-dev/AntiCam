package me.sunmc.fcam.listeners;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.world.chunk.Column;
import com.github.retrooper.packetevents.wrapper.play.client.*;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUnloadChunk;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateLight;
import me.sunmc.fcam.AntiCam;
import me.sunmc.fcam.managers.DetectionManager;
import me.sunmc.fcam.util.PlayerData;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * High-performance packet listener using PacketEvents
 * All packet processing is done asynchronously
 *
 * @author SunMC
 */
public class PacketListenerImpl implements PacketListener {

    private final AntiCam plugin;
    private final DetectionManager detectionManager;

    public PacketListenerImpl(AntiCam plugin) {
        this.plugin = plugin;
        this.detectionManager = plugin.getDetectionManager();
    }

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.isCancelled()) return;

        Player player = (Player) event.getPlayer();
        if (player == null) return;

        UUID uuid = player.getUniqueId();
        PlayerData data = detectionManager.getPlayerData(uuid);

        if (data == null || data.isBypass()) return;

        // Process packets asynchronously
        switch (event.getPacketType()) {
            case PacketType.Play.Client.PLAYER_POSITION -> handlePlayerPosition(event, player, data);
            case PacketType.Play.Client.PLAYER_POSITION_AND_ROTATION ->
                    handlePlayerPositionRotation(event, player, data);
            case PacketType.Play.Client.PLAYER_ROTATION -> handlePlayerRotation(event, player, data);
            case PacketType.Play.Client.PLAYER_FLYING -> handlePlayerFlying(event, player, data);
            case PacketType.Play.Client.INTERACT_ENTITY -> handleInteractEntity(event, player, data);
            case PacketType.Play.Client.PLAYER_DIGGING -> handlePlayerDigging(event, player, data);
            case PacketType.Play.Client.PLAYER_BLOCK_PLACEMENT -> handleBlockPlacement(event, player, data);
        }
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.isCancelled()) return;

        Player player = (Player) event.getPlayer();
        if (player == null) return;

        UUID uuid = player.getUniqueId();
        PlayerData data = detectionManager.getPlayerData(uuid);

        if (data == null || data.isBypass()) return;

        // Monitor server packets for chunk data
        switch (event.getPacketType()) {
            case PacketType.Play.Server.CHUNK_DATA -> handleChunkData(event, player, data);
            case PacketType.Play.Server.UNLOAD_CHUNK -> handleUnloadChunk(event, player, data);
            case PacketType.Play.Server.MAP_CHUNK_BULK -> handleMapChunkBulk(event, player, data);
            case PacketType.Play.Server.UPDATE_LIGHT -> handleUpdateLight(event, player, data);
        }
    }

    private void handlePlayerPosition(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientPlayerPosition packet = new WrapperPlayClientPlayerPosition(event);

        plugin.getAsyncExecutor().execute(() -> {
            data.updatePosition(
                    packet.getPosition().getX(),
                    packet.getPosition().getY(),
                    packet.getPosition().getZ()
            );

            // Check for teleportation anomalies
            detectionManager.checkTeleportAnomaly(player, data);
        });
    }

    private void handlePlayerPositionRotation(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientPlayerPositionAndRotation packet = new WrapperPlayClientPlayerPositionAndRotation(event);

        plugin.getAsyncExecutor().execute(() -> {
            data.updatePosition(
                    packet.getPosition().getX(),
                    packet.getPosition().getY(),
                    packet.getPosition().getZ()
            );
            data.updateRotation(packet.getYaw(), packet.getPitch());

            detectionManager.checkTeleportAnomaly(player, data);
        });
    }

    private void handlePlayerRotation(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientPlayerRotation packet = new WrapperPlayClientPlayerRotation(event);

        plugin.getAsyncExecutor().execute(() -> {
            data.updateRotation(packet.getYaw(), packet.getPitch());

            // Check for camera rotation without body movement
            detectionManager.checkCameraDesync(player, data);
        });
    }

    private void handlePlayerFlying(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientPlayerFlying packet = new WrapperPlayClientPlayerFlying(event);

        plugin.getAsyncExecutor().execute(() -> {
            data.setOnGround(packet.isOnGround());
            data.updateLastPacketTime();
        });
    }

    private void handleInteractEntity(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientInteractEntity packet = new WrapperPlayClientInteractEntity(event);

        plugin.getAsyncExecutor().execute(() -> {
            // Check if player is interacting with entities far from their position
            detectionManager.checkEntityInteraction(player, data, packet.getEntityId());
        });
    }

    private void handlePlayerDigging(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientPlayerDigging packet = new WrapperPlayClientPlayerDigging(event);

        plugin.getAsyncExecutor().execute(() -> {
            // Check if player is breaking blocks far from their position
            detectionManager.checkBlockInteraction(player, data, packet.getBlockPosition());
        });
    }

    private void handleBlockPlacement(PacketReceiveEvent event, Player player, PlayerData data) {
        WrapperPlayClientPlayerBlockPlacement packet = new WrapperPlayClientPlayerBlockPlacement(event);

        plugin.getAsyncExecutor().execute(() -> {
            // Check if player is placing blocks far from their position
            detectionManager.checkBlockInteraction(player, data, packet.getBlockPosition());
        });
    }

    private void handleChunkData(PacketSendEvent event, Player player, PlayerData data) {
        WrapperPlayServerChunkData packet = new WrapperPlayServerChunkData(event);
        Column column = packet.getColumn();

        plugin.getAsyncExecutor().execute(() -> {
            int chunkX = column.getX();
            int chunkZ = column.getZ();

            // Track chunk loads
            data.addLoadedChunk(chunkX, chunkZ);

            // Check if chunk is being loaded far from player's position
            detectionManager.checkChunkLoad(player, data, chunkX, chunkZ);
        });
    }

    private void handleUnloadChunk(PacketSendEvent event, Player player, PlayerData data) {
        WrapperPlayServerUnloadChunk packet = new WrapperPlayServerUnloadChunk(event);

        plugin.getAsyncExecutor().execute(() -> {
            int chunkX = packet.getChunkX();
            int chunkZ = packet.getChunkZ();

            // Track chunk unloads
            data.removeLoadedChunk(chunkX, chunkZ);

            // Check if chunk is being unloaded far from player's position
            detectionManager.checkChunkUnload(player, data, chunkX, chunkZ);
        });
    }

    private void handleMapChunkBulk(PacketSendEvent event, Player player, PlayerData data) {
        // Handle bulk chunk loading for older versions or mass chunk sends
        plugin.getAsyncExecutor().execute(() -> {
            detectionManager.checkBulkChunkLoad(player, data);
        });
    }

    private void handleUpdateLight(PacketSendEvent event, Player player, PlayerData data) {
        WrapperPlayServerUpdateLight packet = new WrapperPlayServerUpdateLight(event);

        plugin.getAsyncExecutor().execute(() -> {
            int chunkX = packet.getChunkX();
            int chunkZ = packet.getChunkZ();

            // Light updates can indicate chunk exploration
            detectionManager.checkLightUpdate(player, data, chunkX, chunkZ);
        });
    }
}