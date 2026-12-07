package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for D-15 (US-15): elapsed and remaining time of the current exercise, read from the
 * session and notified to the listeners with {@code onTimeChanged} when the clock moves.
 */
class ExerciseSessionTimeTest {

    private static final int DURATION_SECONDS = 3;

    private ExerciseSession session;
    /** What the listener receives, in order: "time elapsed remaining" or the state name. */
    private final List<String> events = new ArrayList<>();

    @BeforeEach
    void setUp() {
        FakeTelemetryProvider provider = new FakeTelemetryProvider();
        session = new ExerciseSession(profile -> provider);
        session.addListener(new SessionListener() {
            @Override
            public void onTimeChanged(int elapsedSeconds, int remainingSeconds) {
                events.add("time " + elapsedSeconds + " " + remainingSeconds);
            }

            @Override
            public void onStateChanged(SessionStateType state) {
                events.add(state.getDisplayName());
            }
        });
    }

    @Test
    void beforeStartTheTimeIsZero() {
        assertEquals(0, session.getElapsedSeconds());
        assertEquals(0, session.getRemainingSeconds());
    }

    @Test
    void afterStartNothingIsElapsedAndTheWholeDurationRemains() {
        start();

        assertEquals(0, session.getElapsedSeconds());
        assertEquals(DURATION_SECONDS, session.getRemainingSeconds());
    }

    @Test
    void eachTickMovesTheClockByOneTick() {
        start();

        session.tick();
        assertEquals(1, session.getElapsedSeconds());
        assertEquals(2, session.getRemainingSeconds());

        session.tick();
        assertEquals(2, session.getElapsedSeconds());
        assertEquals(1, session.getRemainingSeconds());
    }

    @Test
    void listenersReceiveTheTimeAtEveryTickAndZeroRemainingBeforeCompleted() {
        start();

        for (int i = 0; i < DURATION_SECONDS; i++) {
            session.tick();
        }

        assertEquals(List.of("Running", "time 1 2", "time 2 1", "time 3 0", "Completed"), events);
    }

    @Test
    void pausedSessionKeepsItsTime() {
        start();
        session.tick();
        session.pause();

        session.tick();
        session.tick();

        assertEquals(1, session.getElapsedSeconds());
        assertEquals(2, session.getRemainingSeconds());
        assertEquals(List.of("Running", "time 1 2", "Paused"), events);
    }

    private void start() {
        session.start(exercise(), ClinicalProfileType.CARDIAC_REHAB);
    }

    private static Exercise exercise() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(DURATION_SECONDS)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
