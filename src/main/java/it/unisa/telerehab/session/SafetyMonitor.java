package it.unisa.telerehab.session;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.Exercise;

/**
 * Checks every telemetry sample of a session against the safety limits (US-24, D-12).
 * <p>
 * It is a {@link SessionListener} registered on the session (Observer): the session never calls
 * it by name. When a sample exceeds a limit it asks the session to enter Safety-Paused through
 * {@link SafetyPauseHandler}, passing every cause of that sample in one call, so the alert lists
 * them together.
 * <p>
 * Heart rate: a cause when HR is strictly greater than the max safe heart rate of the current
 * exercise (A-12). The current exercise is read on every sample, so the limit follows the
 * exercise when whole protocols run (Sprint 3).
 * <p>
 * The monitor keeps no state: it reports a cause on every sample that exceeds a limit, and the
 * session state decides whether to act on it (only Running accepts {@code safetyPause}).
 * One monitor per session, created by {@code SessionService}.
 */
public final class SafetyMonitor implements SessionListener {

    static final String HANDLER_REQUIRED_MESSAGE = "A safety pause handler is required.";
    static final String CURRENT_EXERCISE_REQUIRED_MESSAGE =
            "The supplier of the current exercise is required.";

    private final SafetyPauseHandler handler;
    private final Supplier<Exercise> currentExercise;

    /**
     * @param handler         receives the safety pause request, usually the session; not null
     * @param currentExercise gives the exercise in progress, usually
     *                        {@code session::getCurrentExercise}; not null
     * @throws NullPointerException if an argument is null
     */
    public SafetyMonitor(SafetyPauseHandler handler, Supplier<Exercise> currentExercise) {
        this.handler = Objects.requireNonNull(handler, HANDLER_REQUIRED_MESSAGE);
        this.currentExercise = Objects.requireNonNull(currentExercise,
                CURRENT_EXERCISE_REQUIRED_MESSAGE);
    }

    @Override
    public void onSample(TelemetrySample sample) {
        List<SafetyCause> causes = causesOf(sample);
        if (!causes.isEmpty()) {
            handler.safetyPause(List.copyOf(causes));
        }
    }

    /**
     * @param sample the sample to check
     * @return every exceeded limit, empty if the sample is safe
     */
    private List<SafetyCause> causesOf(TelemetrySample sample) {
        List<SafetyCause> causes = new ArrayList<>();

        int maxSafeHeartRate = currentExercise.get().getMaxSafeHeartRate();
        double heartRate = sample.getHeartRateBpm();
        if (heartRate > maxSafeHeartRate) {
            causes.add(new SafetyCause(SafetyCause.Type.HEART_RATE, heartRate, maxSafeHeartRate));
        }

        return causes;
    }
}