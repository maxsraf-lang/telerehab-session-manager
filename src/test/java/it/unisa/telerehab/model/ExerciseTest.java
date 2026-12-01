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

    /** build() must be rejected with exactly this message (the form shows it as it is). */
    private void assertRejected(Exercise.Builder builder, String expectedMessage) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, builder::build);
        assertEquals(expectedMessage, e.getMessage());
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

    @Test
    void toStringShowsNameAndDistrict() {
        assertEquals("Squat (Lower Limb)", validBuilder().build().toString());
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
    void minimumDurationOneIsAccepted() {
        Exercise.Builder builder = validBuilder().targetRepetitions(null).durationSeconds(1);
        assertDoesNotThrow(builder::build);
    }

    @Test
    void minimumRepetitionsOneIsAccepted() {
        Exercise.Builder builder = validBuilder().targetRepetitions(1);
        assertDoesNotThrow(builder::build);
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

    // ===================== Rejected values (exact message) =====================

    @Test
    void nullNameIsRejected() {
        assertRejected(validBuilder().name(null), Exercise.NAME_REQUIRED_MESSAGE);
    }

    @Test
    void emptyNameIsRejected() {
        assertRejected(validBuilder().name(""), Exercise.NAME_REQUIRED_MESSAGE);
    }

    @Test
    void blankNameIsRejected() {
        assertRejected(validBuilder().name(" "), Exercise.NAME_REQUIRED_MESSAGE);
    }

    @Test
    void nullDistrictIsRejected() {
        assertRejected(validBuilder().district(null), Exercise.DISTRICT_REQUIRED_MESSAGE);
    }

    @Test
    void bothDurationAndRepetitionsAreRejected() {
        assertRejected(validBuilder().durationSeconds(30), Exercise.BOTH_AMOUNTS_MESSAGE);
    }

    @Test
    void neitherDurationNorRepetitionsIsRejected() {
        assertRejected(validBuilder().targetRepetitions(null), Exercise.NO_AMOUNT_MESSAGE);
    }

    @Test
    void zeroDurationIsRejected() {
        assertRejected(validBuilder().targetRepetitions(null).durationSeconds(0),
                Exercise.DURATION_NOT_POSITIVE_MESSAGE);
    }

    @Test
    void negativeDurationIsRejected() {
        assertRejected(validBuilder().targetRepetitions(null).durationSeconds(-1),
                Exercise.DURATION_NOT_POSITIVE_MESSAGE);
    }

    @Test
    void zeroRepetitionsAreRejected() {
        assertRejected(validBuilder().targetRepetitions(0), Exercise.REPETITIONS_NOT_POSITIVE_MESSAGE);
    }

    @Test
    void negativeRepetitionsAreRejected() {
        assertRejected(validBuilder().targetRepetitions(-1), Exercise.REPETITIONS_NOT_POSITIVE_MESSAGE);
    }

    @Test
    void intensityMinusOneIsRejected() {
        assertRejected(validBuilder().intensity(-1), Exercise.INTENSITY_RANGE_MESSAGE);
    }

    @Test
    void intensityElevenIsRejected() {
        assertRejected(validBuilder().intensity(11), Exercise.INTENSITY_RANGE_MESSAGE);
    }

    @Test
    void heartRate39IsRejected() {
        assertRejected(validBuilder().maxSafeHeartRate(39), Exercise.HEART_RATE_RANGE_MESSAGE);
    }

    @Test
    void heartRate221IsRejected() {
        assertRejected(validBuilder().maxSafeHeartRate(221), Exercise.HEART_RATE_RANGE_MESSAGE);
    }

    @Test
    void rangeMessagesShowTheLimits() {
        assertEquals("Intensity must be between 0 and 10.", Exercise.INTENSITY_RANGE_MESSAGE);
        assertEquals("Max safe heart rate must be between 40 and 220 bpm.",
                Exercise.HEART_RATE_RANGE_MESSAGE);
    }
}