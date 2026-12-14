package it.unisa.telerehab.session;

/**
 * How close a vital sign is to its safety limit (US-61, D-39).
 * <p>
 * The status is computed here, in the model, so the rule is tested without JavaFX and the
 * Session Monitor only shows it, with colour and text (never colour alone).
 * <ul>
 *   <li>{@link #OVER_LIMIT}: strictly greater than the limit, the same rule as the safety pause
 *       (D-12), so the limit itself is not over;</li>
 *   <li>{@link #NEAR_LIMIT}: from {@link #CLOSE_TO_THRESHOLD} (90%) of the limit up to the
 *       limit;</li>
 *   <li>{@link #NORMAL}: below 90% of the limit.</li>
 * </ul>
 * The limits are the max safe heart rate of the current exercise,
 * {@link SafetyMonitor#PAIN_CRITICAL_LIMIT} for pain and {@link #FATIGUE_THRESHOLD} for fatigue.
 */
public enum VitalStatus {

    NORMAL("Normal"),
    NEAR_LIMIT("Near limit"),
    OVER_LIMIT("Over limit");

    /**
     * A value is close to its limit from this fraction of it (90%, D-14, D-39). The same
     * constant is used by the Adaptive mode (US-33, US-34).
     */
    public static final double CLOSE_TO_THRESHOLD = 0.90;

    /** Fatigue limit on the 0-10 scale (D-14); proposed, not clinically validated. */
    public static final int FATIGUE_THRESHOLD = 8;

    private final String displayName;

    VitalStatus(String displayName) {
        this.displayName = displayName;
    }

    /** @return the text shown next to the colour, for example "Near limit" */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @param value the measured value
     * @param limit the safety limit of the value, greater than 0
     * @return the status of the value compared with its limit
     */
    public static VitalStatus of(double value, double limit) {
        if (value > limit) {
            return OVER_LIMIT;
        }
        if (value >= limit * CLOSE_TO_THRESHOLD) {
            return NEAR_LIMIT;
        }
        return NORMAL;
    }

    /**
     * @param heartRateBpm     the measured heart rate
     * @param maxSafeHeartRate the max safe heart rate of the current exercise
     * @return the status of the heart rate
     */
    public static VitalStatus ofHeartRate(double heartRateBpm, int maxSafeHeartRate) {
        return of(heartRateBpm, maxSafeHeartRate);
    }

    /** @return the status of the pain score compared with {@link SafetyMonitor#PAIN_CRITICAL_LIMIT} */
    public static VitalStatus ofPain(int painScore) {
        return of(painScore, SafetyMonitor.PAIN_CRITICAL_LIMIT);
    }

    /** @return the status of the fatigue index compared with {@link #FATIGUE_THRESHOLD} */
    public static VitalStatus ofFatigue(double fatigueIndex) {
        return of(fatigueIndex, FATIGUE_THRESHOLD);
    }
}