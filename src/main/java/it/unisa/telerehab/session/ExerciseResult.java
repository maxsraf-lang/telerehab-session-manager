package it.unisa.telerehab.session;

import it.unisa.telerehab.model.Exercise;
import java.util.Objects;

/**
 * What an {@link ExecutionMode} needs to know about the exercise just finished (D-22): the
 * exercise and the highest heart rate and fatigue measured while it ran (US-33, US-34).
 *
 * @param exercise          the exercise as it was executed, not null
 * @param peakHeartRateBpm  the highest heart rate of the exercise, in bpm
 * @param peakFatigueIndex  the highest fatigue index of the exercise, from 0 to 10
 */
public record ExerciseResult(Exercise exercise, double peakHeartRateBpm, double peakFatigueIndex) {

    static final String EXERCISE_REQUIRED_MESSAGE = "The finished exercise is required.";

    /** @throws NullPointerException if {@code exercise} is null */
    public ExerciseResult {
        Objects.requireNonNull(exercise, EXERCISE_REQUIRED_MESSAGE);
    }
}
