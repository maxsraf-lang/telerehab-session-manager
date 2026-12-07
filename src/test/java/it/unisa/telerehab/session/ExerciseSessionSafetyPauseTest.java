package it.unisa.telerehab.session;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Safety pause of the session (A-14, US-24, US-25, D-12): the SafetyMonitor is registered as in
 * MainApp and the FakeTelemetryProvider gives the samples, so the whole chain
 * sample -> monitor -> Running -> Safety-Paused is tested without JavaFX.
 */
class ExerciseSessionSafetyPauseTest {

    private static final int MAX_SAFE_HR = 120;
    private static final int DURATION_SECONDS = 3;
    private static final TelemetrySample SAFE = FakeTelemetryProvider.sample(100, 0);
    private static final TelemetrySample HR_TOO_HIGH =
            FakeTelemetryProvider.sample(MAX_SAFE_HR + 1, 0);

    private final List<SessionStateType> states = new ArrayList<>();
    private FakeTelemetryProvider provider;
    private ExerciseSession session;

    // ---------- Entering Safety-Paused ----------

    @Test
    void safeSamplesKeepTheSessionRunning() {
        startWith(SAFE);

        session.tick();

        assertEquals(SessionStateType.RUNNING, session.getState());
        assertTrue(session.getSafetyCauses().isEmpty());
    }

    @Test
    void heartRateAboveTheLimitGoesToSafetyPausedAndNotifies() {
        startWith(HR_TOO_HIGH);

        session.tick();

        assertEquals(SessionStateType.SAFETY_PAUSED, session.getState());
        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.SAFETY_PAUSED), states);
    }

    @Test
    void theSessionKeepsTheCausesForTheAlert() {
        startWith(FakeTelemetryProvider.sample(MAX_SAFE_HR + 1, SafetyMonitor.PAIN_CRITICAL_LIMIT + 1));

        session.tick();

        assertEquals(List.of(
                new SafetyCause(SafetyCause.Type.HEART_RATE, MAX_SAFE_HR + 1, MAX_SAFE_HR),
                new SafetyCause(SafetyCause.Type.PAIN,
                        SafetyMonitor.PAIN_CRITICAL_LIMIT + 1, SafetyMonitor.PAIN_CRITICAL_LIMIT)),
                session.getSafetyCauses());
    }

    // ---------- While Safety-Paused ----------

    @Test
    void telemetryContinuesAtRestAndTheClockIsFrozen() {
        startWith(HR_TOO_HIGH);
        session.tick();
        int callsBefore = provider.getCalls().size();

        for (int i = 0; i < 5; i++) {
            session.tick();
        }

        assertEquals(0, session.getElapsedSeconds(), "D-12: the clock does not move");
        List<FakeTelemetryProvider.Call> atRest =
                provider.getCalls().subList(callsBefore, provider.getCalls().size());
        assertEquals(5, atRest.size(), "D-12: telemetry continues");
        assertTrue(atRest.stream().allMatch(FakeTelemetryProvider.Call::resting),
                "D-12: telemetry continues with resting = true");
    }

    @Test
    void aNewCauseWhileSafetyPausedOpensNoSecondSafetyPause() {
        startWith(HR_TOO_HIGH);
        session.tick();

        session.tick();
        session.tick();

        assertEquals(1, states.stream().filter(SessionStateType.SAFETY_PAUSED::equals).count());
    }

    @Test
    void aCauseOnTheLastSecondIsNotReplacedByCompleted() {
        provider = new FakeTelemetryProvider(SAFE, SAFE, HR_TOO_HIGH);
        start();

        session.tick();
        session.tick();
        session.tick();

        assertEquals(SessionStateType.SAFETY_PAUSED, session.getState(),
                "the monitor changes the state during the tick: Completed must not replace it");
        assertEquals(DURATION_SECONDS - 1, session.getElapsedSeconds());
    }

    // ---------- Leaving Safety-Paused ----------

    @Test
    void stopIsAllowedAndGoesToStopped() {
        startWith(HR_TOO_HIGH);
        session.tick();

        assertTrue(session.canStop());
        session.stop();

        assertEquals(SessionStateType.STOPPED, session.getState());
        assertTrue(session.getSafetyCauses().isEmpty());
    }

    @Test
    void plainResumeIsNotAllowed() {
        startWith(HR_TOO_HIGH);
        session.tick();

        assertFalse(session.canResume());
        assertThrows(IllegalStateException.class, session::resume);
        assertEquals(SessionStateType.SAFETY_PAUSED, session.getState());
    }

    // ---------- Helpers ----------

    /** Starts a session whose provider gives always the same sample. */
    private void startWith(TelemetrySample sample) {
        provider = new FakeTelemetryProvider(sample);
        start();
    }

    /** Creates the session as SessionService does, with its own SafetyMonitor, and starts it. */
    private void start() {
        session = new ExerciseSession(profile -> provider);
        session.addListener(new SafetyMonitor(session, session::getCurrentExercise));
        session.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
        session.start(exercise(), ClinicalProfileType.CARDIAC_REHAB);
    }

    private static Exercise exercise() {
        return Exercise.builder()
                .name("Treadmill walk").district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(DURATION_SECONDS).intensity(5).maxSafeHeartRate(MAX_SAFE_HR)
                .build();
    }
}