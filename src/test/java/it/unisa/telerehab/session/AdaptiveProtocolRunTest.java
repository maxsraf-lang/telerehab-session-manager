package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * The Adaptive mode inside a real protocol run, with a fake telemetry provider (US-33, US-34,
 * D-14): after an exercise with the heart rate close to its limit the run rests 30 s, after high
 * fatigue the next exercise is shorter. {@link ProtocolRun#getPlannedCurrentExercise()} keeps the
 * exercise as written in the protocol, so the monitor can show the reduction (A-21).
 */
class AdaptiveProtocolRunTest {

    private static final int SQUAT_SECONDS = 2;
    private static final int LUNGE_SECONDS = 4;
    private static final int REDUCED_LUNGE_SECONDS = 3; // 4 s - 25%
    private static final int MAX_SAFE_HEART_RATE = 130;
    /** 120 bpm is 92% of 130 and fatigue 7.5 is 94% of 8: both rules apply. */
    private static final TelemetrySample HARD = new TelemetrySample(0, 120, 98.0, 7.5, 0);
    private static final TelemetrySample EASY = new TelemetrySample(0, 70, 98.0, 1.0, 0);

    private final Exercise squat = exercise("Squat", SQUAT_SECONDS);
    private final Exercise lunge = exercise("Lunge", LUNGE_SECONDS);

    @Test
    void afterAHardExerciseTheRunRestsThirtySeconds() {
        ProtocolRun run = adaptiveRun(HARD);

        ticks(run, SQUAT_SECONDS);

        assertEquals(AdaptiveMode.ADAPTIVE_REST_SECONDS, run.getRestSecondsLeft());
        assertEquals(Optional.of(squat), run.getCurrentExercise(),
                "during the rest the current exercise is the one just finished");
    }

    @Test
    void afterTheRestTheNextExerciseIsReducedAndThePlannedOneIsKept() {
        ProtocolRun run = adaptiveRun(HARD);

        ticks(run, SQUAT_SECONDS + AdaptiveMode.ADAPTIVE_REST_SECONDS);

        assertEquals(0, run.getRestSecondsLeft());
        assertEquals(REDUCED_LUNGE_SECONDS,
                run.getCurrentExercise().orElseThrow().getDurationSeconds());
        assertEquals(Optional.of(lunge), run.getPlannedCurrentExercise());
    }

    @Test
    void afterAnEasyExerciseTheNextStartsAtOnceAndUnchanged() {
        ProtocolRun run = adaptiveRun(EASY);

        ticks(run, SQUAT_SECONDS);

        assertEquals(0, run.getRestSecondsLeft());
        assertEquals(Optional.of(lunge), run.getCurrentExercise());
        assertEquals(run.getCurrentExercise(), run.getPlannedCurrentExercise());
    }

    @Test
    void inSequentialModeThePlannedExerciseIsTheExecutedOne() {
        ProtocolRun run = new ProtocolRun(List.of(squat, lunge),
                ClinicalProfileType.CARDIAC_REHAB, new SequentialMode(),
                profile -> new FakeTelemetryProvider(HARD));
        run.start();

        ticks(run, SQUAT_SECONDS);

        assertEquals(Optional.of(lunge), run.getCurrentExercise());
        assertEquals(Optional.of(lunge), run.getPlannedCurrentExercise());
    }

    @Test
    void thePlannedExerciseIsEmptyBeforeStartAndAfterTheEnd() {
        ProtocolRun run = new ProtocolRun(List.of(squat, lunge),
                ClinicalProfileType.CARDIAC_REHAB, new AdaptiveMode(),
                profile -> new FakeTelemetryProvider(EASY));
        assertTrue(run.getPlannedCurrentExercise().isEmpty());

        run.start();
        assertEquals(Optional.of(squat), run.getPlannedCurrentExercise());
        ticks(run, SQUAT_SECONDS + LUNGE_SECONDS);

        assertTrue(run.isFinished());
        assertTrue(run.getPlannedCurrentExercise().isEmpty());
    }

    private ProtocolRun adaptiveRun(TelemetrySample sample) {
        ProtocolRun run = new ProtocolRun(List.of(squat, lunge),
                ClinicalProfileType.CARDIAC_REHAB, new AdaptiveMode(),
                profile -> new FakeTelemetryProvider(sample));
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
                .maxSafeHeartRate(MAX_SAFE_HEART_RATE)
                .build();
    }
}