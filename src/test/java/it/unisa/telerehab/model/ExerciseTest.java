package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    private Exercise sample() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(12)
                .intensity(3)
                .maxSafeHeartRate(140)
                .build();
    }

    @Test
    void builderSetsAllFields() {
        Exercise e = sample();
        assertEquals("Squat", e.getName());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, e.getDistrict());
        assertEquals(12, e.getTargetRepetitions());
        assertNull(e.getDurationSeconds());
        assertEquals(3, e.getIntensity());
        assertEquals(140, e.getMaxSafeHeartRate());
    }

    @Test
    void buildGeneratesIdWhenMissing() {
        assertNotNull(sample().getId());
    }

    @Test
    void twoBuildsHaveDifferentIds() {
        assertNotEquals(sample().getId(), sample().getId());
    }

    @Test
    void toBuilderKeepsSameIdAndFields() {
        Exercise original = sample();
        Exercise copy = original.toBuilder().build();
        assertEquals(original.getId(), copy.getId());
        assertEquals(original.getName(), copy.getName());
        assertEquals(original.getDistrict(), copy.getDistrict());
        assertEquals(original.getTargetRepetitions(), copy.getTargetRepetitions());
        assertEquals(original.getDurationSeconds(), copy.getDurationSeconds());
        assertEquals(original.getIntensity(), copy.getIntensity());
        assertEquals(original.getMaxSafeHeartRate(), copy.getMaxSafeHeartRate());
    }

    @Test
    void toBuilderModificationKeepsIdAndDoesNotChangeOriginal() {
        Exercise original = sample();
        Exercise modified = original.toBuilder().name("Deep Squat").build();
        assertEquals(original.getId(), modified.getId());
        assertEquals("Deep Squat", modified.getName());
        assertEquals("Squat", original.getName());
    }

    @Test
    void equalsAndHashCodeAreBasedOnId() {
        Exercise original = sample();
        Exercise modified = original.toBuilder().name("Other").build();
        assertEquals(original, modified);
        assertEquals(original.hashCode(), modified.hashCode());
    }

    @Test
    void differentIdsAreNotEqual() {
        assertNotEquals(sample(), sample());
    }
}