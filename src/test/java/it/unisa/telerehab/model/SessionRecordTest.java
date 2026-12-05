package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Tests for C-18 (US-19): validation of {@link SessionRecord}, names of {@link SessionOutcome}. */
class SessionRecordTest {

    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 4, 18, 30);

    private void assertRejected(String message, String name, LocalDateTime end,
                                SessionOutcome outcome) {
        assertEquals(message, assertThrows(IllegalArgumentException.class,
                () -> new SessionRecord(name, end, outcome)).getMessage());
    }

    @Test
    void validRecordKeepsItsValues() {
        SessionRecord record = new SessionRecord("Wall squat", END, SessionOutcome.COMPLETED);

        assertEquals("Wall squat", record.name());
        assertEquals(END, record.endedAt());
        assertEquals(SessionOutcome.COMPLETED, record.outcome());
    }

    @Test
    void blankOrNullNameIsRejected() {
        assertRejected(SessionRecord.NAME_REQUIRED_MESSAGE, "  ", END, SessionOutcome.STOPPED);
        assertRejected(SessionRecord.NAME_REQUIRED_MESSAGE, null, END, SessionOutcome.STOPPED);
    }

    @Test
    void missingEndOrOutcomeIsRejected() {
        assertRejected(SessionRecord.END_REQUIRED_MESSAGE, "Plank", null, SessionOutcome.STOPPED);
        assertRejected(SessionRecord.OUTCOME_REQUIRED_MESSAGE, "Plank", END, null);
    }

    @Test
    void outcomesAreShownAsInTheUserStories() {
        assertEquals("Completed", SessionOutcome.COMPLETED.toString());
        assertEquals("Stopped", SessionOutcome.STOPPED.toString());
    }
}