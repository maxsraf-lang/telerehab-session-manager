package it.unisa.telerehab.service;

/**
 * Observer of the {@link ExerciseCatalog} (Observer pattern, pull model).
 * <p>
 * The catalog only says that it changed; each listener reads again what it needs. In this way
 * the catalog does not know who is listening (for example the Protocols tab), so the service
 * layer never depends on the user interface.
 */
@FunctionalInterface
public interface CatalogListener {

    /** Called after an exercise has been added, updated or removed successfully. */
    void catalogChanged();
}
