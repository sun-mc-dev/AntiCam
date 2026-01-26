package me.sunmc.fcam.api.check;

import org.jetbrains.annotations.NotNull;

/**
 * Represents a detection check
 *
 * @author SunMC
 * @version 1.0.0
 */
public interface Check {

    /**
     * Get the check type
     *
     * @return Check type
     */
    @NotNull
    CheckType getType();

    /**
     * Get the check name
     *
     * @return Human-readable check name
     */
    @NotNull
    String getName();

    /**
     * Get the check description
     *
     * @return Check description
     */
    @NotNull
    String getDescription();

    /**
     * Check if this check is enabled
     *
     * @return true if enabled
     */
    boolean isEnabled();

    /**
     * Set whether this check is enabled
     *
     * @param enabled true to enable
     */
    void setEnabled(boolean enabled);

    /**
     * Get the violation level added when this check triggers
     *
     * @return Violation level
     */
    int getViolationLevel();

    /**
     * Set the violation level for this check
     *
     * @param vl Violation level
     */
    void setViolationLevel(int vl);

    /**
     * Get the maximum value for this check's parameter
     * <p>
     * For example:
     * - ChunkLoad: max distance
     * - EntityInteraction: max reach
     *
     * @return Maximum value
     */
    double getMaxValue();

    /**
     * Set the maximum value for this check
     *
     * @param maxValue Maximum value
     */
    void setMaxValue(double maxValue);
}