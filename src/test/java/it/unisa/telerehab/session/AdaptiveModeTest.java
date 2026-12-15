package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/**
 * Adaptive mode (D-14), tested alone with an ExerciseResult, without ProtocolRun: the mode is a
 * Strategy.
 * <ul>
 *   <li>Recovery rest (US-33, A-18): 30 s when the peak heart rate of the previous exercise
 *       reached 90% of its max safe heart rate, tested at 89%, 90% and 91% of 100 bpm.</li>
 *   <li>Reduced next exercise (US-34, A-20): duration or repetitions -25% when the peak fatigue
 *       reached 90% of FATIGUE_THRESHOLD (7.2), tested at 7.1, 7.2 and 9; both rules can
 *       apply together.</li>
 * </ul>
 */
class AdaptiveModeTest {

    private static final int MAX_SAFE_HEART_RATE = 100;
    private static final double LOW_FATIGUE = 1.0;
    private static final double LOW_HEART_RATE = 70;
    private static final int SIXTY_SECONDS = 60;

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

    // ---------- Reduced next exercise (US-34, A-20) ----------

    @Test
    void fatigueUnderNinetyPercentLeavesTheNextExerciseUnchanged() {
        assertSame(lunge, mode.prepareNext(lunge, resultWithPeakFatigue(7.1)));
    }

    @Test
    void fatigueAtNinetyPercentReducesTheDurationByAQuarter() {
        Exercise reduced = mode.prepareNext(lunge, resultWithPeakFatigue(7.2));

        assertEquals(45, reduced.getDurationSeconds(), "60 s - 25% = 45 s");
    }

    @Test
    void fatigueOverTheThresholdAlsoReducesTheNextExercise() {
        assertEquals(45, mode.prepareNext(lunge, resultWithPeakFatigue(9.0)).getDurationSeconds());
    }

    @Test
    void aRepetitionExerciseLosesAQuarterOfItsRepetitions() {
        Exercise squats = repetitionExercise("Squat", 12);

        Exercise reduced = mode.prepareNext(squats, resultWithPeakFatigue(8.0));

        assertEquals(9, reduced.getTargetRepetitions(), "12 - 25% = 9");
        assertNull(reduced.getDurationSeconds());
    }

    @Test
    void theReductionIsRoundedAndKeepsAtLeastOne() {
        assertEquals(8, mode.prepareNext(repetitionExercise("Squat", 10),
                resultWithPeakFatigue(8.0)).getTargetRepetitions(), "7.5 is rounded to 8");
        assertEquals(1, mode.prepareNext(repetitionExercise("Squat", 1),
                resultWithPeakFatigue(8.0)).getTargetRepetitions());
    }

    @Test
    void theReducedExerciseKeepsEverythingElse() {
        Exercise reduced = mode.prepareNext(lunge, resultWithPeakFatigue(8.0));

        assertEquals(lunge.getId(), reduced.getId());
        assertEquals(lunge.getName(), reduced.getName());
        assertEquals(lunge.getIntensity(), reduced.getIntensity());
        assertEquals(lunge.getMaxSafeHeartRate(), reduced.getMaxSafeHeartRate());
        assertEquals(SIXTY_SECONDS, lunge.getDurationSeconds(), "the original is not changed");
    }

    @Test
    void restAndReductionCanApplyAfterTheSameExercise() {
        ExerciseResult hard = new ExerciseResult(squat, 95, 7.5);

        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS, mode.getRestSecondsAfter(hard));
        assertEquals(45, mode.prepareNext(lunge, hard).getDurationSeconds());
    }

    private ExerciseResult resultWithPeakFatigue(double peakFatigueIndex) {
        return new ExerciseResult(squat, LOW_HEART_RATE, peakFatigueIndex);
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
                .durationSeconds(SIXTY_SECONDS)
                .intensity(5)
                .maxSafeHeartRate(maxSafeHeartRate)
                .build();
    }

    private static Exercise repetitionExercise(String name, int repetitions) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(repetitions)
                .intensity(5)
                .maxSafeHeartRate(MAX_SAFE_HEART_RATE)
                .build();
    }
}