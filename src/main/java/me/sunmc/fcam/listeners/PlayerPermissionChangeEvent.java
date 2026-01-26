package me.sunmc.fcam.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player's permission changes
 * <p>
 * This is a custom event that would be fired by permission plugins
 * like LuckPerms, PermissionsEx, etc. If no such event is available,
 * we can use periodic permission checks instead.
 * <p>
 * Note: This event may not be fired by all permission plugins.
 * Consider implementing a fallback mechanism if needed.
 *
 * @author SunMC
 * @version 1.0.0
 */
public class PlayerPermissionChangeEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String permission;
    private final boolean newValue;

    public PlayerPermissionChangeEvent(@NotNull Player player, @NotNull String permission, boolean newValue) {
        super(player);
        this.permission = permission;
        this.newValue = newValue;
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    /**
     * Get the permission that changed
     *
     * @return Permission node
     */
    @NotNull
    public String getPermission() {
        return permission;
    }

    /**
     * Get the new permission value
     *
     * @return true if player now has permission, false if removed
     */
    public boolean getNewValue() {
        return newValue;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}