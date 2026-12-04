package it.unisa.telerehab.model;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * An element of a {@link TherapyProtocol}.
 * <p>
 * Component of the Composite pattern. In Sprint 1 the only implementation is the leaf
 * {@link ExerciseItem}; the composite {@code TherapyModule} (Epic 4, US-51) will be added
 * without modifying {@link TherapyProtocol} (Open/Closed Principle).
 */
public interface ProtocolItem {

    /**
     * Returns the ids of the catalog exercises contained in this item, in execution order.
     * A leaf returns its single exercise, a composite the exercises of its children, so callers
     * never need to know the concrete type of the item.
     *
     * @return an unmodifiable, ordered list of exercise ids, never empty
     */
    List<UUID> getExerciseIds();

    /**
     * Returns how long this item lasts when it is executed (C-24): a leaf the simulated duration
     * of its effective exercise, a composite the sum of its children.
     *
     * @param catalog finds a catalog exercise by id (for example {@code ExerciseCatalog::findById})
     * @return the simulated duration in seconds, 0 if the exercise is not in the catalog
     */
    int getSimulatedDurationSeconds(Function<UUID, Optional<Exercise>> catalog);

    /**
     * Returns the exercises to show and to execute (US-27, C-27): the catalog exercises with the
     * values changed in this protocol, in execution order.
     *
     * @param catalog finds a catalog exercise by id (for example {@code ExerciseCatalog::findById})
     * @return the effective exercises; an exercise missing from the catalog is left out
     */
    List<Exercise> getEffectiveExercises(Function<UUID, Optional<Exercise>> catalog);
}