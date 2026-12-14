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
 * C-35 (US-22) and C-36 (US-23): rows of the upcoming exercises and when "+ Add to session" and
 * "Remove" are enabled. The effect of the changes on the run is tested by Christian in
 * ProtocolRunChangesTest (D-30).
 */
class SessionPlanControllerTest {

    private static final int SECONDS = 2;
    private static final int NO_SELECTION = -1;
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
        ProtocolRun run = run(SQUAT);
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
    void removeIsDisabledForASingleExerciseAndWithoutSelection() {
        assertFalse(SessionPlanController.canRemove(null, 0));

        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();
        assertFalse(SessionPlanController.canRemove(run, NO_SELECTION));
    }

    @Test
    void removeIsEnabledOnlyOnExercisesNotStartedYet() {
        ProtocolRun run = run(SQUAT, LUNGE);
        assertFalse(SessionPlanController.canRemove(run, 0)); // not started

        run.start();
        // SQUAT is running, so it is not in the list: row 0 is LUNGE, there is no row 1.
        assertTrue(SessionPlanController.canRemove(run, 0));
        assertFalse(SessionPlanController.canRemove(run, 1));

        run.removeUpcoming(0);
        assertEquals(List.of(), SessionPlanController.rows(run.getUpcomingExercises()));
        assertFalse(SessionPlanController.canRemove(run, 0));
    }

    @Test
    void removeIsDisabledAfterTheEndOfTheRun() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();
        run.getCurrentSession().orElseThrow().stop();

        assertTrue(run.isFinished());
        assertFalse(SessionPlanController.canRemove(run, 0));
    }

    @Test
    void catalogIsRequired() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new SessionPlanController(null));
        assertEquals(SessionPlanController.CATALOG_REQUIRED_MESSAGE, e.getMessage());
    }

    private static ProtocolRun run(Exercise... exercises) {
        return new ProtocolRun(List.of(exercises), ClinicalProfileType.CARDIAC_REHAB,
                ExecutionModeType.SEQUENTIAL.create(1), profile -> new FakeTelemetryProvider());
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