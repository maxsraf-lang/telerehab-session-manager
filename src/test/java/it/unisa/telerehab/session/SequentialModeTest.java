package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/** Tests for the default execution mode (US-32, US-20): once, in order, no rest, no change. */
class SequentialModeTest {

    private static final double HIGH_HEART_RATE = 200;
    private static final double HIGH_FATIGUE = 10;

    private final SequentialMode mode = new SequentialMode();
    private final Exercise squat = exercise("Squat");
    private final Exercise lunge = exercise("Lunge");
    /** Even after a very hard exercise the sequential mode changes nothing. */
    private final ExerciseResult hard = new ExerciseResult(squat, HIGH_HEART_RATE, HIGH_FATIGUE);

    @Test
    void isNamedSequential() {
        assertEquals("Sequential", mode.getDisplayName());
    }

    @Test
    void runsTheSequenceOnce() {
        assertEquals(1, mode.getCycles());
    }

    @Test
    void neverAddsARest() {
        assertEquals(0, mode.getRestSecondsAfter(hard));
    }

    @Test
    void neverChangesTheNextExercise() {
        assertSame(lunge, mode.prepareNext(lunge, hard));
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(30)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
