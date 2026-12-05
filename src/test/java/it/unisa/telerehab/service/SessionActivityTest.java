package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unisa.telerehab.session.SessionStateType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-17 (US-28, D-13): {@link SessionActivity}, which disables Undo and Redo while a
 * session is in progress. One equivalence class per state.
 */
class SessionActivityTest {

    private SessionActivity activity;
    private int notifications;

    @BeforeEach
    void setUp() {
        activity = new SessionActivity();
        notifications = 0;
        activity.addChangeListener(() -> notifications++);
    }

    @Test
    void noSessionAtStart() {
        assertFalse(activity.isSessionInProgress());
    }

    @Test
    void runningPausedAndSafetyPausedAreInProgress() {
        for (SessionStateType state : new SessionStateType[] {SessionStateType.RUNNING,
                SessionStateType.PAUSED, SessionStateType.SAFETY_PAUSED}) {
            SessionActivity fresh = new SessionActivity();
            fresh.onStateChanged(state);
            assertTrue(fresh.isSessionInProgress(), state.name());
        }
    }

    @Test
    void idleCompletedAndStoppedAreNotInProgress() {
        for (SessionStateType state : new SessionStateType[] {
                SessionStateType.IDLE, SessionStateType.COMPLETED, SessionStateType.STOPPED}) {
            activity.onStateChanged(SessionStateType.RUNNING);
            activity.onStateChanged(state);
            assertFalse(activity.isSessionInProgress(), state.name());
        }
    }

    @Test
    void listenersAreToldWhenASessionStartsAndEnds() {
        activity.onStateChanged(SessionStateType.RUNNING);
        assertEquals(1, notifications);

        activity.onStateChanged(SessionStateType.COMPLETED);
        assertEquals(2, notifications);
    }

    @Test
    void changesInsideASessionDoNotNotify() {
        activity.onStateChanged(SessionStateType.RUNNING);

        activity.onStateChanged(SessionStateType.PAUSED);
        activity.onStateChanged(SessionStateType.RUNNING);
        activity.onStateChanged(SessionStateType.SAFETY_PAUSED);

        assertEquals(1, notifications);
        assertTrue(activity.isSessionInProgress());
    }

    @Test
    void stoppedAfterSafetyPauseEndsTheSession() {
        activity.onStateChanged(SessionStateType.RUNNING);
        activity.onStateChanged(SessionStateType.SAFETY_PAUSED);

        activity.onStateChanged(SessionStateType.STOPPED);

        assertFalse(activity.isSessionInProgress());
        assertEquals(2, notifications);
    }

    @Test
    void nullArgumentsAreRejected() {
        assertEquals(SessionActivity.STATE_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> activity.onStateChanged(null)).getMessage());
        assertEquals(SessionActivity.LISTENER_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> activity.addChangeListener(null)).getMessage());
    }
}