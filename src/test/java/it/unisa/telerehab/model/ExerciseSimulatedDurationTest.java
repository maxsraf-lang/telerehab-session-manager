package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests of {@link Exercise#getSimulatedDurationSeconds()} (D-06, D-11): one rule used by the
 * session (D-12) and by the protocol total time (C-24).
 */
class ExerciseSimulatedDurationTest {

    @Test
    void secondsPerRepetitionIsTheAgreedValue() {
        assertEquals(3, Exercise.SECONDS_PER_REPETITION);
    }

    @Test
    void durationBasedExerciseLastsItsDuration() {
        assertEquals(60, withDuration(60).getSimulatedDurationSeconds());
    }

    @Test
    void shortestDurationBasedExerciseLastsOneSecond() {
        assertEquals(1, withDuration(1).getSimulatedDurationSeconds());
    }

    @Test
    void repetitionBasedExerciseLastsRepetitionsTimesSecondsPerRepetition() {
        assertEquals(10 * Exercise.SECONDS_PER_REPETITION,
                withRepetitions(10).getSimulatedDurationSeconds());
    }

    @Test
    void singleRepetitionLastsSecondsPerRepetition() {
        assertEquals(Exercise.SECONDS_PER_REPETITION,
                withRepetitions(1).getSimulatedDurationSeconds());
    }

    @Test
    void editedExerciseUsesItsNewAmount() {
        Exercise edited = withRepetitions(10).toBuilder()
                .targetRepetitions(null)
                .durationSeconds(45)
                .build();
        assertEquals(45, edited.getSimulatedDurationSeconds());
    }

    private static Exercise withDuration(int seconds) {
        return base().durationSeconds(seconds).build();
    }

    private static Exercise withRepetitions(int repetitions) {
        return base().targetRepetitions(repetitions).build();
    }

    private static Exercise.Builder base() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .intensity(5)
                .maxSafeHeartRate(130);
    }
}
