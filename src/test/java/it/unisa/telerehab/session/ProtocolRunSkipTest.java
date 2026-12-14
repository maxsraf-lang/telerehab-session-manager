package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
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
 * Tests for D-26 (US-18, D-08): Skip stops the current exercise and starts the next one at
 * once; it is not allowed on the last exercise, on a protocol of one exercise, during a rest
 * and in Safety-Paused.
 */
class ProtocolRunSkipTest {

    private static final int SECONDS = 3;
    private static final int REST_SECONDS = 2;
    private static final int MAX_SAFE_HEART_RATE = 130;
    private static final Exercise SQUAT = exercise("Squat");
    private static final Exercise LUNGE = exercise("Lunge");

    private int cycles;
    private int rest;
    private final List<ExerciseResult> results = new ArrayList<>();
    private final List<SessionStateType> states = new ArrayList<>();

    @BeforeEach
    void setUp() {
        cycles = 1;
        rest = 0;
    }

    @Test
    void skipStopsTheCurrentExerciseAndStartsTheNextOne() {
        ProtocolRun run = started(SQUAT, LUNGE);
        ExerciseSession first = run.getCurrentSession().orElseThrow();
        run.tick();

        run.skip();

        assertEquals(SessionStateType.STOPPED, first.getState());
        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());
        assertEquals(SessionStateType.RUNNING, run.getCurrentSession().orElseThrow().getState());
        // D-24: the Stopped of a skipped exercise is not passed on, the run goes on.
        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.RUNNING), states);
        assertFalse(run.isFinished());
    }

    @Test
    void skipIsAllowedWhilePaused() {
        ProtocolRun run = started(SQUAT, LUNGE);
        run.getCurrentSession().orElseThrow().pause();

        assertTrue(run.canSkip());
        run.skip();

        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());
    }

    @Test
    void skipIsNotAllowedOnTheLastExercise() {
        ProtocolRun run = started(SQUAT, LUNGE);
        ticks(run, SECONDS);

        assertFalse(run.canSkip());
        IllegalStateException e = assertThrows(IllegalStateException.class, run::skip);
        assertEquals(ProtocolRun.CANNOT_SKIP_MESSAGE, e.getMessage());
        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());
    }

    @Test
    void skipIsNotAllowedOnAProtocolOfOneExercise() {
        ProtocolRun run = started(SQUAT);

        assertFalse(run.canSkip());
    }

    @Test
    void skipIsNotAllowedBeforeStartOrAfterTheEnd() {
        ProtocolRun run = run(SQUAT, LUNGE);
        assertFalse(run.canSkip());

        run.start();
        ticks(run, 2 * SECONDS);

        assertTrue(run.isFinished());
        assertFalse(run.canSkip());
    }

    @Test
    void skipIsNotAllowedInSafetyPaused() {
        ProtocolRun run = started(SQUAT, LUNGE);

        run.getCurrentSession().orElseThrow().safetyPause(List.of(new SafetyCause(
                SafetyCause.Type.HEART_RATE, MAX_SAFE_HEART_RATE + 1, MAX_SAFE_HEART_RATE)));

        assertFalse(run.canSkip());
        assertThrows(IllegalStateException.class, run::skip);
    }

    @Test
    void skipIsNotAllowedDuringARest() {
        rest = REST_SECONDS;
        ProtocolRun run = started(SQUAT, LUNGE);
        ticks(run, SECONDS);

        assertEquals(REST_SECONDS, run.getRestSecondsLeft());
        assertFalse(run.canSkip());
    }

    @Test
    void skipStartsTheNextExerciseWithoutARest() {
        rest = REST_SECONDS;
        ProtocolRun run = started(SQUAT, LUNGE);

        run.skip();

        assertEquals(0, run.getRestSecondsLeft());
        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());
    }

    @Test
    void theModeReceivesTheSkippedExercise() {
        ProtocolRun run = started(SQUAT, LUNGE);

        run.skip();

        assertEquals(1, results.size());
        assertSame(SQUAT, results.get(0).exercise());
    }

    @Test
    void inCircuitModeTheLastExerciseOfACycleCanBeSkipped() {
        cycles = 2;
        ProtocolRun run = started(SQUAT);

        assertTrue(run.canSkip());
        run.skip();

        assertEquals(2, run.getCurrentCycle());
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        assertFalse(run.canSkip());
    }

    private ProtocolRun started(Exercise... exercises) {
        ProtocolRun run = run(exercises);
        run.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
        run.start();
        return run;
    }

    private ProtocolRun run(Exercise... exercises) {
        return new ProtocolRun(List.of(exercises), ClinicalProfileType.CARDIAC_REHAB, mode(),
                profile -> new FakeTelemetryProvider());
    }

    /** Cycles and rest chosen by the test; it records the results it receives. */
    private ExecutionMode mode() {
        return new ExecutionMode() {
            @Override
            public String getDisplayName() {
                return "Test";
            }

            @Override
            public int getCycles() {
                return cycles;
            }

            @Override
            public int getRestSecondsAfter(ExerciseResult previous) {
                return rest;
            }

            @Override
            public Exercise prepareNext(Exercise next, ExerciseResult previous) {
                results.add(previous);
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
                .maxSafeHeartRate(MAX_SAFE_HEART_RATE)
                .build();
    }
}
