package it.unisa.telerehab.model;

import java.util.List;
import java.util.UUID;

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
}
