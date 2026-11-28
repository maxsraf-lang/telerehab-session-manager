package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class ExerciseValidationTest {

    /** Builder with all-valid data: each test breaks exactly one field. */
    private Exercise.Builder valid() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130);
    }

    private void assertInvalid(Exercise.Builder b, String expectedMessage) {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, b::build);
        assertEquals(expectedMessage, ex.getMessage());
    }

    @Test
    void validDataBuilds() {
        assertDoesNotThrow(() -> valid().build());
    }

    // --- name ---
    @Test
    void nullNameIsRejected() {
        assertInvalid(valid().name(null), "Exercise name is required.");
    }

    @Test
    void emptyNameIsRejected() {
        assertInvalid(valid().name(""), "Exercise name is required.");
    }

    @Test
    void blankNameIsRejected() {
        assertInvalid(valid().name("   "), "Exercise name is required.");
    }

    // --- district ---
    @Test
    void nullDistrictIsRejected() {
        assertInvalid(valid().district(null), "Anatomical district is required.");
    }

    // --- duration / repetitions ---
    @Test
    void bothDurationAndRepetitionsAreRejected() {
        assertInvalid(valid().durationSeconds(30),
                "Specify either duration or repetitions, not both.");
    }

    @Test
    void neitherDurationNorRepetitionsIsRejected() {
        assertInvalid(valid().targetRepetitions(null),
                "Specify either duration or repetitions.");
    }

    @Test
    void durationOnlyBuilds() {
        assertDoesNotThrow(() ->
                valid().targetRepetitions(null).durationSeconds(60).build());
    }

    @Test
    void zeroDurationIsRejected() {
        assertInvalid(valid().targetRepetitions(null).durationSeconds(0),
                "Duration must be greater than 0 seconds.");
    }

    @Test
    void negativeDurationIsRejected() {
        assertInvalid(valid().targetRepetitions(null).durationSeconds(-5),
                "Duration must be greater than 0 seconds.");
    }

    @Test
    void zeroRepetitionsAreRejected() {
        assertInvalid(valid().targetRepetitions(0),
                "Repetitions must be greater than 0.");
    }

    // --- intensity (boundaries) ---
    @Test
    void intensityBoundariesAreAccepted() {
        assertDoesNotThrow(() -> valid().intensity(Exercise.MIN_INTENSITY).build());
        assertDoesNotThrow(() -> valid().intensity(Exercise.MAX_INTENSITY).build());
    }

    @Test
    void intensityBelowMinIsRejected() {
        assertInvalid(valid().intensity(Exercise.MIN_INTENSITY - 1),
                "Intensity must be between 0 and 10.");
    }

    @Test
    void intensityAboveMaxIsRejected() {
        assertInvalid(valid().intensity(Exercise.MAX_INTENSITY + 1),
                "Intensity must be between 0 and 10.");
    }

    // --- heart rate (boundaries) ---
    @Test
    void heartRateBoundariesAreAccepted() {
        assertDoesNotThrow(() -> valid().maxSafeHeartRate(Exercise.MIN_SAFE_HR).build());
        assertDoesNotThrow(() -> valid().maxSafeHeartRate(Exercise.MAX_SAFE_HR).build());
    }

    @Test
    void heartRateBelowMinIsRejected() {
        assertInvalid(valid().maxSafeHeartRate(Exercise.MIN_SAFE_HR - 1),
                "Max safe heart rate must be between 40 and 220 bpm.");
    }

    @Test
    void heartRateAboveMaxIsRejected() {
        assertInvalid(valid().maxSafeHeartRate(Exercise.MAX_SAFE_HR + 1),
                "Max safe heart rate must be between 40 and 220 bpm.");
    }
}