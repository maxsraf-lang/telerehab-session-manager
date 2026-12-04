package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SessionStateTypeTest {

    @Test
    void hasTheSixAgreedStatesInOrder() {
        assertArrayEquals(
                new SessionStateType[] {
                    SessionStateType.IDLE,
                    SessionStateType.RUNNING,
                    SessionStateType.PAUSED,
                    SessionStateType.SAFETY_PAUSED,
                    SessionStateType.COMPLETED,
                    SessionStateType.STOPPED
                },
                SessionStateType.values());
    }

    @Test
    void displayNamesAreTheOnesShownInTheMonitor() {
        assertEquals("Idle", SessionStateType.IDLE.getDisplayName());
        assertEquals("Running", SessionStateType.RUNNING.getDisplayName());
        assertEquals("Paused", SessionStateType.PAUSED.getDisplayName());
        assertEquals("Safety-Paused", SessionStateType.SAFETY_PAUSED.getDisplayName());
        assertEquals("Completed", SessionStateType.COMPLETED.getDisplayName());
        assertEquals("Stopped", SessionStateType.STOPPED.getDisplayName());
    }

    @Test
    void toStringReturnsTheDisplayName() {
        for (SessionStateType state : SessionStateType.values()) {
            assertEquals(state.getDisplayName(), state.toString());
        }
    }
}
