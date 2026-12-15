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
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Stop of the whole run (A-19): the clinician can end the protocol also during the rest of the
 * Adaptive mode, when the exercise just finished is already Completed.
 */
class ProtocolRunStopTest {

    private static final int SQUAT_SECONDS = 2;
    private static final int LUNGE_SECONDS = 4;
    /** 120 bpm is 92% of the limit of 130: the Adaptive mode rests after the exercise. */
    private static final TelemetrySample HARD = new TelemetrySample(0, 120, 98.0, 1.0, 0);

    private final List<SessionStateType> states = new ArrayList<>();

    @Test
    void cannotStopBeforeStart() {
        ProtocolRun run = run();

        assertFalse(run.canStop());
        assertThrows(IllegalStateException.class, run::stop);
    }

    @Test
    void stopDuringAnExerciseStopsItsSessionAndEndsTheRun() {
        ProtocolRun run = run();
        run.start();
        ExerciseSession squatSession = run.getCurrentSession().orElseThrow();

        assertTrue(run.canStop());
        run.stop();

        assertEquals(SessionStateType.STOPPED, squatSession.getState());
        assertTrue(run.isFinished());
        assertEquals(SessionStateType.STOPPED, states.get(states.size() - 1));
    }

    @Test
    void stopDuringTheRestEndsTheRunAndTellsTheListeners() {
        ProtocolRun run = run();
        run.start();
        ticks(run, SQUAT_SECONDS);
        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS, run.getRestSecondsLeft());

        assertTrue(run.canStop(), "Stop must be possible during the rest");
        run.stop();

        assertTrue(run.isFinished());
        assertEquals(0, run.getRestSecondsLeft());
        assertEquals(SessionStateType.STOPPED, states.get(states.size() - 1));
        assertEquals(Optional.empty(), run.getCurrentExercise());
    }

    @Test
    void afterAStopDuringTheRestTheNextExerciseNeverStarts() {
        ProtocolRun run = run();
        run.start();
        ticks(run, SQUAT_SECONDS);
        ExerciseSession squatSession = run.getCurrentSession().orElseThrow();
        run.stop();

        ticks(run, AdaptiveMode.ADAPTIVE_REST_SECONDS + LUNGE_SECONDS);

        assertEquals(squatSession, run.getCurrentSession().orElseThrow());
        assertEquals(SessionStateType.COMPLETED, squatSession.getState());
        assertFalse(run.canStop());
        assertThrows(IllegalStateException.class, run::stop);
    }

    private ProtocolRun run() {
        ProtocolRun run = new ProtocolRun(
                List.of(exercise("Squat", SQUAT_SECONDS), exercise("Lunge", LUNGE_SECONDS)),
                ClinicalProfileType.CARDIAC_REHAB, new AdaptiveMode(),
                profile -> new FakeTelemetryProvider(HARD));
        run.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
        return run;
    }

    private static void ticks(ProtocolRun run, int count) {
        for (int i = 0; i < count; i++) {
            run.tick();
        }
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
}