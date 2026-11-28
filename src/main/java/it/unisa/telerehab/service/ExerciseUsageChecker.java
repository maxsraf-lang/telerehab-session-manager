package it.unisa.telerehab.service;

import it.unisa.telerehab.model.TherapyProtocol;

import java.util.List;
import java.util.UUID;

/**
 * Tells whether a catalog exercise is used by some protocol (decision D-25).
 * <p>
 * {@link ExerciseCatalog} needs this to block the deletion of a used exercise (US-05, D-02),
 * but must not depend on {@link ProtocolService}, which already uses the catalog: the catalog
 * depends on this abstraction and {@code ProtocolService} implements it (Dependency Inversion),
 * so there is no dependency cycle between the two services.
 */
public interface ExerciseUsageChecker {

    /**
     * @param exerciseId id of a catalog exercise, not null
     * @return the protocols that contain the exercise at least once, each listed once, in creation
     *         order; empty if the exercise is not used
     * @throws IllegalArgumentException if {@code exerciseId} is null
     */
    List<TherapyProtocol> findProtocolsUsing(UUID exerciseId);
}
