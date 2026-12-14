package it.unisa.telerehab.session;

import java.util.List;

/**
 * Receives the request to enter Safety-Paused from the {@code SafetyMonitor} (US-24, D-12).
 * <p>
 * Given by the {@code SessionService} as {@code session::safetyPause} (D-12, D-31): the monitor
 * depends on this small interface, not on the whole session class (Dependency Inversion), so it
 * can be tested with a lambda, and the request of the session does not need to be public.
 * Only the Running state accepts the request; in any other state the session ignores it, so a
 * new cause while Safety-Paused does not open a second alert.
 */
@FunctionalInterface
public interface SafetyPauseHandler {

    /**
     * Asks the session to enter Safety-Paused because of the given causes.
     *
     * @param causes every exceeded limit of the last sample, never null nor empty
     */
    void safetyPause(List<SafetyCause> causes);
}