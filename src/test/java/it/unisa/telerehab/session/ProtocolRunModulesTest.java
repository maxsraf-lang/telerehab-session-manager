package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for C-37 (US-54): a run created in blocks skips the rest of a module in one step; and for
 * C-39/C-40 (US-57, US-58): an exercise not started yet moves one place up or down. The protocol
 * never changes (D-43): only the sequence of the run.
 */
class ProtocolRunModulesTest {

    private static final int SECONDS = 2;
    private static final Exercise WARM_UP = exercise("Warm up");
    private static final Exercise SQUAT = exercise("Squat");
    private static final Exercise LUNGE = exercise("Lunge");
    private static final Exercise BRIDGE = exercise("Bridge");
    private static final Exercise PLANK = exercise("Plank");
    /** Warm up, then a module of three exercises, then Plank. */
    private static final List<List<Exercise>> PROTOCOL =
            List.of(List.of(WARM_UP), List.of(SQUAT, LUNGE, BRIDGE), List.of(PLANK));

    // C-37: Skip module

    @Test
    void skipModuleJumpsToTheFirstExerciseAfterTheModule() {
        ProtocolRun run = started(PROTOCOL, 1);
        assertFalse(run.canSkipModule()); // Warm up is not in a module
        ticks(run, SECONDS);
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());

        assertTrue(run.canSkipModule());
        run.skipModule();

        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
        assertEquals(SessionStateType.RUNNING, run.getCurrentSession().orElseThrow().getState());
    }

    @Test
    void skipModuleWorksFromAnyExerciseOfTheModule() {
        ProtocolRun run = started(PROTOCOL, 1);
        ticks(run, 2 * SECONDS);
        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());

        run.skipModule();

        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
    }

    @Test
    void skipModuleIsNotAllowedWhenNothingFollowsTheModule() {
        ProtocolRun run = started(List.of(List.of(WARM_UP), List.of(SQUAT, LUNGE)), 1);
        ticks(run, SECONDS);

        assertFalse(run.canSkipModule());
        assertThrows(IllegalStateException.class, run::skipModule);
    }

    @Test
    void inCircuitModeSkipModuleGoesToTheNextCycle() {
        ProtocolRun run = started(List.of(List.of(WARM_UP), List.of(SQUAT, LUNGE)), 2);
        ticks(run, SECONDS);

        assertTrue(run.canSkipModule());
        run.skipModule();

        assertEquals(2, run.getCurrentCycle());
        assertEquals(Optional.of(WARM_UP), run.getCurrentExercise());
    }

    @Test
    void skipModuleIsNotAllowedBeforeStartOrAfterTheEnd() {
        ProtocolRun run = ProtocolRun.inBlocks(PROTOCOL, ClinicalProfileType.CARDIAC_REHAB,
                new CircuitMode(1), profile -> new FakeTelemetryProvider());
        assertFalse(run.canSkipModule());
        run.start();
        ticks(run, SECONDS);
        run.getCurrentSession().orElseThrow().stop();

        assertTrue(run.isFinished());
        assertFalse(run.canSkipModule());
    }

    @Test
    void skipModuleIsAllowedWhilePausedAsSkip() {
        ProtocolRun run = started(PROTOCOL, 1);
        ticks(run, SECONDS);
        run.getCurrentSession().orElseThrow().pause();

        assertTrue(run.canSkipModule());
    }

    @Test
    void listenersSeeTheRunGoOnAfterSkipModule() {
        ProtocolRun run = inBlocks(PROTOCOL, 1);
        List<SessionStateType> states = new ArrayList<>();
        run.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
        run.start();
        ticks(run, SECONDS);

        run.skipModule();

        assertFalse(states.contains(SessionStateType.STOPPED));
        assertFalse(run.isFinished());
    }

    @Test
    void anAddedExerciseIsNeverPartOfAModule() {
        ProtocolRun run = started(List.of(List.of(SQUAT, LUNGE)), 1);
        assertFalse(run.canSkipModule()); // nothing after the module yet

        run.addExercise(PLANK);

        assertTrue(run.canSkipModule());
        run.skipModule();
        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
        assertFalse(run.canSkipModule());
    }

    @Test
    void aModuleReducedToOneExerciseIsSkippedWithSkip() {
        ProtocolRun run = started(List.of(List.of(WARM_UP), List.of(SQUAT, LUNGE), List.of(PLANK)),
                1);
        run.removeUpcoming(1); // Lunge: the module is only Squat now
        ticks(run, SECONDS);

        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        assertFalse(run.canSkipModule());
        assertTrue(run.canSkip());
    }

    @Test
    void withoutBlocksEveryExerciseIsABlockOfItsOwn() {
        ProtocolRun run = new ProtocolRun(List.of(SQUAT, LUNGE, PLANK),
                ClinicalProfileType.CARDIAC_REHAB, new CircuitMode(1),
                profile -> new FakeTelemetryProvider());
        run.start();

        assertFalse(run.canSkipModule());
    }

    @Test
    void emptyBlocksAreIgnoredButSomeExerciseIsRequired() {
        ProtocolRun run = started(List.of(List.of(), List.of(SQUAT, LUNGE), List.of(PLANK)), 1);
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        assertTrue(run.canSkipModule());

        assertThrows(IllegalArgumentException.class, () -> inBlocks(List.of(List.of()), 1));
        assertThrows(NullPointerException.class, () -> inBlocks(null, 1));
    }

    // C-39 / C-40: move up and down

    @Test
    void anUpcomingExerciseMovesUpAndDown() {
        ProtocolRun run = started(List.of(List.of(WARM_UP), List.of(SQUAT), List.of(LUNGE),
                List.of(PLANK)), 1);

        run.moveUpcomingUp(2);
        assertEquals(List.of(SQUAT, PLANK, LUNGE), run.getUpcomingExercises());

        run.moveUpcomingDown(0);
        assertEquals(List.of(PLANK, SQUAT, LUNGE), run.getUpcomingExercises());
        assertEquals(Optional.of(PLANK), run.getNextExercise());
    }

    @Test
    void theRunExecutesTheNewOrder() {
        ProtocolRun run = started(List.of(List.of(WARM_UP), List.of(SQUAT), List.of(PLANK)), 1);

        run.moveUpcomingDown(0);
        ticks(run, SECONDS);

        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
    }

    @Test
    void theFirstUpcomingCannotPassTheCurrentAndTheLastCannotGoDown() {
        ProtocolRun run = started(List.of(List.of(WARM_UP), List.of(SQUAT), List.of(PLANK)), 1);

        assertFalse(run.canMoveUpcomingUp(0));
        assertTrue(run.canMoveUpcomingUp(1));
        assertTrue(run.canMoveUpcomingDown(0));
        assertFalse(run.canMoveUpcomingDown(1));
        assertFalse(run.canMoveUpcomingUp(2));
        assertFalse(run.canMoveUpcomingDown(-1));
        assertThrows(IllegalArgumentException.class, () -> run.moveUpcomingUp(0));
        assertThrows(IllegalArgumentException.class, () -> run.moveUpcomingDown(1));
    }

    @Test
    void movesAreNotAllowedBeforeStartOrAfterTheEnd() {
        ProtocolRun run = inBlocks(List.of(List.of(WARM_UP), List.of(SQUAT), List.of(PLANK)), 1);
        assertFalse(run.canMoveUpcomingDown(0));

        run.start();
        run.getCurrentSession().orElseThrow().stop();

        assertFalse(run.canMoveUpcomingDown(0));
        assertFalse(run.canMoveUpcomingUp(1));
    }

    @Test
    void aMovedExerciseKeepsItsModule() {
        ProtocolRun run = started(PROTOCOL, 1);
        run.moveUpcomingUp(3); // Plank before Bridge: Squat, Lunge, Plank, Bridge
        ticks(run, SECONDS);
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());

        run.skipModule(); // the module ends where Plank, of another block, starts

        assertEquals(Optional.of(PLANK), run.getCurrentExercise());
        assertEquals(List.of(BRIDGE), run.getUpcomingExercises());
    }

    private static ProtocolRun started(List<List<Exercise>> blocks, int cycles) {
        ProtocolRun run = inBlocks(blocks, cycles);
        run.start();
        return run;
    }

    /** Circuit mode: no rest and no change to the next exercise, with the given cycles. */
    private static ProtocolRun inBlocks(List<List<Exercise>> blocks, int cycles) {
        return ProtocolRun.inBlocks(blocks, ClinicalProfileType.CARDIAC_REHAB,
                new CircuitMode(cycles), profile -> new FakeTelemetryProvider());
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
