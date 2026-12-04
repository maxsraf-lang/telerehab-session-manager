package it.unisa.telerehab.telemetry;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileRegistry;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;

class MedsimTelemetryProviderTest {

    private static final long SEED = 42L;
    private static final double TOLERANCE = 1e-9;

    /** deltaSeconds, intensity, resting (1 = true): exercise, a rest whose intensity must be ignored, exercise again. */
    private static final int[][] STEPS = {
        {1, 3, 0}, {5, 6, 0}, {10, 10, 0}, {5, 7, 1}, {1, 4, 0}, {20, 0, 1}
    };

    static List<ClinicalProfile> allProfiles() {
        return new ClinicalProfileRegistry().getAll();
    }

    @ParameterizedTest
    @MethodSource("allProfiles")
    void returnsTheSamplesOfTheSimulatorWithTheSameSeed(ClinicalProfile profile) {
        TelemetryProvider provider = new MedsimTelemetryProvider(profile, SEED);
        PatientTelemetrySimulator simulator = new PatientTelemetrySimulator(profile, SEED);

        for (int[] step : STEPS) {
            boolean resting = step[2] == 1;
            TelemetrySample expected = simulator.step(step[0], step[1], resting);
            TelemetrySample actual = provider.next(step[0], step[1], resting);
            assertSameSample(expected, actual);
        }
    }

    @Test
    void resetRestartsFromTheBaselineWithTheSameTrajectory() {
        TelemetryProvider provider = new MedsimTelemetryProvider(ClinicalProfileType.CARDIAC_REHAB, SEED);
        TelemetrySample first = provider.next(5, 6, false);
        provider.next(10, 8, false);
        provider.next(10, 8, false);

        provider.reset();

        assertSameSample(first, provider.next(5, 6, false));
    }

    @Test
    void nullProfileIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new MedsimTelemetryProvider(null, SEED));
        assertEquals(MedsimTelemetryProvider.PROFILE_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void invalidArgumentsAreRejectedAsDocumented() {
        TelemetryProvider provider = new MedsimTelemetryProvider(ClinicalProfileType.ATHLETIC, SEED);
        assertThrows(IllegalArgumentException.class, () -> provider.next(0, 5, false));
        assertThrows(IllegalArgumentException.class, () -> provider.next(5, -1, false));
        assertThrows(IllegalArgumentException.class, () -> provider.next(5, 11, false));
    }

    private static void assertSameSample(TelemetrySample expected, TelemetrySample actual) {
        assertAll(
            () -> assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds()),
            () -> assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm(), TOLERANCE),
            () -> assertEquals(expected.getSpo2Percentage(), actual.getSpo2Percentage(), TOLERANCE),
            () -> assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex(), TOLERANCE),
            () -> assertEquals(expected.getPainScore(), actual.getPainScore())
        );
    }
}