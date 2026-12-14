package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/**
 * Adaptive mode, recovery rest (US-33, A-18, D-14): a rest of ADAPTIVE_REST_SECONDS (30 s) when
 * the peak heart rate of the previous exercise reached 90% of its max safe heart rate. Tested at
 * 89%, 90% and 91% of a limit of 100 bpm, without ProtocolRun: the mode is a Strategy and is
 * tested alone with an ExerciseResult.
 */
class AdaptiveModeTest {

    private static final int MAX_SAFE_HEART_RATE = 100;
    private static final double LOW_FATIGUE = 1.0;

    private final AdaptiveMode mode = new AdaptiveMode();
    private final Exercise squat = exercise("Squat");
    private final Exercise lunge = exercise("Lunge");

    @Test
    void isNamedAdaptiveAndRunsOnce() {
        assertEquals("Adaptive", mode.getDisplayName());
        assertEquals(1, mode.getCycles());
    }

    @Test
    void noRestWhenThePeakHeartRateIsUnderNinetyPercent() {
        assertEquals(0, mode.getRestSecondsAfter(resultWithPeakHeartRate(89)));
    }

    @Test
    void restWhenThePeakHeartRateIsAtNinetyPercent() {
        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS,
                mode.getRestSecondsAfter(resultWithPeakHeartRate(90)));
    }

    @Test
    void restWhenThePeakHeartRateIsOverNinetyPercent() {
        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS,
                mode.getRestSecondsAfter(resultWithPeakHeartRate(91)));
    }

    @Test
    void theRestLastsThirtySeconds() {
        assertEquals(30, AdaptiveMode.ADAPTIVE_REST_SECONDS);
    }

    @Test
    void theLimitIsTheMaxSafeHeartRateOfThePreviousExercise() {
        Exercise easy = exercise("Walk", 150);

        assertEquals(0, mode.getRestSecondsAfter(new ExerciseResult(easy, 130, LOW_FATIGUE)),
                "130 bpm is under 90% of 150 (135)");
        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS,
                mode.getRestSecondsAfter(new ExerciseResult(easy, 135, LOW_FATIGUE)));
    }

    @Test
    void withLowFatigueTheNextExerciseIsNotChanged() {
        assertSame(lunge, mode.prepareNext(lunge, resultWithPeakHeartRate(95)));
    }

    @Test
    void canBeChosenInTheStartDialog() {
        assertTrue(ExecutionModeType.ADAPTIVE.create(1) instanceof AdaptiveMode);
        assertEquals("Adaptive", ExecutionModeType.ADAPTIVE.toString());
    }

    private ExerciseResult resultWithPeakHeartRate(double peakHeartRateBpm) {
        return new ExerciseResult(squat, peakHeartRateBpm, LOW_FATIGUE);
    }

    private static Exercise exercise(String name) {
        return exercise(name, MAX_SAFE_HEART_RATE);
    }

    private static Exercise exercise(String name, int maxSafeHeartRate) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(60)
                .intensity(5)
                .maxSafeHeartRate(maxSafeHeartRate)
                .build();
    }
}