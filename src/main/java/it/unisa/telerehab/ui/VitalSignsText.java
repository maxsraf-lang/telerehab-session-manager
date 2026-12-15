package it.unisa.telerehab.ui;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.session.SafetyMonitor;
import it.unisa.telerehab.session.VitalStatus;

/**
 * Texts and values of the Session Monitor that depend on the limits (A-19, A-21, A-23): status of
 * each vital sign with its limit, style class of the status, progress of the exercise, rest
 * countdown and reduction of an exercise by the Adaptive mode.
 * <p>
 * Presentation only, without JavaFX, so it can be unit tested (as {@code TelemetryText}). Every
 * limit comes from its constant or from the exercise, never written here (D-14, D-39).
 */
final class VitalSignsText {

    static final String STATUS_FORMAT = "%s (max %s)";
    static final String HEART_RATE_LIMIT_FORMAT = "%d bpm";
    static final String REST_FORMAT = "Rest %s";
    static final String REDUCED_DURATION_FORMAT = "Reduced from %d s to %d s";
    static final String REDUCED_REPETITIONS_FORMAT = "Reduced from %d to %d reps";
    static final String NO_REDUCTION = "";

    /** Style classes of the status in telerehab.css (D-35, D-39): colour next to the text. */
    static final String NORMAL_STYLE = "vital-normal";
    static final String NEAR_LIMIT_STYLE = "vital-near";
    static final String OVER_LIMIT_STYLE = "vital-over";
    /** All of them, removed before the new one is added. */
    static final List<String> STATUS_STYLES = List.of(NORMAL_STYLE, NEAR_LIMIT_STYLE,
            OVER_LIMIT_STYLE);

    private VitalSignsText() {
        // utility class
    }

    /**
     * @param heartRateBpm     the measured heart rate
     * @param maxSafeHeartRate the max safe heart rate of the current exercise
     * @return for example "Near limit (max 120 bpm)"
     */
    static String heartRateStatus(double heartRateBpm, int maxSafeHeartRate) {
        return statusText(VitalStatus.ofHeartRate(heartRateBpm, maxSafeHeartRate),
                String.format(Locale.ROOT, HEART_RATE_LIMIT_FORMAT, maxSafeHeartRate));
    }

    /** @return for example "Normal (max 8)", the limit of {@link VitalStatus#FATIGUE_THRESHOLD} */
    static String fatigueStatus(double fatigueIndex) {
        return statusText(VitalStatus.ofFatigue(fatigueIndex),
                String.valueOf(VitalStatus.FATIGUE_THRESHOLD));
    }

    /** @return for example "Over limit (max 7)", the limit of the {@link SafetyMonitor} */
    static String painStatus(int painScore) {
        return statusText(VitalStatus.ofPain(painScore),
                String.valueOf(SafetyMonitor.PAIN_CRITICAL_LIMIT));
    }

    /** @return the style class of telerehab.css for the status */
    static String styleClass(VitalStatus status) {
        return switch (status) {
            case OVER_LIMIT -> OVER_LIMIT_STYLE;
            case NEAR_LIMIT -> NEAR_LIMIT_STYLE;
            case NORMAL -> NORMAL_STYLE;
        };
    }

    /**
     * @param elapsedSeconds   seconds done of the current exercise
     * @param remainingSeconds seconds left of the current exercise
     * @return the fraction done, from 0 to 1; 0 when the duration is 0, so there is no division
     *         by zero
     */
    static double progress(int elapsedSeconds, int remainingSeconds) {
        int total = elapsedSeconds + remainingSeconds;
        if (total <= 0) {
            return 0;
        }
        return (double) elapsedSeconds / total;
    }

    /** @return for example "Rest 00:25", the countdown of the rest of the Adaptive mode (A-19) */
    static String restText(int restSecondsLeft) {
        return String.format(REST_FORMAT, DurationText.minutesSeconds(restSecondsLeft));
    }

    /**
     * @param planned  the current exercise as written in the protocol
     * @param executed the current exercise as executed, possibly prepared by the mode
     * @return for example "Reduced from 60 s to 45 s" (US-34, A-21); empty when the amount did
     *         not change or an exercise is missing
     */
    static String reductionText(Optional<Exercise> planned, Optional<Exercise> executed) {
        if (planned.isEmpty() || executed.isEmpty()) {
            return NO_REDUCTION;
        }
        Exercise before = planned.get();
        Exercise after = executed.get();
        if (before.getDurationSeconds() != null && after.getDurationSeconds() != null
                && after.getDurationSeconds() < before.getDurationSeconds()) {
            return String.format(Locale.ROOT, REDUCED_DURATION_FORMAT,
                    before.getDurationSeconds(), after.getDurationSeconds());
        }
        if (before.getTargetRepetitions() != null && after.getTargetRepetitions() != null
                && after.getTargetRepetitions() < before.getTargetRepetitions()) {
            return String.format(Locale.ROOT, REDUCED_REPETITIONS_FORMAT,
                    before.getTargetRepetitions(), after.getTargetRepetitions());
        }
        return NO_REDUCTION;
    }

    private static String statusText(VitalStatus status, String limit) {
        return String.format(Locale.ROOT, STATUS_FORMAT, status.getDisplayName(), limit);
    }
}