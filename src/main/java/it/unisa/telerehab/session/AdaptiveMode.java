package it.unisa.telerehab.session;

import it.unisa.telerehab.model.Exercise;

/**
 * Adaptive execution mode (US-33, US-34, D-14): the exercises run once, in order, and the run
 * adapts to how the patient answered the exercise just finished.
 * <ul>
 *   <li>US-33 (A-18): if the peak heart rate of the previous exercise was at least
 *       {@link VitalStatus#CLOSE_TO_THRESHOLD} (90%) of its max safe heart rate, a recovery rest
 *       of {@link #ADAPTIVE_REST_SECONDS} is inserted before the next exercise;</li>
 *   <li>US-34 (A-20): if the peak fatigue of the previous exercise was at least 90% of
 *       {@link VitalStatus#FATIGUE_THRESHOLD} (8, so 7.2), the next exercise is reduced by
 *       {@link #NEXT_EXERCISE_REDUCTION} (25%): its duration, or its repetitions for a
 *       repetition exercise.</li>
 * </ul>
 * Both rules can apply after the same exercise: first the rest, then the reduced exercise (D-14).
 * It is one of the strategies of {@link ProtocolRun} (D-40); the run does not change.
 */
public final class AdaptiveMode implements ExecutionMode {

    static final String DISPLAY_NAME = "Adaptive";
    static final int ONE_CYCLE = 1;
    static final int NO_REST_SECONDS = 0;

    /** Recovery rest inserted after an exercise with the heart rate close to its limit (D-14). */
    public static final int ADAPTIVE_REST_SECONDS = 30;

    /** Fraction removed from the next exercise after high fatigue (D-14): 25%. */
    public static final double NEXT_EXERCISE_REDUCTION = 0.25;

    /** A reduced exercise keeps at least one second or one repetition. */
    static final int MIN_AMOUNT = 1;

    @Override
    public String getDisplayName() {
        return DISPLAY_NAME;
    }

    @Override
    public int getCycles() {
        return ONE_CYCLE;
    }

    /**
     * @return {@link #ADAPTIVE_REST_SECONDS} if the peak heart rate of {@code previous} reached
     *         90% of the max safe heart rate of that exercise, otherwise 0 (US-33)
     */
    @Override
    public int getRestSecondsAfter(ExerciseResult previous) {
        double closeToLimit = previous.exercise().getMaxSafeHeartRate()
                * VitalStatus.CLOSE_TO_THRESHOLD;
        if (previous.peakHeartRateBpm() >= closeToLimit) {
            return ADAPTIVE_REST_SECONDS;
        }
        return NO_REST_SECONDS;
    }

    /**
     * @return {@code next} unchanged if the peak fatigue of {@code previous} stayed under 90% of
     *         {@link VitalStatus#FATIGUE_THRESHOLD}; otherwise a copy of {@code next} with its
     *         duration (or repetitions) reduced by 25%, rounded, at least 1 (US-34). The
     *         exercise in the protocol and in the catalog does not change.
     */
    @Override
    public Exercise prepareNext(Exercise next, ExerciseResult previous) {
        double closeToThreshold = VitalStatus.FATIGUE_THRESHOLD * VitalStatus.CLOSE_TO_THRESHOLD;
        if (previous.peakFatigueIndex() < closeToThreshold) {
            return next;
        }
        return reduced(next);
    }

    /** @return a copy of the exercise with its duration or repetitions reduced by 25% */
    private static Exercise reduced(Exercise exercise) {
        Exercise.Builder builder = exercise.toBuilder();
        if (exercise.getDurationSeconds() != null) {
            builder.durationSeconds(reduce(exercise.getDurationSeconds()));
        } else {
            builder.targetRepetitions(reduce(exercise.getTargetRepetitions()));
        }
        return builder.build();
    }

    private static int reduce(int amount) {
        long reduced = Math.round(amount * (1 - NEXT_EXERCISE_REDUCTION));
        return (int) Math.max(MIN_AMOUNT, reduced);
    }
}