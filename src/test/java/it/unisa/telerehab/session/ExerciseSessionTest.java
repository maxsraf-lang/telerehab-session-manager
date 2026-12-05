package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests of {@link ExerciseSession} (D-12, US-14) with {@link FakeTelemetryProvider}: no simulator,
 * no JavaFX, no waiting (the tests call {@code tick()} directly).
 */
class ExerciseSessionTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;
    private static final int INTENSITY = 5;

    /** Records every notification, in order, as a short text. */
    private static final class RecordingListener implements SessionListener {
        private final List<String> events = new ArrayList<>();
        private final List<TelemetrySample> samples = new ArrayList<>();

        @Override
        public void onSample(TelemetrySample sample) {
            samples.add(sample);
            events.add("sample");
        }

        @Override
        public void onStateChanged(SessionStateType state) {
            events.add(state.name());
        }
    }

    private FakeTelemetryProvider provider;
    private final List<ClinicalProfile> profilesAsked = new ArrayList<>();
    private ExerciseSession session;
    private RecordingListener listener;

    @BeforeEach
    void setUp() {
        provider = new FakeTelemetryProvider();
        session = new ExerciseSession(profile -> {
            profilesAsked.add(profile);
            return provider;
        });
        listener = new RecordingListener();
        session.addListener(listener);
    }

    @Test
    void newSessionIsIdleWithoutExercise() {
        assertEquals(SessionStateType.IDLE, session.getState());
        assertNull(session.getCurrentExercise());
    }

    @Test
    void startGoesToRunningAndNotifiesTheListeners() {
        session.start(withDuration(10), PROFILE);

        assertEquals(SessionStateType.RUNNING, session.getState());
        assertEquals(List.of("RUNNING"), listener.events);
    }

    @Test
    void startKeepsTheExerciseAndAsksAProviderForTheChosenProfile() {
        Exercise exercise = withDuration(10);

        session.start(exercise, PROFILE);

        assertSame(exercise, session.getCurrentExercise());
        assertEquals(List.of(PROFILE), profilesAsked);
    }

    @Test
    void tickAsksOneTickOfTelemetryWithTheExerciseIntensity() {
        session.start(withDuration(10), PROFILE);

        session.tick();

        assertEquals(List.of(new FakeTelemetryProvider.Call(
                ExerciseSession.TICK_SECONDS, INTENSITY, false)), provider.getCalls());
    }

    @Test
    void tickNotifiesTheSampleOfTheProvider() {
        TelemetrySample sample = FakeTelemetryProvider.sample(95.0, 2);
        provider = new FakeTelemetryProvider(sample);
        session.start(withDuration(10), PROFILE);

        session.tick();

        assertEquals(List.of(sample), listener.samples);
    }

    @Test
    void durationExerciseCompletesExactlyAtItsDuration() {
        session.start(withDuration(3), PROFILE);

        session.tick();
        session.tick();
        assertEquals(SessionStateType.RUNNING, session.getState());

        session.tick();
        assertEquals(SessionStateType.COMPLETED, session.getState());
        assertEquals(List.of("RUNNING", "sample", "sample", "sample", "COMPLETED"),
                listener.events);
    }

    @Test
    void repetitionExerciseLastsRepetitionsTimesSecondsPerRepetition() {
        session.start(withRepetitions(2), PROFILE);
        int ticks = 2 * Exercise.SECONDS_PER_REPETITION / ExerciseSession.TICK_SECONDS;

        for (int i = 1; i < ticks; i++) {
            session.tick();
        }
        assertEquals(SessionStateType.RUNNING, session.getState());

        session.tick();
        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    @Test
    void shortestExerciseCompletesAtTheFirstTick() {
        session.start(withDuration(1), PROFILE);

        session.tick();

        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    @Test
    void tickBeforeStartIsIgnored() {
        session.tick();

        assertEquals(SessionStateType.IDLE, session.getState());
        assertEquals(List.of(), provider.getCalls());
        assertEquals(List.of(), listener.events);
    }

    @Test
    void tickAfterCompletedIsIgnored() {
        session.start(withDuration(1), PROFILE);
        session.tick();

        session.tick();

        assertEquals(SessionStateType.COMPLETED, session.getState());
        assertEquals(1, provider.getCalls().size());
        assertEquals(List.of("RUNNING", "sample", "COMPLETED"), listener.events);
    }

    @Test
    void secondStartIsRejectedAndTheSessionIsUnchanged() {
        Exercise first = withDuration(10);
        session.start(first, PROFILE);

        assertThrows(IllegalStateException.class,
                () -> session.start(withDuration(20), ClinicalProfileType.ATHLETIC));

        assertSame(first, session.getCurrentExercise());
        assertEquals(SessionStateType.RUNNING, session.getState());
        assertEquals(List.of(PROFILE), profilesAsked);
    }

    @Test
    void everyListenerIsNotified() {
        RecordingListener second = new RecordingListener();
        session.addListener(second);

        session.start(withDuration(1), PROFILE);
        session.tick();

        assertEquals(listener.events, second.events);
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> new ExerciseSession(null));
        assertThrows(NullPointerException.class, () -> session.addListener(null));
        assertThrows(NullPointerException.class, () -> session.start(null, PROFILE));
        assertThrows(NullPointerException.class, () -> session.start(withDuration(10), null));
        assertEquals(SessionStateType.IDLE, session.getState());
    }

    private static Exercise withDuration(int seconds) {
        return base().durationSeconds(seconds).build();
    }

    private static Exercise withRepetitions(int repetitions) {
        return base().targetRepetitions(repetitions).build();
    }

    private static Exercise.Builder base() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .intensity(INTENSITY)
                .maxSafeHeartRate(130);
    }
}
