package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * mode fixed at start for the whole run.
 */
class ExecutionModeTypeTest {

    private static final int SECONDS = 2;

    @Test
    void sequentialIsTheDefault() {
        assertSame(ExecutionModeType.SEQUENTIAL, ExecutionModeType.DEFAULT);
    }

    @Test
    void sequentialCreatesASequentialMode() {
        ExecutionMode mode = ExecutionModeType.SEQUENTIAL.create();

        assertTrue(mode instanceof SequentialMode);
        assertEquals(ExecutionModeType.SEQUENTIAL.getDisplayName(), mode.getDisplayName());
    }

    @Test
    void everyStartGetsItsOwnMode() {
        assertNotSame(ExecutionModeType.SEQUENTIAL.create(),
                ExecutionModeType.SEQUENTIAL.create());
    }

    @Test
    void theDialogShowsTheDisplayName() {
        assertEquals("Sequential", ExecutionModeType.SEQUENTIAL.toString());
    }

    @Test
    void theModeChosenAtStartStaysForTheWholeRun() {
        ExecutionMode chosen = ExecutionModeType.DEFAULT.create();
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
