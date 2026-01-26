package me.sunmc.fcam.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called when an action is about to be executed on a player
 * <p>
 * This event is cancellable - cancelling it will prevent
 * the action from being executed.
 * <p>
 * This event is fired synchronously on the main thread.
 *
 * @author SunMC
 * @version 1.0.0
 */
class ActionEvent extends AntiCamEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final ActionType actionType;
    private final int totalViolations;
    private boolean cancelled;

    public ActionEvent(@NotNull Player player, @NotNull ActionType actionType, int totalViolations) {
        super(false); // Sync (actions run on main thread)
        this.player = player;
        this.actionType = actionType;
        this.totalViolations = totalViolations;
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    /**
     * Get the player the action is being executed on
     *
     * @return Player
     */
    @NotNull
    public Player getPlayer() {
        return player;
    }

    /**
     * Get the type of action being executed
     *
     * @return Action type
     */
    @NotNull
    public ActionType getActionType() {
        return actionType;
    }

    /**
     * Get the total violation level that triggered this action
     *
     * @return Total violations
     */
    public int getTotalViolations() {
        return totalViolations;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * Enum representing the type of action being taken
     */
    public enum ActionType {
        /**
         * Player is being kicked
         */
        KICK,

        /**
         * Player is being banned
         */
        BAN,

        /**
         * Player is being warned
         */
        WARN,

        /**
         * Custom command is being executed
         */
        COMMAND
    }
}