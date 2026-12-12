package it.unisa.telerehab.command;

/**
 * Says whether the protocols can be changed right now (D-43, C-38).
 * <p>
 * Dependency Inversion: {@link CommandHistory} needs to know whether a session is in progress, but
 * the command package must not depend on the session or on the services (they already depend on
 * it, so the dependency would become a cycle). The history depends on this small interface, owned
 * by the command package, and the service layer implements it ({@code SessionActivity}).
 */
@FunctionalInterface
public interface EditPermission {

    /** Changes are always allowed: the default when there are no sessions (tests, tools). */
    EditPermission ALWAYS = () -> true;

    /** @return {@code true} if a protocol may be changed now */
    boolean canEdit();
}
