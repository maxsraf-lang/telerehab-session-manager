package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests of the State pattern of {@link ExerciseSession} (D-16, US-16): pause, frozen clock and
 * telemetry, actions not allowed, safety pause ignored outside Running.
 */
class ExerciseSessionStateTest {

    private static final int DURATION_SECONDS = 2;
    private static final List<SafetyCause> CAUSES = List.of(
            new SafetyCause(SafetyCause.Type.PAIN, 8, SafetyMonitor.PAIN_CRITICAL_LIMIT));

    private FakeTelemetryProvider provider;
    private ExerciseSession session;
    private final List<SessionStateType> states = new ArrayList<>();

    @BeforeEach
    void setUp() {
        provider = new FakeTelemetryProvider();
        session = new ExerciseSession(profile -> provider);
        session.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
    }

    @Test
    void pauseFromRunningGoesToPausedAndNotifies() {
        start();

        session.pause();

        assertEquals(SessionStateType.PAUSED, session.getState());
        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.PAUSED), states);
    }

    @Test
    void pausedSessionFreezesClockAndTelemetry() {
        start();
        session.tick();
        session.pause();
        int samplesBeforePause = provider.getCalls().size();

        for (int i = 0; i < DURATION_SECONDS * 5; i++) {
            session.tick();
        }

        // Ticks well past the duration: no sample, and the exercise does not complete.
        assertEquals(samplesBeforePause, provider.getCalls().size());
        assertEquals(SessionStateType.PAUSED, session.getState());
    }

    @Test
    void pauseBeforeStartIsRejected() {
        IllegalStateException e = assertThrows(IllegalStateException.class, session::pause);

        assertEquals(SessionState.NOT_ALLOWED_MESSAGE + "pause in Idle", e.getMessage());
        assertEquals(SessionStateType.IDLE, session.getState());
    }

    @Test
    void pauseWhilePausedIsRejected() {
        start();
        session.pause();

        assertThrows(IllegalStateException.class, session::pause);
        assertEquals(SessionStateType.PAUSED, session.getState());
    }

    @Test
    void pauseAfterCompletedIsRejected() {
        start();
        completeTheExercise();

        assertThrows(IllegalStateException.class, session::pause);
        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    @Test
    void startWhilePausedIsRejected() {
        start();
        session.pause();

        assertThrows(IllegalStateException.class,
                () -> session.start(exercise(), ClinicalProfileType.ATHLETIC));
        assertEquals(SessionStateType.PAUSED, session.getState());
    }

    @Test
    void safetyPauseIsIgnoredBeforeStart() {
        session.safetyPause(CAUSES);

        assertEquals(SessionStateType.IDLE, session.getState());
        assertEquals(List.of(), states);
    }

    @Test
    void safetyPauseIsIgnoredWhilePaused() {
        start();
        session.pause();

        session.safetyPause(CAUSES);

        assertEquals(SessionStateType.PAUSED, session.getState());
    }

    @Test
    void safetyPauseIsIgnoredAfterCompleted() {
        start();
        completeTheExercise();

        session.safetyPause(CAUSES);

        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    @Test
    void nullCausesAreRejected() {
        start();

        assertThrows(NullPointerException.class, () -> session.safetyPause(null));
        assertEquals(SessionStateType.RUNNING, session.getState());
    }

    private void start() {
        session.start(exercise(), ClinicalProfileType.CARDIAC_REHAB);
    }

    private void completeTheExercise() {
        for (int i = 0; i < DURATION_SECONDS; i++) {
            session.tick();
        }
        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    private static Exercise exercise() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(DURATION_SECONDS)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
