package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests of the actions the Session Monitor may offer in each state (D-17..D-19): the buttons
 * are enabled with these answers, so they must agree with what the states allow.
 */
class ExerciseSessionAllowedActionsTest {

    private static final int DURATION_SECONDS = 2;

    private ExerciseSession session;

    @BeforeEach
    void setUp() {
        FakeTelemetryProvider provider = new FakeTelemetryProvider();
        session = new ExerciseSession(profile -> provider);
    }

    @Test
    void pauseIsNotAllowedBeforeStart() {
        assertFalse(session.canPause());
    }

    @Test
    void pauseIsAllowedWhileRunning() {
        start();

        assertTrue(session.canPause());
    }

    @Test
    void pauseIsNotAllowedWhilePaused() {
        start();
        session.pause();

        assertFalse(session.canPause());
    }

    @Test
    void pauseIsNotAllowedAfterCompleted() {
        start();
        completeTheExercise();

        assertFalse(session.canPause());
    }

    @Test
    void resumeIsNotAllowedBeforeStart() {
        assertFalse(session.canResume());
    }

    @Test
    void resumeIsNotAllowedWhileRunning() {
        start();

        assertFalse(session.canResume());
    }

    @Test
    void resumeIsAllowedWhilePaused() {
        start();
        session.pause();

        assertTrue(session.canResume());
    }

    @Test
    void resumeIsNotAllowedAfterCompleted() {
        start();
        completeTheExercise();

        assertFalse(session.canResume());
    }

    @Test
    void stopIsNotAllowedBeforeStart() {
        assertFalse(session.canStop());
    }

    @Test
    void stopIsAllowedWhileRunning() {
        start();

        assertTrue(session.canStop());
    }

    @Test
    void stopIsAllowedWhilePaused() {
        start();
        session.pause();

        assertTrue(session.canStop());
    }

    @Test
    void stopIsNotAllowedAfterCompleted() {
        start();
        completeTheExercise();

        assertFalse(session.canStop());
    }

    @Test
    void stopIsNotAllowedAfterStopped() {
        start();
        session.stop();

        assertFalse(session.canStop());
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
