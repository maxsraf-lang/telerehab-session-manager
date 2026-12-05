package it.unisa.telerehab.service;

import it.unisa.telerehab.model.SessionOutcome;
import it.unisa.telerehab.model.SessionRecord;
import it.unisa.telerehab.session.SessionListener;
import it.unisa.telerehab.session.SessionStateType;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * In-memory history of the finished sessions (US-19, D-17, C-18).
 * <p>
 * Observer: it is a {@link SessionListener}, registered once on the {@code SessionService}, which
 * attaches it to every new session (D-11). When a session reaches Completed or Stopped it adds a
 * {@link SessionRecord}. The session does not know that a history exists (low coupling).
 * <p>
 * {@code onStateChanged} gives only the state, so the name of what was executed is read when the
 * session ends (pull model, as {@code CatalogListener}) from a small supplier given by
 * {@code MainApp}. The clock is given too, so the tests use a fixed time.
 */
public final class SessionHistory implements SessionListener {

    public static final String NAME_SOURCE_REQUIRED_MESSAGE =
            "The source of the session name is required.";
    public static final String CLOCK_REQUIRED_MESSAGE = "Clock is required.";

    private final Supplier<String> currentSessionName;
    private final Clock clock;
    private final List<SessionRecord> records = new ArrayList<>();

    /**
     * @param currentSessionName gives the name of the exercise of the session that is ending,
     *                           not null
     * @param clock              gives the end time, not null ({@code Clock.systemDefaultZone()}
     *                           in the application)
     * @throws IllegalArgumentException if an argument is null
     */
    public SessionHistory(Supplier<String> currentSessionName, Clock clock) {
        if (currentSessionName == null) {
            throw new IllegalArgumentException(NAME_SOURCE_REQUIRED_MESSAGE);
        }
        if (clock == null) {
            throw new IllegalArgumentException(CLOCK_REQUIRED_MESSAGE);
        }
        this.currentSessionName = currentSessionName;
        this.clock = clock;
    }

    /**
     * Records the session when it ends: Completed (end of the exercise) or Stopped (US-19,
     * "recorded as 'Stopped' (not 'Completed')"). Every other state is ignored.
     */
    @Override
    public void onStateChanged(SessionStateType state) {
        if (state == SessionStateType.COMPLETED) {
            record(SessionOutcome.COMPLETED);
        } else if (state == SessionStateType.STOPPED) {
            record(SessionOutcome.STOPPED);
        }
    }

    /** @return the finished sessions, oldest first; unmodifiable */
    public List<SessionRecord> getRecords() {
        return Collections.unmodifiableList(new ArrayList<>(records));
    }

    private void record(SessionOutcome outcome) {
        records.add(new SessionRecord(currentSessionName.get(), LocalDateTime.now(clock), outcome));
    }
}
