package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests for D-31: every session created by the {@link SessionService} has its safety checks,
 * also the sessions of every exercise of a protocol, with nothing registered from outside.
 */
class SessionServiceSafetyTest {

    private static final int SECONDS = 2;
    private static final int MAX_SAFE_HEART_RATE = 120;
    private static final TelemetrySample SAFE = FakeTelemetryProvider.sample(100, 0);
    private static final TelemetrySample HEART_RATE_TOO_HIGH =
            FakeTelemetryProvider.sample(MAX_SAFE_HEART_RATE + 1, 0);
    private static final Exercise SQUAT = exercise("Squat");
    private static final Exercise LUNGE = exercise("Lunge");

    @Test
    void aSingleSessionPausesForSafetyWithoutAnyRegistration() {
        SessionService service = serviceGiving(HEART_RATE_TOO_HIGH);
        ExerciseSession session = service.start(SQUAT, ClinicalProfileType.CARDIAC_REHAB);

        session.tick();

        assertEquals(SessionStateType.SAFETY_PAUSED, session.getState());
        assertFalse(session.getSafetyCauses().isEmpty());
    }

    @Test
    void aSafeSampleDoesNotPause() {
        SessionService service = serviceGiving(SAFE);
        ExerciseSession session = service.start(SQUAT, ClinicalProfileType.CARDIAC_REHAB);

        session.tick();

        assertEquals(SessionStateType.RUNNING, session.getState());
    }

    @Test
    void everyExerciseOfAProtocolIsWatched() {
        // Safe for the whole first exercise, then too high during the second one.
        SessionService service = serviceGiving(SAFE, SAFE, HEART_RATE_TOO_HIGH);
        ProtocolRun run = service.startProtocol(
                new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB),
                List.of(List.of(SQUAT), List.of(LUNGE)), new SequentialMode());

        for (int i = 0; i <= SECONDS; i++) {
            run.tick();
        }

        ExerciseSession second = run.getCurrentSession().orElseThrow();
        assertEquals(LUNGE, second.getCurrentExercise());
        assertEquals(SessionStateType.SAFETY_PAUSED, second.getState());
    }

    private static SessionService serviceGiving(TelemetrySample... samples) {
        FakeTelemetryProvider provider = new FakeTelemetryProvider(samples);
        return new SessionService(profile -> provider);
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
