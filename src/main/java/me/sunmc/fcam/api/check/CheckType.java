package me.sunmc.fcam.api.check;

/**
 * Enum representing all available check types
 *
 * @author SunMC
 * @version 1.0.0
 */
public enum CheckType {

    /**
     * Detects chunks being loaded far from player position
     */
    CHUNK_LOAD("ChunkLoad", "Detects chunks loaded far from player"),

    /**
     * Detects chunks being unloaded far from player position
     */
    CHUNK_UNLOAD("ChunkUnload", "Detects chunks unloaded far from player"),

    /**
     * Detects rapid chunk loading (exploration)
     */
    BULK_CHUNK("BulkChunk", "Detects rapid chunk loading"),

    /**
     * Detects suspicious light updates
     */
    LIGHT_UPDATE("LightUpdate", "Detects suspicious light update patterns"),

    /**
     * Detects entity interaction beyond normal reach
     */
    ENTITY_INTERACTION("EntityInteraction", "Detects impossible entity reach"),

    /**
     * Detects block interaction beyond normal reach
     */
    BLOCK_INTERACTION("BlockInteraction", "Detects impossible block reach"),

    /**
     * Detects impossible movement speeds
     */
    TELEPORT_ANOMALY("TeleportAnomaly", "Detects impossible movement"),

    /**
     * Detects camera rotation without body movement
     */
    CAMERA_DESYNC("CameraDesync", "Detects camera/body desync"),

    /**
     * Custom check (for third-party implementations)
     */
    CUSTOM("Custom", "Custom check");

    private final String name;
    private final String description;

    CheckType(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}