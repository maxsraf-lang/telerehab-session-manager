package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for D-30 (US-22, US-23): during a run an exercise is appended at the end of the
 * remaining sequence (D-11) and an exercise not started yet can be removed; the protocol's own
 * list never changes (D-43).
 */
class ProtocolRunChangesTest {

    private static final int SECONDS = 2;
    private static final int REST_SECONDS = 2;
    private static final Exercise SQUAT = exercise("Squat");
    private static final Exercise LUNGE = exercise("Lunge");
    private static final Exercise PLANK = exercise("Plank");

    private int rest;

    @BeforeEach
    void setUp() {
        rest = 0;
    }

    @Test
    void addedExerciseRunsAtTheEndOfTheRemainingSequence() {
        ProtocolRun run = started(SQUAT, LUNGE);

        run.addExercise(PLANK);

        assertEquals(List.of(LUNGE, PLANK), run.getUpcomingExercises());
        ticks(run, 2 * SECONDS);
        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
        ticks(run, SECONDS);
        assertTrue(run.isFinished());
    }

    @Test
    void addedOnTheLastExerciseBecomesTheNextOne() {
        ProtocolRun run = started(SQUAT);
        assertEquals(Optional.empty(), run.getNextExercise());

        run.addExercise(PLANK);

        assertEquals(Optional.of(PLANK), run.getNextExercise());
        ticks(run, SECONDS);
        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
    }

    @Test
    void addIsAllowedOnlyWhileTheRunIsInProgress() {
        ProtocolRun run = run(SQUAT);
        assertFalse(run.canAddExercise());
        assertThrows(IllegalStateException.class, () -> run.addExercise(PLANK));

        run.start();
        assertTrue(run.canAddExercise());
        ticks(run, SECONDS);

        assertFalse(run.canAddExercise());
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> run.addExercise(PLANK));
        assertEquals(ProtocolRun.CANNOT_ADD_MESSAGE, e.getMessage());
    }

    @Test
    void addingNothingIsRejected() {
        ProtocolRun run = started(SQUAT);

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> run.addExercise(null));

        assertEquals(ProtocolRun.EXERCISE_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void removedUpcomingExerciseIsNotExecuted() {
        ProtocolRun run = started(SQUAT, LUNGE, PLANK);

        run.removeUpcoming(0);

        assertEquals(List.of(PLANK), run.getUpcomingExercises());
        ticks(run, SECONDS);
        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
    }

    @Test
    void removingTheLastUpcomingEndsTheRunAfterTheCurrentOne() {
        ProtocolRun run = started(SQUAT, LUNGE);

        run.removeUpcoming(0);
        ticks(run, SECONDS);

        assertTrue(run.isFinished());
    }

    @Test
    void currentAndCompletedExercisesCannotBeRemoved() {
        ProtocolRun run = started(SQUAT, LUNGE, PLANK);
        ticks(run, SECONDS);

        assertTrue(run.canRemoveUpcoming(0));
        assertFalse(run.canRemoveUpcoming(-1));
        assertFalse(run.canRemoveUpcoming(1));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> run.removeUpcoming(1));
        assertEquals(ProtocolRun.NOT_REMOVABLE_MESSAGE + 1, e.getMessage());
        assertEquals(List.of(PLANK), run.getUpcomingExercises());
    }

    @Test
    void nothingCanBeRemovedBeforeStartOrAfterTheEnd() {
        ProtocolRun run = run(SQUAT, LUNGE);
        assertFalse(run.canRemoveUpcoming(0));

        run.start();
        ticks(run, 2 * SECONDS);

        assertFalse(run.canRemoveUpcoming(0));
    }

    @Test
    void exerciseRemovedDuringTheRestIsSkipped() {
        rest = REST_SECONDS;
        ProtocolRun run = started(SQUAT, LUNGE, PLANK);
        ticks(run, SECONDS);
        assertEquals(List.of(LUNGE, PLANK), run.getUpcomingExercises());

        run.removeUpcoming(0);
        ticks(run, REST_SECONDS);

        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
    }

    @Test
    void theProtocolListIsNeverChanged() {
        List<Exercise> protocolExercises = new ArrayList<>(List.of(SQUAT, LUNGE, PLANK));
        ProtocolRun run = new ProtocolRun(protocolExercises, ClinicalProfileType.CARDIAC_REHAB,
                mode(), profile -> new FakeTelemetryProvider());
        run.start();

        run.addExercise(SQUAT);
        run.removeUpcoming(0);

        assertEquals(List.of(SQUAT, LUNGE, PLANK), protocolExercises);
    }

    private ProtocolRun started(Exercise... exercises) {
        ProtocolRun run = run(exercises);
        run.start();
        return run;
    }

    private ProtocolRun run(Exercise... exercises) {
        return new ProtocolRun(List.of(exercises), ClinicalProfileType.CARDIAC_REHAB, mode(),
                profile -> new FakeTelemetryProvider());
    }

    /** One cycle, no change to the next exercise, the rest chosen by the test. */
    private ExecutionMode mode() {
        return new ExecutionMode() {
            @Override
            public String getDisplayName() {
                return "Test";
            }

            @Override
            public int getCycles() {
                return 1;
            }

            @Override
            public int getRestSecondsAfter(ExerciseResult previous) {
                return rest;
            }

            @Override
            public Exercise prepareNext(Exercise next, ExerciseResult previous) {
                return next;
            }
        };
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
