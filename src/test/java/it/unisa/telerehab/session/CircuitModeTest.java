package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for D-28 (US-35): N cycles with 1 <= N <= MAX_CYCLES (10), tested at the limits (0, 1,
 * 10, 11), and no rest between cycles.
 */
class CircuitModeTest {

    private static final int SECONDS = 2;
    private static final int TWO_CYCLES = 2;
    private static final double HIGH_HEART_RATE = 200;
    private static final double HIGH_FATIGUE = 10;
    private static final Exercise SQUAT = exercise("Squat");
    private static final Exercise LUNGE = exercise("Lunge");

    @Test
    void oneCycleIsTheMinimum() {
        assertEquals(CircuitMode.MIN_CYCLES, new CircuitMode(CircuitMode.MIN_CYCLES).getCycles());
    }

    @Test
    void tenCyclesIsTheMaximum() {
        assertEquals(CircuitMode.MAX_CYCLES, new CircuitMode(CircuitMode.MAX_CYCLES).getCycles());
    }

    @Test
    void zeroCyclesAreRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new CircuitMode(CircuitMode.MIN_CYCLES - 1));

        assertEquals(CircuitMode.INVALID_CYCLES_MESSAGE + 0, e.getMessage());
    }

    @Test
    void elevenCyclesAreRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new CircuitMode(CircuitMode.MAX_CYCLES + 1));

        assertEquals(CircuitMode.INVALID_CYCLES_MESSAGE + 11, e.getMessage());
    }

    @Test
    void noRestAndNoChangeEvenAfterAHardExercise() {
        CircuitMode mode = new CircuitMode(TWO_CYCLES);
        ExerciseResult hard = new ExerciseResult(SQUAT, HIGH_HEART_RATE, HIGH_FATIGUE);

        assertEquals(0, mode.getRestSecondsAfter(hard));
        assertSame(LUNGE, mode.prepareNext(LUNGE, hard));
        assertEquals("Circuit", mode.getDisplayName());
    }

    @Test
    void theSequenceRunsNTimesWithNoRestBetweenCycles() {
        ProtocolRun run = new ProtocolRun(List.of(SQUAT, LUNGE), ClinicalProfileType.CARDIAC_REHAB,
                new CircuitMode(TWO_CYCLES), profile -> new FakeTelemetryProvider());
        run.start();
        ticks(run, 2 * SECONDS);

        assertEquals(TWO_CYCLES, run.getCurrentCycle());
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        assertEquals(0, run.getRestSecondsLeft());

        ticks(run, 2 * SECONDS);

        assertTrue(run.isFinished());
    }

    private static void ticks(ProtocolRun run, int count) {
        for (int i = 0; i < count; i++) {
            run.tick();
        }
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(SECONDS)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
