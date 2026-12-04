package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.TelemetrySample;

/**
 * A listener can implement only the method it needs (D-11): the others do nothing.
 */
class SessionListenerTest {

    /** Like SessionHistory (C-18) and the Protocols tab (C-17): only state changes matter. */
    private static final class StateOnlyListener implements SessionListener {
        private final List<SessionStateType> received = new ArrayList<>();

        @Override
        public void onStateChanged(SessionStateType state) {
            received.add(state);
        }
    }

    @Test
    void listenerReceivesTheStatesItImplements() {
        StateOnlyListener listener = new StateOnlyListener();

        listener.onStateChanged(SessionStateType.RUNNING);
        listener.onStateChanged(SessionStateType.COMPLETED);

        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.COMPLETED),
                listener.received);
    }

    @Test
    void methodsNotImplementedDoNothing() {
        StateOnlyListener listener = new StateOnlyListener();
        TelemetrySample sample = new TelemetrySample(1, 80.0, 98.0, 1.0, 0);

        assertDoesNotThrow(() -> listener.onSample(sample));
        assertDoesNotThrow(() -> listener.onTimeChanged(1, 59));
        assertEquals(List.of(), listener.received);
    }
}
