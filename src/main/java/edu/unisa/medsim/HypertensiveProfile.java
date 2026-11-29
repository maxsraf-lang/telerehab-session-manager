package edu.unisa.medsim;

/**
 * HYPERTENSIVE patient profile (US-13).
 *
 * <p>Models a patient with arterial hypertension: higher resting heart rate, a steeper heart-rate
 * rise under load than a trained subject, slower vagal recovery at rest and earlier fatigue.
 * SpO2 is close to normal, because hypertension does not primarily affect gas exchange.</p>
 *
 * <p><b>The parameter values are proposed by the team for simulation purposes and are not
 * clinically validated.</b> They were chosen to sit between the ATHLETIC and CARDIAC_REHAB
 * profiles of the provided simulator.</p>
 *
 * <p>This class is added without modifying {@link PatientTelemetrySimulator}: it is the proof
 * that the simulator is open for extension and closed for modification.</p>
 */
public final class HypertensiveProfile implements ClinicalProfile {

    /** Identifier shown in the UI and used by {@link ClinicalProfileRegistry}. */
    public static final String NAME = "HYPERTENSIVE";

    private static final double DEFAULT_BASELINE_HR = 80.0;
    private static final double DEFAULT_BASELINE_SPO2 = 97.5;
    private static final double HR_GAIN_PER_INTENSITY = 10.5;
    private static final double HR_ADAPTATION_RATE_EXERCISE = 0.10;
    private static final double HR_ADAPTATION_RATE_RESTING = 0.04;
    private static final double SPO2_DROP_PER_INTENSITY = 0.12;
    private static final double SPO2_ADAPTATION_RATE = 0.10;
    private static final double FATIGUE_RATE_PER_INTENSITY = 0.014;
    private static final double RESTING_FATIGUE_RATE = -0.035;
    private static final double NOISE_AMPLITUDE = 0.6;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public double getDefaultBaselineHr() {
        return DEFAULT_BASELINE_HR;
    }

    @Override
    public double getDefaultBaselineSpo2() {
        return DEFAULT_BASELINE_SPO2;
    }

    @Override
    public double getHrGainPerIntensity() {
        return HR_GAIN_PER_INTENSITY;
    }

    @Override
    public double getHrAdaptationRate(boolean resting) {
        return resting ? HR_ADAPTATION_RATE_RESTING : HR_ADAPTATION_RATE_EXERCISE;
    }

    @Override
    public double getSpo2DropPerIntensity() {
        return SPO2_DROP_PER_INTENSITY;
    }

    @Override
    public double getSpo2AdaptationRate(boolean resting) {
        return SPO2_ADAPTATION_RATE;
    }

    @Override
    public double getFatigueRatePerIntensity() {
        return FATIGUE_RATE_PER_INTENSITY;
    }

    @Override
    public double getRestingFatigueRate() {
        return RESTING_FATIGUE_RATE;
    }

    @Override
    public double getNoiseAmplitude() {
        return NOISE_AMPLITUDE;
    }

    @Override
    public String toString() {
        return NAME;
    }
}