package it.unisa.telerehab.model;

import java.util.Objects;
import java.util.UUID;

/**
 * A rehabilitation exercise of the catalog (US-01).
 * <p>
 * Immutable: all fields are final and there are no setters. An exercise is created with
 * {@code Exercise.builder()...build()} and edited with {@code toBuilder()...build()}, which keeps
 * the same {@link #getId() id}. Every validation rule lives in {@link Builder#build()}.
 * Exactly one of {@link #getDurationSeconds()} and {@link #getTargetRepetitions()} is set,
 * the other is {@code null}. Two exercises are equal when they have the same id.
 */
public final class Exercise {

    /** Lowest accepted intensity (inclusive). */
    public static final int MIN_INTENSITY = 0;
    /** Highest accepted intensity (inclusive). */
    public static final int MAX_INTENSITY = 10;
    /** Lowest accepted max safe heart rate in bpm (inclusive, D-01). */
    public static final int MIN_SAFE_HR = 40;
    /** Highest accepted max safe heart rate in bpm (inclusive, D-01). */
    public static final int MAX_SAFE_HR = 220;

    public static final String NAME_REQUIRED_MESSAGE = "Exercise name is required.";
    public static final String DISTRICT_REQUIRED_MESSAGE = "Anatomical district is required.";
    public static final String BOTH_AMOUNTS_MESSAGE =
            "Specify either duration or repetitions, not both.";
    public static final String NO_AMOUNT_MESSAGE = "Specify either duration or repetitions.";
    public static final String DURATION_NOT_POSITIVE_MESSAGE =
            "Duration must be greater than 0 seconds.";
    public static final String REPETITIONS_NOT_POSITIVE_MESSAGE =
            "Repetitions must be greater than 0.";
    public static final String INTENSITY_RANGE_MESSAGE =
            "Intensity must be between " + MIN_INTENSITY + " and " + MAX_INTENSITY + ".";
    public static final String HEART_RATE_RANGE_MESSAGE =
            "Max safe heart rate must be between " + MIN_SAFE_HR + " and " + MAX_SAFE_HR + " bpm.";

    private final UUID id;
    private final String name;
    private final AnatomicalDistrict district;
    private final Integer durationSeconds;
    private final Integer targetRepetitions;
    private final int intensity;
    private final int maxSafeHeartRate;

    private Exercise(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.district = b.district;
        this.durationSeconds = b.durationSeconds;
        this.targetRepetitions = b.targetRepetitions;
        this.intensity = b.intensity;
        this.maxSafeHeartRate = b.maxSafeHeartRate;
    }

    /**
     * @return an empty builder for a new exercise; {@code build()} gives it a new id
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Starts the edit of this exercise (US-04).
     *
     * @return a builder holding all the values of this exercise, id included, so the
     *         exercise built from it replaces this one
     */
    public Builder toBuilder() {
        Builder b = new Builder();
        b.id = this.id;
        b.name = this.name;
        b.district = this.district;
        b.durationSeconds = this.durationSeconds;
        b.targetRepetitions = this.targetRepetitions;
        b.intensity = this.intensity;
        b.maxSafeHeartRate = this.maxSafeHeartRate;
        return b;
    }

    /** @return the unique id, never null */
    public UUID getId() {
        return id;
    }

    /** @return the name, never blank */
    public String getName() {
        return name;
    }

    /** @return the trained body area, never null */
    public AnatomicalDistrict getDistrict() {
        return district;
    }

    /** @return the duration in seconds, or null if the exercise is based on repetitions */
    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    /** @return the target repetitions, or null if the exercise is based on duration */
    public Integer getTargetRepetitions() {
        return targetRepetitions;
    }

    /** @return the intensity, from {@value #MIN_INTENSITY} to {@value #MAX_INTENSITY} */
    public int getIntensity() {
        return intensity;
    }

    /** @return the max safe heart rate in bpm, from {@value #MIN_SAFE_HR} to {@value #MAX_SAFE_HR} */
    public int getMaxSafeHeartRate() {
        return maxSafeHeartRate;
    }

    /** Two exercises are equal when they have the same id, whatever their other values. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Exercise)) {
            return false;
        }
        Exercise other = (Exercise) o;
        return id.equals(other.id);
    }

    /** Consistent with {@link #equals(Object)}: based on the id only. */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    /** @return the name followed by the district, for example "Squat (Lower Limb)" */
    @Override
    public String toString() {
        return name + " (" + district + ")";
    }

    /**
     * Builds a valid {@link Exercise}. Setters return the builder, so calls can be chained:
     * {@code Exercise.builder().name("Squat").district(...).targetRepetitions(12)...build()}.
     */
    public static final class Builder {
        private UUID id;
        private String name;
        private AnatomicalDistrict district;
        private Integer durationSeconds;
        private Integer targetRepetitions;
        private int intensity;
        private int maxSafeHeartRate;

        private Builder() {
        }

        /**
         * Sets an existing id, for example when loading a saved exercise.
         * Leave it unset for a new exercise: {@link #build()} generates one.
         *
         * @param id the id to keep
         * @return this builder
         */
        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        /**
         * @param name the name, not blank
         * @return this builder
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * @param district the trained body area, not null
         * @return this builder
         */
        public Builder district(AnatomicalDistrict district) {
            this.district = district;
            return this;
        }

        /**
         * @param durationSeconds duration in seconds, or null if repetitions are used
         * @return this builder
         */
        public Builder durationSeconds(Integer durationSeconds) {
            this.durationSeconds = durationSeconds;
            return this;
        }

        /**
         * @param targetRepetitions repetitions, or null if duration is used
         * @return this builder
         */
        public Builder targetRepetitions(Integer targetRepetitions) {
            this.targetRepetitions = targetRepetitions;
            return this;
        }

        /**
         * @param intensity from {@value Exercise#MIN_INTENSITY} to {@value Exercise#MAX_INTENSITY}
         * @return this builder
         */
        public Builder intensity(int intensity) {
            this.intensity = intensity;
            return this;
        }

        /**
         * @param maxSafeHeartRate in bpm, from {@value Exercise#MIN_SAFE_HR} to {@value Exercise#MAX_SAFE_HR}
         * @return this builder
         */
        public Builder maxSafeHeartRate(int maxSafeHeartRate) {
            this.maxSafeHeartRate = maxSafeHeartRate;
            return this;
        }

        /**
         * Validates the values and creates the exercise. Generates a new random id only if
         * none was set (a builder from {@code toBuilder()} keeps the original id).
         *
         * @return a new valid exercise
         * @throws IllegalArgumentException if a value is invalid; its message, one of the
         *                                  {@code *_MESSAGE} constants, can be shown to the user as it is
         */
        public Exercise build() {
            validate();
            if (id == null) {
                id = UUID.randomUUID();
            }
            return new Exercise(this);
        }

        private void validate() {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException(NAME_REQUIRED_MESSAGE);
            }
            if (district == null) {
                throw new IllegalArgumentException(DISTRICT_REQUIRED_MESSAGE);
            }
            if (durationSeconds != null && targetRepetitions != null) {
                throw new IllegalArgumentException(BOTH_AMOUNTS_MESSAGE);
            }
            if (durationSeconds == null && targetRepetitions == null) {
                throw new IllegalArgumentException(NO_AMOUNT_MESSAGE);
            }
            if (durationSeconds != null && durationSeconds <= 0) {
                throw new IllegalArgumentException(DURATION_NOT_POSITIVE_MESSAGE);
            }
            if (targetRepetitions != null && targetRepetitions <= 0) {
                throw new IllegalArgumentException(REPETITIONS_NOT_POSITIVE_MESSAGE);
            }
            if (intensity < MIN_INTENSITY || intensity > MAX_INTENSITY) {
                throw new IllegalArgumentException(INTENSITY_RANGE_MESSAGE);
            }
            if (maxSafeHeartRate < MIN_SAFE_HR || maxSafeHeartRate > MAX_SAFE_HR) {
                throw new IllegalArgumentException(HEART_RATE_RANGE_MESSAGE);
            }
        }
    }
}