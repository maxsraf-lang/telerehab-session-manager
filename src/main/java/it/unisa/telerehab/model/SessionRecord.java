package it.unisa.telerehab.model;

import java.time.LocalDateTime;

/**
 * One finished session in the session history (US-19, D-17, C-18): what was executed, when it
 * ended and how. Immutable.
 *
 * @param name    name of the exercise (Sprint 2) or of the protocol (Sprint 3), not blank
 * @param endedAt when the session ended, not null
 * @param outcome {@link SessionOutcome#COMPLETED} or {@link SessionOutcome#STOPPED}, not null
 */
public record SessionRecord(String name, LocalDateTime endedAt, SessionOutcome outcome) {

    public static final String NAME_REQUIRED_MESSAGE = "The name of the session is required.";
    public static final String END_REQUIRED_MESSAGE = "The end time of the session is required.";
    public static final String OUTCOME_REQUIRED_MESSAGE = "The outcome of the session is required.";

    /** Checks the values, so an invalid record can never exist. */
    public SessionRecord {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(NAME_REQUIRED_MESSAGE);
        }
        if (endedAt == null) {
            throw new IllegalArgumentException(END_REQUIRED_MESSAGE);
        }
        if (outcome == null) {
            throw new IllegalArgumentException(OUTCOME_REQUIRED_MESSAGE);
        }
    }
}