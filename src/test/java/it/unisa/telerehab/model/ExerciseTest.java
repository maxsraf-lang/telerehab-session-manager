package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    /** Builder with all-valid data (repetitions-based). Each test changes only what it needs. */
    private Exercise.Builder validBuilder() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(12)
                .intensity(3)
                .maxSafeHeartRate(140);
    }

    // ===================== Builder & immutability =====================

    @Test
    void builderSetsAllFields() {
        Exercise e = validBuilder().build();
        assertEquals("Squat", e.getName());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, e.getDistrict());
        assertEquals(12, e.getTargetRepetitions());
        assertNull(e.getDurationSeconds());
        assertEquals(3, e.getIntensity());
        assertEquals(140, e.getMaxSafeHeartRate());
    }

    @Test
    void buildGeneratesIdWhenMissing() {
        assertNotNull(validBuilder().build().getId());
    }

    @Test
    void twoBuildsHaveDifferentIds() {
        assertNotEquals(validBuilder().build().getId(), validBuilder().build().getId());
    }

    @Test
    void toBuilderKeepsSameIdAndFields() {
        Exercise original = validBuilder().build();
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
        Exercise original = validBuilder().build();
        Exercise modified = original.toBuilder().name("Deep Squat").build();
        assertEquals(original.getId(), modified.getId());
        assertEquals("Deep Squat", modified.getName());
        assertEquals("Squat", original.getName());
    }

    @Test
    void equalsAndHashCodeAreBasedOnId() {
        Exercise original = validBuilder().build();
        Exercise modified = original.toBuilder().name("Other").build();
        assertEquals(original, modified);
        assertEquals(original.hashCode(), modified.hashCode());
    }

    @Test
    void differentIdsAreNotEqual() {
        assertNotEquals(validBuilder().build(), validBuilder().build());
    }

    // ===================== Accepted values =====================

    @Test
    void validExerciseWithRepetitionsIsAccepted() {
        assertDoesNotThrow(() -> validBuilder().build());
    }

    @Test
    void validExerciseWithDurationIsAccepted() {
        Exercise e = validBuilder().targetRepetitions(null).durationSeconds(60).build();
        assertEquals(60, e.getDurationSeconds());
        assertNull(e.getTargetRepetitions());
    }

    @Test
    void intensityZeroIsAccepted() {
        assertDoesNotThrow(() -> validBuilder().intensity(0).build());
    }

    @Test
    void intensityTenIsAccepted() {
        assertDoesNotThrow(() -> validBuilder().intensity(10).build());
    }

    @Test
    void heartRate40IsAccepted() {
        assertDoesNotThrow(() -> validBuilder().maxSafeHeartRate(40).build());
    }

    @Test
    void heartRate220IsAccepted() {
        assertDoesNotThrow(() -> validBuilder().maxSafeHeartRate(220).build());
    }

    // ===================== Rejected values =====================

    @Test
    void intensityMinusOneIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().intensity(-1).build());
    }

    @Test
    void intensityElevenIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().intensity(11).build());
    }

    @Test
    void heartRate39IsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().maxSafeHeartRate(39).build());
    }

    @Test
    void heartRate221IsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().maxSafeHeartRate(221).build());
    }

    @Test
    void emptyNameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().name("").build());
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().name(" ").build());
    }

    @Test
    void bothDurationAndRepetitionsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().durationSeconds(30).build());
    }

    @Test
    void neitherDurationNorRepetitionsIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().targetRepetitions(null).build());
    }

    @Test
    void zeroDurationIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().targetRepetitions(null).durationSeconds(0).build());
    }

    @Test
    void zeroRepetitionsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> validBuilder().targetRepetitions(0).build());
    }
}