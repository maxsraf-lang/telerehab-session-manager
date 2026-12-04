package it.unisa.telerehab.telemetry;

import edu.unisa.medsim.TelemetrySample;

/**
 * Source of the vital signs of a session (Target of the Adapter pattern).
 * The session asks for a new sample at every tick and never knows whether
 * the values come from the simulator or from a test double.
 */
public interface TelemetryProvider {

    /**
     * Advances the telemetry by the given time and returns the new vital signs.
     *
     * @param deltaSeconds seconds to simulate, greater than 0
     * @param intensity    exercise intensity, from 0 to 10
     * @param resting      true when the patient is not working (pause, safety pause, rest);
     *                     the intensity is then ignored
     * @return the sample after the step
     * @throws IllegalArgumentException if deltaSeconds or intensity is out of range
     */
    TelemetrySample next(int deltaSeconds, int intensity, boolean resting);

    /**
     * Restarts the telemetry from the initial state of the patient,
     * so that a new session starts from the baseline values.
     */
    void reset();
}