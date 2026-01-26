package me.sunmc.fcam.impl;

import me.sunmc.fcam.api.check.Check;
import me.sunmc.fcam.api.check.CheckType;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe implementation of the Check interface
 * <p>
 * Uses atomic types to ensure thread-safety without explicit synchronization,
 * allowing high-performance concurrent access.
 *
 * @author SunMC
 * @version 1.0.0
 */
public final class CheckImpl implements Check {

    private final CheckType type;
    private final String name;
    private final String description;

    private final AtomicBoolean enabled;
    private final AtomicInteger violationLevel;
    private final AtomicReference<Double> maxValue;

    /**
     * Construct a new Check implementation
     *
     * @param type           Check type
     * @param enabled        Initial enabled state
     * @param violationLevel Violation level when triggered
     * @param maxValue       Maximum value for this check's parameter
     */
    public CheckImpl(@NotNull CheckType type, boolean enabled, int violationLevel, double maxValue) {
        this.type = type;
        this.name = type.getName();
        this.description = type.getDescription();
        this.enabled = new AtomicBoolean(enabled);
        this.violationLevel = new AtomicInteger(violationLevel);
        this.maxValue = new AtomicReference<>(maxValue);
    }

    @NotNull
    @Override
    public CheckType getType() {
        return type;
    }

    @NotNull
    @Override
    public String getName() {
        return name;
    }

    @NotNull
    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public boolean isEnabled() {
        return enabled.get();
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled.set(enabled);
    }

    @Override
    public int getViolationLevel() {
        return violationLevel.get();
    }

    @Override
    public void setViolationLevel(int vl) {
        if (vl < 0) {
            throw new IllegalArgumentException("Violation level cannot be negative");
        }
        this.violationLevel.set(vl);
    }

    @Override
    public double getMaxValue() {
        return maxValue.get();
    }

    @Override
    public void setMaxValue(double maxValue) {
        if (maxValue < 0) {
            throw new IllegalArgumentException("Max value cannot be negative");
        }
        this.maxValue.set(maxValue);
    }

    @Override
    public String toString() {
        return String.format("Check{type=%s, enabled=%s, vl=%d, maxValue=%.2f}",
                type, enabled.get(), violationLevel.get(), maxValue.get());
    }
}