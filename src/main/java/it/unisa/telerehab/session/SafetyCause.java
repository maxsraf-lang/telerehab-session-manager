package it.unisa.telerehab.session;

import java.util.Objects;

/**
 * One reason for a safety pause, shown in the alert with its measured value and its limit
 * (US-24, D-12).
 * <p>
 * Immutable: the {@code SafetyMonitor} creates one cause per exceeded limit and passes the whole
 * list to the session in a single call, so the alert lists every cause together.
 *
 * @param type  what exceeded its limit
 * @param value measured value (beats per minute for {@link Type#HEART_RATE})
 * @param limit limit that was exceeded; the cause exists only when {@code value > limit}
 */
public record SafetyCause(Type type, double value, double limit) {

    static final String TYPE_REQUIRED_MESSAGE = "The type of a safety cause is required.";

    /** Kind of limit that was exceeded. */
        /** Kind of limit that was exceeded. */
    public enum Type {
        /** Heart rate above the max safe heart rate of the current exercise (A-12). */
        HEART_RATE,
        /** Pain score above {@code SafetyMonitor.PAIN_CRITICAL_LIMIT} (A-13). */
        PAIN
    }

    /**
     * @throws NullPointerException if {@code type} is null
     */
    public SafetyCause {
        Objects.requireNonNull(type, TYPE_REQUIRED_MESSAGE);
    }
}