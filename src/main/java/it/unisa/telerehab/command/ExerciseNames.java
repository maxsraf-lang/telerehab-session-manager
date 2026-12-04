package it.unisa.telerehab.command;

import java.util.UUID;

/**
 * Gives the name of a catalog exercise from its id, so that a command can describe itself
 * ("removed Heel raises at position 5", C-22) without depending on the catalog.
 * <p>
 * A small interface with one method (Interface Segregation, Dependency Inversion): the view passes
 * a lambda that reads the name from the {@code ExerciseCatalog}; the tests pass a map.
 */
@FunctionalInterface
public interface ExerciseNames {

    /**
     * @param exerciseId id of a catalog exercise
     * @return the name to show; never null
     */
    String nameOf(UUID exerciseId);
}
