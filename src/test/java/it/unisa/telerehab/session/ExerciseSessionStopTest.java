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
 * Tests for D-19 (US-19): Stop from Running or Paused to Stopped, a final state; Stop in Idle,
 * Completed or Stopped is rejected and changes nothing. Stop from Safety-Paused is tested with
 * A-14, where that state is written.
 */
class ExerciseSessionStopTest {

    private static final int DURATION_SECONDS = 3;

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
    void stopFromRunningGoesToStoppedAndNotifies() {
        start();

        session.stop();

        assertEquals(SessionStateType.STOPPED, session.getState());
        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.STOPPED), states);
    }

    @Test
    void stopFromPausedGoesToStopped() {
        start();
        session.pause();

        session.stop();

        assertEquals(SessionStateType.STOPPED, session.getState());
    }

    @Test
    void stoppedSessionIgnoresTicksAndKeepsItsTime() {
        start();
        session.tick();
        session.stop();
        int samplesAtStop = provider.getCalls().size();

        for (int i = 0; i < DURATION_SECONDS * 2; i++) {
            session.tick();
        }

        assertEquals(samplesAtStop, provider.getCalls().size());
        assertEquals(1, session.getElapsedSeconds());
        assertEquals(SessionStateType.STOPPED, session.getState());
    }

    @Test
    void stoppedSessionCannotBeResumedOrPaused() {
        start();
        session.stop();

        assertThrows(IllegalStateException.class, session::resume);
        assertThrows(IllegalStateException.class, session::pause);
        assertEquals(SessionStateType.STOPPED, session.getState());
    }

    @Test
    void stopBeforeStartIsRejected() {
        IllegalStateException e = assertThrows(IllegalStateException.class, session::stop);

        assertEquals(SessionState.NOT_ALLOWED_MESSAGE + "stop in Idle", e.getMessage());
        assertEquals(SessionStateType.IDLE, session.getState());
    }

    @Test
    void stopAfterCompletedIsRejected() {
        start();
        completeTheExercise();

        assertThrows(IllegalStateException.class, session::stop);
        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    @Test
    void stopTwiceIsRejected() {
        start();
        session.stop();

        assertThrows(IllegalStateException.class, session::stop);
        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.STOPPED), states);
    }

    private void start() {
        session.start(exercise(), ClinicalProfileType.CARDIAC_REHAB);
    }

    private void completeTheExercise() {
        for (int i = 0; i < DURATION_SECONDS; i++) {
            session.tick();
        }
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
