package it.unisa.telerehab.session;

import it.unisa.telerehab.model.Exercise;

/**
 * Adaptive execution mode (US-33, US-34, D-14): the exercises run once, in order, and the run
 * adapts to how the patient answered the exercise just finished.
 * <ul>
 *   <li>US-33 (A-18): if the peak heart rate of the previous exercise was at least
 *       {@link VitalStatus#CLOSE_TO_THRESHOLD} (90%) of its max safe heart rate, a recovery rest
 *       of {@link #ADAPTIVE_REST_SECONDS} is inserted before the next exercise;</li>
 *   <li>US-34 (A-20): the next exercise is reduced when the fatigue was close to its
 *       threshold.</li>
 * </ul>
 * It is one of the strategies of {@link ProtocolRun} (D-40); the run does not change.
 */
public final class AdaptiveMode implements ExecutionMode {

    static final String DISPLAY_NAME = "Adaptive";
    static final int ONE_CYCLE = 1;
    static final int NO_REST_SECONDS = 0;

    /** Recovery rest inserted after an exercise with the heart rate close to its limit (D-14). */
    public static final int ADAPTIVE_REST_SECONDS = 30;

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

    /** @return the next exercise unchanged; the reduction for fatigue comes with A-20 (US-34) */
    @Override
    public Exercise prepareNext(Exercise next, ExerciseResult previous) {
        return next;
    }
}