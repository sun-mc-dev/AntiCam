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

    @NotNull
    public Player getPlayer() {
        return player;
    }

    @NotNull
    public ActionType getActionType() {
        return actionType;
    }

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

    public enum ActionType {
        KICK,
        BAN,
        WARN,
        COMMAND
    }
}