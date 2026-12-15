package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Recovery during the rest of the Adaptive mode (A-19, US-33): the telemetry continues at rest,
 * as in Safety-Paused (D-12), so the patient recovers and the monitor shows the values going down.
 */
class ProtocolRunRestTest {

    private static final int SQUAT_SECONDS = 2;
    private static final int LUNGE_SECONDS = 4;
    /** 120 bpm is 92% of the limit of 130: the Adaptive mode rests after the exercise. */
    private static final TelemetrySample HARD = new TelemetrySample(0, 120, 98.0, 1.0, 0);

    private final FakeTelemetryProvider provider = new FakeTelemetryProvider(HARD, HARD);
    private final List<TelemetrySample> samples = new ArrayList<>();

    @Test
    void duringTheRestTheTelemetryContinuesAtRest() {
        ProtocolRun run = startedRun();
        ticks(run, SQUAT_SECONDS);
        int callsBeforeRest = provider.getCalls().size();

        ticks(run, AdaptiveMode.ADAPTIVE_REST_SECONDS);

        List<FakeTelemetryProvider.Call> atRest =
                provider.getCalls().subList(callsBeforeRest, provider.getCalls().size());
        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS, atRest.size());
        assertTrue(atRest.stream().allMatch(FakeTelemetryProvider.Call::resting),
                "during the rest the patient does not work");
        assertTrue(atRest.stream()
                .allMatch(call -> call.intensity() == ProtocolRun.REST_INTENSITY));
    }

    @Test
    void theListenersReceiveTheSamplesOfTheRest() {
        ProtocolRun run = startedRun();
        ticks(run, SQUAT_SECONDS);
        int samplesBeforeRest = samples.size();

        ticks(run, AdaptiveMode.ADAPTIVE_REST_SECONDS);

        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS, samples.size() - samplesBeforeRest);
    }

    @Test
    void afterAStopDuringTheRestNoMoreSamplesAreTaken() {
        ProtocolRun run = startedRun();
        ticks(run, SQUAT_SECONDS + 1);
        run.stop();
        int callsAtStop = provider.getCalls().size();

        ticks(run, AdaptiveMode.ADAPTIVE_REST_SECONDS + LUNGE_SECONDS);

        assertEquals(callsAtStop, provider.getCalls().size());
    }

    private ProtocolRun startedRun() {
        ProtocolRun run = new ProtocolRun(
                List.of(exercise("Squat", SQUAT_SECONDS), exercise("Lunge", LUNGE_SECONDS)),
                ClinicalProfileType.CARDIAC_REHAB, new AdaptiveMode(), profile -> provider);
        run.addListener(new SessionListener() {
            @Override
            public void onSample(TelemetrySample sample) {
                samples.add(sample);
            }
        });
        run.start();
        return run;
    }

    private static void ticks(ProtocolRun run, int count) {
        for (int i = 0; i < count; i++) {
            run.tick();
        }
    }

    private static Exercise exercise(String name, int seconds) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(seconds)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
