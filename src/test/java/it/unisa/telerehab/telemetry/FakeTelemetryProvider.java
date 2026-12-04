package it.unisa.telerehab.telemetry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import edu.unisa.medsim.TelemetrySample;

/**
 * Test double of TelemetryProvider: returns the samples chosen by the test, in order,
 * and records how it was called. When the scripted samples are over, it repeats the last one.
 */
public final class FakeTelemetryProvider implements TelemetryProvider {

    /** One call to next(), recorded so that a test can check what the session asked. */
    public record Call(int deltaSeconds, int intensity, boolean resting) { }

    private static final TelemetrySample DEFAULT_SAMPLE = sample(70.0, 0);

    private final Deque<TelemetrySample> scripted;
    private final List<Call> calls = new ArrayList<>();
    private TelemetrySample last = DEFAULT_SAMPLE;
    private int resetCount;

    public FakeTelemetryProvider(TelemetrySample... samples) {
        this.scripted = new ArrayDeque<>(Arrays.asList(samples));
    }

    /** Sample with the given heart rate and pain, and normal values for the rest. */
    public static TelemetrySample sample(double heartRateBpm, int painScore) {
        return new TelemetrySample(0, heartRateBpm, 98.0, 0.0, painScore);
    }

    @Override
    public TelemetrySample next(int deltaSeconds, int intensity, boolean resting) {
        calls.add(new Call(deltaSeconds, intensity, resting));
        if (!scripted.isEmpty()) {
            last = scripted.poll();
        }
        return last;
    }

    @Override
    public void reset() {
        resetCount++;
    }

    public List<Call> getCalls() {
        return List.copyOf(calls);
    }

    public int getResetCount() {
        return resetCount;
    }
}