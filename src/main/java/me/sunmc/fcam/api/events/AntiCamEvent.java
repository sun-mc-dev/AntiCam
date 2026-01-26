package me.sunmc.fcam.api.events;


import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Base class for all AntiCam API events
 *
 * @author SunMC
 * @version 1.0.0
 */
public abstract class AntiCamEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    public AntiCamEvent() {
        super(true); // Async by default
    }

    public AntiCamEvent(boolean async) {
        super(async);
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}