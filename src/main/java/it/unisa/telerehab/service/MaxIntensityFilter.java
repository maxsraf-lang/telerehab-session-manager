package it.unisa.telerehab.service;

import it.unisa.telerehab.model.Exercise;

/**
 * Hides the exercises whose intensity is above a maximum chosen by the clinician, so the
 * patient is not overloaded (US-42). An exercise at the maximum is shown. A concrete
 * {@link ExerciseFilter}.
 */
public final class MaxIntensityFilter implements ExerciseFilter {

    public static final String MAX_INTENSITY_RANGE_MESSAGE =
            "The maximum intensity must be between " + Exercise.MIN_INTENSITY + " and "
                    + Exercise.MAX_INTENSITY + ".";

    private final int maxIntensity;

    /**
     * @param maxIntensity the highest intensity shown, from {@value Exercise#MIN_INTENSITY} to
     *                     {@value Exercise#MAX_INTENSITY}
     * @throws IllegalArgumentException if {@code maxIntensity} is outside that range
     */
    public MaxIntensityFilter(int maxIntensity) {
        if (maxIntensity < Exercise.MIN_INTENSITY || maxIntensity > Exercise.MAX_INTENSITY) {
            throw new IllegalArgumentException(MAX_INTENSITY_RANGE_MESSAGE);
        }
        this.maxIntensity = maxIntensity;
    }

    /** @return the highest intensity shown */
    public int getMaxIntensity() {
        return maxIntensity;
    }

    /** @return true if the exercise's intensity is at most the maximum */
    @Override
    public boolean isShown(Exercise exercise) {
        return exercise.getIntensity() <= maxIntensity;
    }
}