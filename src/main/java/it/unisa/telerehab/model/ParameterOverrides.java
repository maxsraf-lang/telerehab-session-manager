package it.unisa.telerehab.model;

import java.util.Objects;
import java.util.Optional;

/**
 * Values of an exercise that one protocol changes for itself (US-27, D-05, C-25): duration or
 * repetitions, and intensity. Each value is optional: a missing value means "use the catalog".
 * <p>
 * Immutable and compared by its values: an edit creates a new object, so the previous one can be
 * kept as it is to undo the edit (Command + Memento, US-28). Name, district and max safe HR are
 * not here on purpose: they say which exercise it is, and the max safe HR is the threshold of the
 * safety pause (US-24), so they always come from the catalog.
 * <p>
 * The values are checked with the same constants and messages as {@link Exercise}, so no number
 * or message is written twice (DRY).
 */
public final class ParameterOverrides {

    private static final ParameterOverrides NONE = new ParameterOverrides(null, null, null);

    private final Integer durationSeconds;
    private final Integer targetRepetitions;
    private final Integer intensity;

    private ParameterOverrides(Integer durationSeconds, Integer targetRepetitions,
                               Integer intensity) {
        this.durationSeconds = durationSeconds;
        this.targetRepetitions = targetRepetitions;
        this.intensity = intensity;
    }

    /** @return the overrides with no value: every parameter comes from the catalog */
    public static ParameterOverrides none() {
        return NONE;
    }

    /**
     * Creates the overrides of one protocol item. Pass {@code null} for a value that follows the
     * catalog.
     *
     * @param durationSeconds   new duration in seconds, greater than 0, or null
     * @param targetRepetitions new number of repetitions, greater than 0, or null
     * @param intensity         new intensity from {@link Exercise#MIN_INTENSITY} to
     *                          {@link Exercise#MAX_INTENSITY}, or null
     * @return the overrides
     * @throws IllegalArgumentException if a value is out of range or both duration and
     *                                  repetitions are given (an exercise uses only one of them)
     */
    public static ParameterOverrides of(Integer durationSeconds, Integer targetRepetitions,
                                        Integer intensity) {
        if (durationSeconds != null && targetRepetitions != null) {
            throw new IllegalArgumentException(Exercise.BOTH_AMOUNTS_MESSAGE);
        }
        if (durationSeconds != null && durationSeconds <= 0) {
            throw new IllegalArgumentException(Exercise.DURATION_NOT_POSITIVE_MESSAGE);
        }
        if (targetRepetitions != null && targetRepetitions <= 0) {
            throw new IllegalArgumentException(Exercise.REPETITIONS_NOT_POSITIVE_MESSAGE);
        }
        if (intensity != null
                && (intensity < Exercise.MIN_INTENSITY || intensity > Exercise.MAX_INTENSITY)) {
            throw new IllegalArgumentException(Exercise.INTENSITY_RANGE_MESSAGE);
        }
        if (durationSeconds == null && targetRepetitions == null && intensity == null) {
            return NONE;
        }
        return new ParameterOverrides(durationSeconds, targetRepetitions, intensity);
    }

    public Optional<Integer> getDurationSeconds() {
        return Optional.ofNullable(durationSeconds);
    }

    public Optional<Integer> getTargetRepetitions() {
        return Optional.ofNullable(targetRepetitions);
    }

    public Optional<Integer> getIntensity() {
        return Optional.ofNullable(intensity);
    }

    /** @return {@code true} if no value is overridden */
    public boolean isNone() {
        return durationSeconds == null && targetRepetitions == null && intensity == null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ParameterOverrides)) {
            return false;
        }
        ParameterOverrides other = (ParameterOverrides) o;
        return Objects.equals(durationSeconds, other.durationSeconds)
                && Objects.equals(targetRepetitions, other.targetRepetitions)
                && Objects.equals(intensity, other.intensity);
    }

    @Override
    public int hashCode() {
        return Objects.hash(durationSeconds, targetRepetitions, intensity);
    }

    @Override
    public String toString() {
        return "ParameterOverrides[duration=" + durationSeconds + ", repetitions="
                + targetRepetitions + ", intensity=" + intensity + "]";
    }
}
