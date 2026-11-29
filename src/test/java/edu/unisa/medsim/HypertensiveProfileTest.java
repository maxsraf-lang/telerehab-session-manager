package edu.unisa.medsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link HypertensiveProfile} (US-13). */
class HypertensiveProfileTest {

    private static final long NOMINAL_SEED = 42L;
    private static final int STEPS = 30;
    private static final int STEP_SECONDS = 5;
    private static final int INTENSITY = 6;
    private static final double TOLERANCE = 1e-9;

    @Test
    void nameIsHypertensive() {
        HypertensiveProfile profile = new HypertensiveProfile();

        assertEquals("HYPERTENSIVE", profile.name());
        assertEquals("HYPERTENSIVE", profile.toString());
    }

    @Test
    void simulatorStartsFromTheProfileBaselines() {
        HypertensiveProfile profile = new HypertensiveProfile();
        PatientTelemetrySimulator simulator = new PatientTelemetrySimulator(profile, NOMINAL_SEED);

        TelemetrySample start = simulator.getCurrentSample();

        assertEquals(profile.getDefaultBaselineHr(), start.getHeartRateBpm(), TOLERANCE);
        assertEquals(profile.getDefaultBaselineSpo2(), start.getSpo2Percentage(), TOLERANCE);
    }

    @Test
    void sameSeedGivesTheSameTrajectory() {
        PatientTelemetrySimulator first = new PatientTelemetrySimulator(new HypertensiveProfile(), NOMINAL_SEED);
        PatientTelemetrySimulator second = new PatientTelemetrySimulator(new HypertensiveProfile(), NOMINAL_SEED);

        for (int i = 0; i < STEPS; i++) {
            TelemetrySample a = first.step(STEP_SECONDS, INTENSITY, false);
            TelemetrySample b = second.step(STEP_SECONDS, INTENSITY, false);
            assertEquals(a.getHeartRateBpm(), b.getHeartRateBpm(), TOLERANCE, "heart rate at step " + (i + 1));
            assertEquals(a.getSpo2Percentage(), b.getSpo2Percentage(), TOLERANCE, "SpO2 at step " + (i + 1));
            assertEquals(a.getFatigueIndex(), b.getFatigueIndex(), TOLERANCE, "fatigue at step " + (i + 1));
            assertEquals(a.getPainScore(), b.getPainScore(), "pain at step " + (i + 1));
        }
    }

    @Test
    void heartRateRisesMoreThanAthleticAtTheSameIntensity() {
        double hypertensiveRise = heartRateRise(new HypertensiveProfile());
        double athleticRise = heartRateRise(ClinicalProfileType.ATHLETIC);

        assertTrue(hypertensiveRise > athleticRise,
                "HYPERTENSIVE rise " + hypertensiveRise + " should exceed ATHLETIC rise " + athleticRise);
    }

    @Test
    void registryFindsHypertensiveByName() {
        ClinicalProfileRegistry registry = new ClinicalProfileRegistry();

        assertEquals(5, registry.getAll().size());
        assertTrue(registry.findByName(HypertensiveProfile.NAME).isPresent());
    }

    /** Heart-rate increase from the resting baseline after the same exercise, same seed. */
    private static double heartRateRise(ClinicalProfile profile) {
        PatientTelemetrySimulator simulator = new PatientTelemetrySimulator(profile, NOMINAL_SEED);
        double baseline = simulator.getCurrentSample().getHeartRateBpm();
        TelemetrySample last = simulator.getCurrentSample();
        for (int i = 0; i < STEPS; i++) {
            last = simulator.step(STEP_SECONDS, INTENSITY, false);
        }
        return last.getHeartRateBpm() - baseline;
    }
}