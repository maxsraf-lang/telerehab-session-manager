package it.unisa.telerehab.service;

import it.unisa.telerehab.command.EditPermission;
import it.unisa.telerehab.session.SessionListener;
import it.unisa.telerehab.session.SessionStateType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Says whether a session is in progress, so that the Protocols tab can disable Undo and Redo
 * (US-28, D-13, C-17): a protocol must not change while the patient is executing it.
 * <p>
 * Observer, on two levels: it is a {@link SessionListener} registered once on the
 * {@code SessionService} (D-11), and it notifies its own listeners when the answer changes. So the
 * Protocols tab depends only on this small class, not on the session or on the SessionService
 * (low coupling, Interface Segregation).
 * <p>
 * A session is in progress while it is Running, Paused or Safety-Paused: also a paused session can
 * be resumed, so its protocol must stay as it is.
 * <p>
 * It is also the {@link EditPermission} of the undo/redo histories (D-43, C-38): the history
 * refuses every change while a session is in progress, whatever the view does.
 */
public final class SessionActivity implements SessionListener, EditPermission {

    public static final String STATE_REQUIRED_MESSAGE = "Session state is required.";
    public static final String LISTENER_REQUIRED_MESSAGE = "Listener is required.";

    /** The states in which a session is in progress (D-13). */
    static final Set<SessionStateType> IN_PROGRESS = Set.of(
            SessionStateType.RUNNING, SessionStateType.PAUSED, SessionStateType.SAFETY_PAUSED);

    private final List<Runnable> changeListeners = new ArrayList<>();
    private boolean sessionInProgress;

    /** @return {@code true} while a session is Running, Paused or Safety-Paused */
    public boolean isSessionInProgress() {
        return sessionInProgress;
    }

    /** {@inheritDoc} A protocol may change only when no session is in progress (D-43). */
    @Override
    public boolean canEdit() {
        return !sessionInProgress;
    }

    /**
     * @param listener called every time {@link #isSessionInProgress()} changes, not null
     * @throws IllegalArgumentException if {@code listener} is null
     */
    public void addChangeListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException(LISTENER_REQUIRED_MESSAGE);
        }
        changeListeners.add(listener);
    }

    /**
     * Updates the answer from the new state; the listeners are told only when it changes
     * (for example Running to Paused changes nothing).
     *
     * @throws IllegalArgumentException if {@code state} is null
     */
    @Override
    public void onStateChanged(SessionStateType state) {
        if (state == null) {
            throw new IllegalArgumentException(STATE_REQUIRED_MESSAGE);
        }
        boolean inProgress = IN_PROGRESS.contains(state);
        if (inProgress != sessionInProgress) {
            sessionInProgress = inProgress;
            changeListeners.forEach(Runnable::run);
        }
    }
}