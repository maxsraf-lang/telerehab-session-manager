package it.unisa.telerehab.session;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Safety checks of the SafetyMonitor (US-24, US-25, D-12).
 * <p>
 * Heart rate (A-12): a cause only when HR is strictly greater than the max safe heart rate of the
 * current exercise, tested at limit - 1, limit and limit + 1.
 * Pain (A-13): a cause only when the pain score is strictly greater than PAIN_CRITICAL_LIMIT (7),
 * tested at 7 and 8; both limits exceeded in one sample give one call with both causes.
 */
class SafetyMonitorTest {

    private static final int LIMIT = 120;

    /** Records every safety pause request, as the session would receive it. */
    private final List<List<SafetyCause>> pauses = new ArrayList<>();
    private final SafetyPauseHandler handler = pauses::add;

    private Exercise current = exerciseWithMaxSafeHeartRate(LIMIT);
    private final SafetyMonitor monitor = new SafetyMonitor(handler, () -> current);

    // ---------- Heart rate (A-12) ----------

    @Test
    void heartRateOneBelowTheLimitIsSafe() {
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT - 1, 0));

        assertTrue(pauses.isEmpty());
    }

    @Test
    void heartRateAtTheLimitIsSafe() {
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT, 0));

        assertTrue(pauses.isEmpty(), "D-12: the limit itself is safe (strictly greater)");
    }

    @Test
    void heartRateOneAboveTheLimitAsksForASafetyPause() {
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT + 1, 0));

        assertEquals(List.of(List.of(
                new SafetyCause(SafetyCause.Type.HEART_RATE, LIMIT + 1, LIMIT))), pauses);
    }

    @Test
    void aFractionAboveTheLimitIsAlreadyACause() {
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT + 0.1, 0));

        assertEquals(1, pauses.size());
    }

    @Test
    void theLimitIsReadFromTheCurrentExerciseOnEverySample() {
        monitor.onSample(FakeTelemetryProvider.sample(125, 0));
        current = exerciseWithMaxSafeHeartRate(130);
        monitor.onSample(FakeTelemetryProvider.sample(125, 0));

        assertEquals(1, pauses.size(), "125 exceeds 120 but not 130");
    }

    @Test
    void everySampleAboveTheLimitIsReported() {
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT + 5, 0));
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT + 6, 0));

        assertEquals(2, pauses.size(), "the monitor keeps no state; the session state decides");
    }

    // ---------- Pain (A-13) ----------

    @Test
    void painAtTheCriticalLimitIsSafe() {
        monitor.onSample(FakeTelemetryProvider.sample(70, SafetyMonitor.PAIN_CRITICAL_LIMIT));

        assertTrue(pauses.isEmpty(), "D-12: pain 7 is safe (strictly greater)");
    }

    @Test
    void painOneAboveTheCriticalLimitAsksForASafetyPause() {
        monitor.onSample(FakeTelemetryProvider.sample(70, SafetyMonitor.PAIN_CRITICAL_LIMIT + 1));

        assertEquals(List.of(List.of(new SafetyCause(SafetyCause.Type.PAIN,
                SafetyMonitor.PAIN_CRITICAL_LIMIT + 1, SafetyMonitor.PAIN_CRITICAL_LIMIT))), pauses);
    }

    @Test
    void heartRateAndPainTogetherGiveOneCallWithBothCauses() {
        monitor.onSample(FakeTelemetryProvider.sample(LIMIT + 1,
                SafetyMonitor.PAIN_CRITICAL_LIMIT + 1));

        assertEquals(1, pauses.size(), "US-25: one alert, not two");
        assertEquals(List.of(
                new SafetyCause(SafetyCause.Type.HEART_RATE, LIMIT + 1, LIMIT),
                new SafetyCause(SafetyCause.Type.PAIN,
                        SafetyMonitor.PAIN_CRITICAL_LIMIT + 1, SafetyMonitor.PAIN_CRITICAL_LIMIT)),
                pauses.get(0), "heart rate first, then pain");
    }

    // ---------- Constructor ----------

    @Test
    void aNullHandlerIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new SafetyMonitor(null, () -> current));

        assertEquals(SafetyMonitor.HANDLER_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void aNullCurrentExerciseSupplierIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new SafetyMonitor(handler, null));

        assertEquals(SafetyMonitor.CURRENT_EXERCISE_REQUIRED_MESSAGE, e.getMessage());
    }

    private static Exercise exerciseWithMaxSafeHeartRate(int maxSafeHeartRate) {
        return Exercise.builder()
                .name("Treadmill walk").district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(300).intensity(5).maxSafeHeartRate(maxSafeHeartRate).build();
    }
}