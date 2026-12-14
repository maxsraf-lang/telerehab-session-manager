package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for D-27 (US-32): the modes offered by the Start dialog, Sequential by default, and the
 * mode fixed at start for the whole run. D-28: Circuit asks for the number of cycles.
 */
class ExecutionModeTypeTest {

    private static final int SECONDS = 2;
    private static final int ONE_CYCLE = 1;
    private static final int THREE_CYCLES = 3;

    @Test
    void sequentialIsTheDefault() {
        assertSame(ExecutionModeType.SEQUENTIAL, ExecutionModeType.DEFAULT);
    }

    @Test
    void sequentialCreatesASequentialMode() {
        ExecutionMode mode = ExecutionModeType.SEQUENTIAL.create(ONE_CYCLE);

        assertTrue(mode instanceof SequentialMode);
        assertEquals(ExecutionModeType.SEQUENTIAL.getDisplayName(), mode.getDisplayName());
    }

    @Test
    void everyStartGetsItsOwnMode() {
        assertNotSame(ExecutionModeType.SEQUENTIAL.create(ONE_CYCLE),
                ExecutionModeType.SEQUENTIAL.create(ONE_CYCLE));
    }

    @Test
    void circuitCreatesACircuitModeWithTheChosenCycles() {
        ExecutionMode mode = ExecutionModeType.CIRCUIT.create(THREE_CYCLES);

        assertTrue(mode instanceof CircuitMode);
        assertEquals(THREE_CYCLES, mode.getCycles());
    }

    @Test
    void onlyCircuitAsksForTheCycles() {
        assertTrue(ExecutionModeType.CIRCUIT.usesCycles());
        assertFalse(ExecutionModeType.SEQUENTIAL.usesCycles());
    }

    @Test
    void sequentialIgnoresTheCycles() {
        assertEquals(ONE_CYCLE, ExecutionModeType.SEQUENTIAL.create(THREE_CYCLES).getCycles());
    }

    @Test
    void theDialogShowsTheDisplayName() {
        assertEquals("Sequential", ExecutionModeType.SEQUENTIAL.toString());
    }

    @Test
    void theModeChosenAtStartStaysForTheWholeRun() {
        ExecutionMode chosen = ExecutionModeType.DEFAULT.create(ONE_CYCLE);
        Exercise squat = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(SECONDS)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
        ProtocolRun run = new ProtocolRun(List.of(squat, squat), ClinicalProfileType.CARDIAC_REHAB,
                chosen, profile -> new FakeTelemetryProvider());
        run.start();

        for (int i = 0; i < SECONDS; i++) {
            run.tick();
        }

        assertSame(chosen, run.getMode());
    }
}
