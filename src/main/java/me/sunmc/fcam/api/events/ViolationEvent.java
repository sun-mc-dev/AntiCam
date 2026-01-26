package me.sunmc.fcam.api.events;

import me.sunmc.fcam.api.check.CheckType;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player triggers a detection check
 * <p>
 * This event is cancellable - cancelling it will prevent
 * the violation from being added.
 * <p>
 * This event is fired asynchronously.
 *
 * @author SunMC
 * @version 1.0.0
 */
public class ViolationEvent extends AntiCamEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final CheckType checkType;
    private final String details;
    private final int violationLevel;
    private final int totalViolations;
    private boolean cancelled;

    public ViolationEvent(@NotNull Player player, @NotNull CheckType checkType,
                          @NotNull String details, int violationLevel, int totalViolations) {
        super(true); // Async
        this.player = player;
        this.checkType = checkType;
        this.details = details;
        this.violationLevel = violationLevel;
        this.totalViolations = totalViolations;
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    /**
     * Get the player who triggered the violation
     *
     * @return Player
     */
    @NotNull
    public Player getPlayer() {
        return player;
    }

    /**
     * Get the type of check that was triggered
     *
     * @return Check type
     */
    @NotNull
    public CheckType getCheckType() {
        return checkType;
    }

    /**
     * Get detailed information about the violation
     *
     * @return Details string
     */
    @NotNull
    public String getDetails() {
        return details;
    }

    /**
     * Get the violation level being added
     *
     * @return Violation level for this specific trigger
     */
    public int getViolationLevel() {
        return violationLevel;
    }

    /**
     * Get the total violation level after this violation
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
}
