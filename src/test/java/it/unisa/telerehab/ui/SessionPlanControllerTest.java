package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.session.ExecutionModeType;
import it.unisa.telerehab.session.ProtocolRun;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * C-35 (US-22): rows of the upcoming exercises and when "+ Add to session" is enabled. The
 * effect of the add on the run is tested by Christian in ProtocolRunChangesTest (D-30).
 */
class SessionPlanControllerTest {

    private static final int SECONDS = 2;
    private static final Exercise SQUAT = byDuration("Squat", SECONDS);
    private static final Exercise LUNGE = Exercise.builder()
            .name("Lunge")
            .district(AnatomicalDistrict.LOWER_LIMB)
            .targetRepetitions(10)
            .intensity(5)
            .maxSafeHeartRate(130)
            .build();

    @Test
    void rowShowsNumberNameAndDuration() {
        assertEquals("1. Plank · 01:30", SessionPlanController.rowText(1, byDuration("Plank", 90)));
    }

    @Test
    void rowShowsRepetitionsWhenTheExerciseHasNoDuration() {
        assertEquals("2. Lunge · 10 reps", SessionPlanController.rowText(2, LUNGE));
    }

    @Test
    void rowsAreNumberedFromOneInOrder() {
        assertEquals(List.of("1. Squat · 00:02", "2. Lunge · 10 reps"),
                SessionPlanController.rows(List.of(SQUAT, LUNGE)));
        assertEquals(List.of(), SessionPlanController.rows(List.of()));
    }

    @Test
    void addIsDisabledForASingleExercise() {
        assertFalse(SessionPlanController.canAdd(null));
    }

    @Test
    void addIsEnabledOnlyWhileTheRunIsInProgress() {
        ProtocolRun run = new ProtocolRun(List.of(SQUAT), ClinicalProfileType.CARDIAC_REHAB,
                ExecutionModeType.SEQUENTIAL.create(1), profile -> new FakeTelemetryProvider());
        assertFalse(SessionPlanController.canAdd(run));

        run.start();
        assertTrue(SessionPlanController.canAdd(run));

        for (int i = 0; i < SECONDS; i++) {
            run.tick();
        }
        assertTrue(run.isFinished());
        assertFalse(SessionPlanController.canAdd(run));
    }

    @Test
    void catalogIsRequired() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new SessionPlanController(null));
        assertEquals(SessionPlanController.CATALOG_REQUIRED_MESSAGE, e.getMessage());
    }

    private static Exercise byDuration(String name, int seconds) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(seconds)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
