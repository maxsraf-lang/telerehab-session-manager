package it.unisa.telerehab.model;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * An element of a {@link TherapyProtocol}.
 * <p>
 * Component of the Composite pattern: the leaf is {@link ExerciseItem}, the composite is
 * {@link TherapyModule} (US-51, Sprint 3). The module was added without modifying
 * {@link TherapyProtocol}, which only talks to this interface (Open/Closed Principle).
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

    /**
     * Returns an independent copy of this item (Prototype pattern, US-53, D-41): the caller gets
     * a new item of the same concrete type without knowing it. A composite copies its children
     * too (deep copy), so the copy never shares an occurrence with the original: each occurrence
     * of an exercise stays a distinct item (D-04).
     *
     * @return a new item with the same content, never this object
     */
    ProtocolItem copy();
}