package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unisa.telerehab.model.SessionOutcome;
import it.unisa.telerehab.model.SessionRecord;
import it.unisa.telerehab.session.SessionStateType;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for C-18 (US-19, D-09, D-17): {@link SessionHistory} as an observer of the session. */
class SessionHistoryTest {

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    /** 4 Dec 2026, 18:30 in Rome. */
    private static final Clock FIXED = Clock.fixed(Instant.parse("2026-12-04T17:30:00Z"), ROME);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 4, 18, 30);

    private String currentName;
    private SessionHistory history;

    @BeforeEach
    void setUp() {
        currentName = "Wall squat";
        history = new SessionHistory(() -> currentName, FIXED);
    }

    @Test
    void newHistoryIsEmpty() {
        assertTrue(history.getRecords().isEmpty());
    }

    @Test
    void completedSessionIsRecordedAsCompleted() {
        history.onStateChanged(SessionStateType.COMPLETED);

        assertEquals(List.of(new SessionRecord("Wall squat", END, SessionOutcome.COMPLETED)),
                history.getRecords());
    }

    @Test
    void stoppedSessionIsRecordedAsStoppedNotCompleted() {
        history.onStateChanged(SessionStateType.STOPPED);

        assertEquals(SessionOutcome.STOPPED, history.getRecords().get(0).outcome());
    }

    @Test
    void statesBeforeTheEndAreNotRecorded() {
        for (SessionStateType state : new SessionStateType[] {SessionStateType.IDLE,
                SessionStateType.RUNNING, SessionStateType.PAUSED,
                SessionStateType.SAFETY_PAUSED}) {
            history.onStateChanged(state);
        }

        assertTrue(history.getRecords().isEmpty());
    }

    @Test
    void severalSessionsAreKeptOldestFirst() {
        history.onStateChanged(SessionStateType.RUNNING);
        history.onStateChanged(SessionStateType.COMPLETED);
        currentName = "Heel raises";
        history.onStateChanged(SessionStateType.RUNNING);
        history.onStateChanged(SessionStateType.STOPPED);

        List<SessionRecord> records = history.getRecords();

        assertEquals(2, records.size());
        assertEquals("Wall squat", records.get(0).name());
        assertEquals(SessionOutcome.COMPLETED, records.get(0).outcome());
        assertEquals("Heel raises", records.get(1).name());
        assertEquals(SessionOutcome.STOPPED, records.get(1).outcome());
    }

    @Test
    void returnedListCannotBeModified() {
        history.onStateChanged(SessionStateType.COMPLETED);
        List<SessionRecord> records = history.getRecords();

        assertThrows(UnsupportedOperationException.class, () -> records.clear());
        assertEquals(1, history.getRecords().size());
    }

    @Test
    void nullArgumentsAreRejected() {
        assertEquals(SessionHistory.NAME_SOURCE_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new SessionHistory(null, FIXED)).getMessage());
        assertEquals(SessionHistory.CLOCK_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new SessionHistory(() -> "x", null)).getMessage());
    }
}