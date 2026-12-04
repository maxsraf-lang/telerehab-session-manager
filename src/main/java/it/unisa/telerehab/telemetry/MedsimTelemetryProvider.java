package it.unisa.telerehab.telemetry;

import java.util.Objects;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;

/**
 * Adapter that provides the telemetry of the provided simulator (Adaptee)
 * through the TelemetryProvider interface (Target).
 * It is the only class of the application that uses PatientTelemetrySimulator.
 */
public final class MedsimTelemetryProvider implements TelemetryProvider {

    static final String PROFILE_REQUIRED_MESSAGE = "A clinical profile is required.";

    private final PatientTelemetrySimulator simulator;

    /**
     * Creates the telemetry of one patient.
     *
     * @param profile clinical profile of the patient, chosen when the session starts
     * @param seed    seed of the simulator: the same profile and seed give the same trajectory
     * @throws NullPointerException if profile is null
     */
    public MedsimTelemetryProvider(ClinicalProfile profile, long seed) {
        Objects.requireNonNull(profile, PROFILE_REQUIRED_MESSAGE);
        this.simulator = new PatientTelemetrySimulator(profile, seed);
    }

    @Override
    public TelemetrySample next(int deltaSeconds, int intensity, boolean resting) {
        return simulator.step(deltaSeconds, intensity, resting);
    }

    @Override
    public void reset() {
        simulator.reset();
    }
}