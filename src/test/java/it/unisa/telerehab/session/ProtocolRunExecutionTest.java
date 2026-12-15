package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for D-23 (US-20): the exercises of a protocol run in order, one session each, with the
 * target profile and one telemetry provider for the whole run (D-10); the mode decides the rest,
 * the next exercise and the cycles. D-24: the listeners see the run as one session, and the
 * per-session listeners are built for every exercise.
 */
class ProtocolRunExecutionTest {

    private static final ClinicalProfile TARGET = ClinicalProfileType.CARDIAC_REHAB;
    private static final int SQUAT_SECONDS = 3;
    private static final int LUNGE_SECONDS = 2;
    private static final Exercise SQUAT = exercise("Squat", SQUAT_SECONDS);
    private static final Exercise LUNGE = exercise("Lunge", LUNGE_SECONDS);

    private FakeTelemetryProvider provider;
    private final List<ClinicalProfile> providersBuiltFor = new ArrayList<>();
    private final List<String> events = new ArrayList<>();
    private int samples;
    private TestMode mode;

    @BeforeEach
    void setUp() {
        provider = new FakeTelemetryProvider();
        mode = new TestMode();
    }

    @Test
    void startRunsTheFirstExerciseWithTheTargetProfile() {
        ProtocolRun run = run(SQUAT, LUNGE);

        run.start();

        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        assertEquals(SessionStateType.RUNNING, run.getCurrentSession().orElseThrow().getState());
        assertEquals(List.of(TARGET), providersBuiltFor);
    }

    @Test
    void exercisesRunInOrderOneSessionEach() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();
        ExerciseSession first = run.getCurrentSession().orElseThrow();

        ticks(run, SQUAT_SECONDS);

        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());
        assertNotSame(first, run.getCurrentSession().orElseThrow());
        assertEquals(SessionStateType.COMPLETED, first.getState());
    }

    @Test
    void simulatorIsNotResetBetweenExercises() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();

        ticks(run, SQUAT_SECONDS + LUNGE_SECONDS);

        assertEquals(List.of(TARGET), providersBuiltFor);
        assertEquals(SQUAT_SECONDS + LUNGE_SECONDS, provider.getCalls().size());
        assertEquals(0, provider.getResetCount());
    }

    @Test
    void runEndsAfterTheLastExercise() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();

        ticks(run, SQUAT_SECONDS + LUNGE_SECONDS);

        assertTrue(run.isFinished());
        assertEquals(Optional.empty(), run.getCurrentExercise());
        assertEquals(Optional.empty(), run.getNextExercise());
        run.tick();
        assertEquals(SQUAT_SECONDS + LUNGE_SECONDS, provider.getCalls().size());
    }

    @Test
    void nextIsEmptyOnTheLastExercise() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();
        assertEquals(Optional.of(LUNGE), run.getNextExercise());
        assertEquals(List.of(LUNGE), run.getUpcomingExercises());

        ticks(run, SQUAT_SECONDS);

        assertEquals(Optional.empty(), run.getNextExercise());
        assertEquals(List.of(), run.getUpcomingExercises());
        assertFalse(run.isFinished());
    }

    @Test
    void listenersSeeTheWholeRunAsOneSession() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.addListener(recorder());
        run.start();

        ticks(run, SQUAT_SECONDS + LUNGE_SECONDS);

        assertEquals(List.of("Running", "Running", "Completed"), events);
        assertEquals(SQUAT_SECONDS + LUNGE_SECONDS, samples);
    }

    @Test
    void stopIsPassedOnToTheListeners() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.addListener(recorder());
        run.start();

        run.getCurrentSession().orElseThrow().stop();

        assertEquals(List.of("Running", "Stopped"), events);
    }

    @Test
    void listenerAddedAfterStartFollowsTheRun() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();

        run.addListener(recorder());
        ticks(run, SQUAT_SECONDS + LUNGE_SECONDS);

        assertEquals(List.of("Running", "Completed"), events);
    }

    @Test
    void perSessionListenersAreBuiltForEveryExercise() {
        List<ExerciseSession> built = new ArrayList<>();
        ProtocolRun run = run(SQUAT, LUNGE);
        run.addPerSessionListener(session -> {
            built.add(session);
            return new SessionListener() { };
        });
        run.start();

        ticks(run, SQUAT_SECONDS);

        assertEquals(2, built.size());
        assertSame(run.getCurrentSession().orElseThrow(), built.get(1));
    }

    @Test
    void stoppingTheCurrentExerciseEndsTheRun() {
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();

        run.getCurrentSession().orElseThrow().stop();
        run.tick();

        assertTrue(run.isFinished());
        assertEquals(0, provider.getCalls().size());
    }

    @Test
    void theModePreparesTheNextExerciseFromThePreviousPeaks() {
        provider = new FakeTelemetryProvider(sample(100, 2), sample(120, 6), sample(110, 4));
        Exercise shortLunge = exercise("Lunge", 1);
        mode.next = shortLunge;
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();

        ticks(run, SQUAT_SECONDS);

        ExerciseResult previous = mode.results.get(0);
        assertSame(SQUAT, previous.exercise());
        assertEquals(120, previous.peakHeartRateBpm());
        assertEquals(6, previous.peakFatigueIndex());
        assertEquals(Optional.of(shortLunge), run.getCurrentExercise());
    }

    @Test
    void restOfTheModeComesBeforeTheNextExercise() {
        mode.rest = 2;
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();

        ticks(run, SQUAT_SECONDS);
        assertEquals(2, run.getRestSecondsLeft());
        assertEquals(Optional.of(LUNGE), run.getNextExercise());
        assertEquals(List.of(LUNGE), run.getUpcomingExercises());
        run.tick();
        assertEquals(1, run.getRestSecondsLeft());
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());

        run.tick();

        assertEquals(0, run.getRestSecondsLeft());
        assertEquals(Optional.of(LUNGE), run.getCurrentExercise());
        // one sample at rest for each second of the rest (A-19): the patient recovers
        assertEquals(SQUAT_SECONDS + mode.rest, provider.getCalls().size());
    }

    @Test
    void cyclesRepeatTheWholeSequence() {
        mode.cycles = 2;
        ProtocolRun run = run(SQUAT, LUNGE);
        run.start();
        ticks(run, SQUAT_SECONDS);
        assertEquals(Optional.of(SQUAT), run.getNextExercise());

        ticks(run, LUNGE_SECONDS);

        assertEquals(2, run.getCurrentCycle());
        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        ticks(run, SQUAT_SECONDS + LUNGE_SECONDS);
        assertTrue(run.isFinished());
    }

    @Test
    void startTwiceIsRejected() {
        ProtocolRun run = run(SQUAT);
        run.start();

        IllegalStateException e = assertThrows(IllegalStateException.class, run::start);

        assertEquals(ProtocolRun.ALREADY_STARTED_MESSAGE, e.getMessage());
    }

    @Test
    void tickBeforeStartIsRejected() {
        ProtocolRun run = run(SQUAT);

        IllegalStateException e = assertThrows(IllegalStateException.class, run::tick);

        assertEquals(ProtocolRun.NOT_STARTED_MESSAGE, e.getMessage());
    }

    /** Records the states (as text) and counts the samples it receives. */
    private SessionListener recorder() {
        return new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                events.add(state.getDisplayName());
            }

            @Override
            public void onSample(TelemetrySample sample) {
                samples++;
            }
        };
    }

    private ProtocolRun run(Exercise... exercises) {
        return new ProtocolRun(List.of(exercises), TARGET, mode, profile -> {
            providersBuiltFor.add(profile);
            return provider;
        });
    }

    private static void ticks(ProtocolRun run, int count) {
        for (int i = 0; i < count; i++) {
            run.tick();
        }
    }

    private static TelemetrySample sample(double heartRateBpm, double fatigueIndex) {
        return new TelemetrySample(0, heartRateBpm, 98.0, fatigueIndex, 0);
    }

    private static Exercise exercise(String name, int seconds) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(seconds)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }

    /** A mode set by each test: cycles, rest and next exercise; it records what it receives. */
    private static final class TestMode implements ExecutionMode {
        private int cycles = 1;
        private int rest;
        private Exercise next;
        private final List<ExerciseResult> results = new ArrayList<>();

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
        public Exercise prepareNext(Exercise planned, ExerciseResult previous) {
            results.add(previous);
            return next != null ? next : planned;
        }
    }
}
