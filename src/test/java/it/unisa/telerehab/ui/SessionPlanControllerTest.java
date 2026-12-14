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
 * C-35 (US-22), C-36 (US-23), C-37 (US-54), C-39/C-40 (US-57, US-58): rows of the upcoming
 * exercises and when each button of the section is enabled. The effect of the changes on the run
 * is tested in ProtocolRunChangesTest (D-30) and ProtocolRunModulesTest.
 */
class SessionPlanControllerTest {

    private static final int SECONDS = 2;
    private static final Exercise SQUAT = byDuration("Squat", SECONDS);
    private static final Exercise PLANK = byDuration("Plank", SECONDS);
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
        assertFalse(SessionPlanController.canRemove(run, SessionPlanController.NO_SELECTION));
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
    void everyButtonIsDisabledForASingleExercise() {
        assertFalse(SessionPlanController.canSkipModule(null));
        assertFalse(SessionPlanController.canMoveUp(null, 1));
        assertFalse(SessionPlanController.canMoveDown(null, 0));
    }

    @Test
    void moveButtonsFollowTheSelectedRow() {
        ProtocolRun run = run(SQUAT, LUNGE, PLANK);
        run.start();
        // rows: 0 = LUNGE, 1 = PLANK

        assertFalse(SessionPlanController.canMoveUp(run, SessionPlanController.NO_SELECTION));
        assertFalse(SessionPlanController.canMoveDown(run, SessionPlanController.NO_SELECTION));
        assertFalse(SessionPlanController.canMoveUp(run, 0));
        assertTrue(SessionPlanController.canMoveDown(run, 0));
        assertTrue(SessionPlanController.canMoveUp(run, 1));
        assertFalse(SessionPlanController.canMoveDown(run, 1));
    }

    @Test
    void skipModuleIsEnabledOnlyInsideAModuleWithSomethingAfterIt() {
        ProtocolRun withoutModules = run(SQUAT, LUNGE);
        withoutModules.start();
        assertFalse(SessionPlanController.canSkipModule(withoutModules));

        ProtocolRun withModule = ProtocolRun.inBlocks(
                List.of(List.of(SQUAT, LUNGE), List.of(PLANK)),
                ClinicalProfileType.CARDIAC_REHAB, ExecutionModeType.SEQUENTIAL.create(1),
                profile -> new FakeTelemetryProvider());
        withModule.start();
        assertTrue(SessionPlanController.canSkipModule(withModule));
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