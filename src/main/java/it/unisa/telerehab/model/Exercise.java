package it.unisa.telerehab.model;

import java.util.Objects;
import java.util.UUID;

public final class Exercise {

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

    public static Builder builder() {
        return new Builder();
    }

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

    public UUID getId() { return id; }
    public String getName() { return name; }
    public AnatomicalDistrict getDistrict() { return district; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public Integer getTargetRepetitions() { return targetRepetitions; }
    public int getIntensity() { return intensity; }
    public int getMaxSafeHeartRate() { return maxSafeHeartRate; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Exercise)) return false;
        Exercise other = (Exercise) o;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public static final class Builder {
        private UUID id;
        private String name;
        private AnatomicalDistrict district;
        private Integer durationSeconds;
        private Integer targetRepetitions;
        private int intensity;
        private int maxSafeHeartRate;

        private Builder() { }

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder district(AnatomicalDistrict district) { this.district = district; return this; }
        public Builder durationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; return this; }
        public Builder targetRepetitions(Integer targetRepetitions) { this.targetRepetitions = targetRepetitions; return this; }
        public Builder intensity(int intensity) { this.intensity = intensity; return this; }
        public Builder maxSafeHeartRate(int maxSafeHeartRate) { this.maxSafeHeartRate = maxSafeHeartRate; return this; }

        public Exercise build() {
            if (id == null) {
                id = UUID.randomUUID();
            }
            return new Exercise(this);
        }
    }
}