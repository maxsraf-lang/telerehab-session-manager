package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;
import it.unisa.telerehab.telemetry.TelemetryProvider;

/**
 * Tests for D-22: a {@link ProtocolRun} is created only with everything it needs, and never for
 * an empty protocol (US-20: Start is disabled for an empty protocol). The execution itself is
 * tested with D-23.
 */
class ProtocolRunTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;
    private static final Function<ClinicalProfile, TelemetryProvider> PROVIDERS =
            profile -> new FakeTelemetryProvider();
    private static final List<Exercise> EXERCISES = List.of(exercise("Squat"), exercise("Lunge"));

    /** A mode that runs the sequence once, with no rest and no change: enough for these tests. */
    private static final ExecutionMode ONCE = new ExecutionMode() {
        @Override
        public String getDisplayName() {
            return "Once";
        }

        @Override
        public int getCycles() {
            return 1;
        }

        @Override
        public int getRestSecondsAfter(ExerciseResult previous) {
            return 0;
        }

        @Override
        public Exercise prepareNext(Exercise next, ExerciseResult previous) {
            return next;
        }
    };

    @Test
    void keepsTheModeChosenAtStart() {
        ProtocolRun run = new ProtocolRun(EXERCISES, PROFILE, ONCE, PROVIDERS);

        assertSame(ONCE, run.getMode());
        assertEquals(1, run.getTotalCycles());
    }

    @Test
    void emptyProtocolIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new ProtocolRun(List.of(), PROFILE, ONCE, PROVIDERS));

        assertEquals(ProtocolRun.NO_EXERCISES_MESSAGE, e.getMessage());
    }

    @Test
    void missingExercisesAreRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new ProtocolRun(null, PROFILE, ONCE, PROVIDERS));

        assertEquals(ProtocolRun.EXERCISES_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void missingProfileIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new ProtocolRun(EXERCISES, null, ONCE, PROVIDERS));

        assertEquals(ProtocolRun.PROFILE_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void missingModeIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new ProtocolRun(EXERCISES, PROFILE, null, PROVIDERS));

        assertEquals(ProtocolRun.MODE_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void missingProviderFactoryIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new ProtocolRun(EXERCISES, PROFILE, ONCE, null));

        assertEquals(ProtocolRun.PROVIDER_FACTORY_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void exerciseResultNeedsTheExercise() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new ExerciseResult(null, 120, 5));

        assertEquals(ExerciseResult.EXERCISE_REQUIRED_MESSAGE, e.getMessage());
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(3)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
