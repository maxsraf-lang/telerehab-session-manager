package it.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.TherapyProtocol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Application service that owns the therapy protocols (in memory).
 * <p>
 * It enforces the rules that need to know every protocol, such as the uniqueness of the name
 * (decision D-03); the rules of a single protocol stay in {@link TherapyProtocol}.
 * One instance is shared by all the views (composition root in {@code MainApp}).
 */
public class ProtocolService implements ExerciseUsageChecker {

    public static final String DUPLICATE_NAME_MESSAGE = "A protocol with this name already exists: ";
    public static final String PROTOCOL_ID_REQUIRED_MESSAGE = "Protocol id is required.";
    public static final String PROTOCOL_NOT_FOUND_MESSAGE = "No protocol with id ";

    private final List<TherapyProtocol> protocols = new ArrayList<>();

    /**
     * Creates and stores a new empty protocol.
     *
     * @param name          protocol name, not blank and not already used (case-insensitive)
     * @param targetProfile target patient profile, not null
     * @return the created protocol
     * @throws IllegalArgumentException if the name is blank or already used, or the profile is null
     */
    public TherapyProtocol create(String name, ClinicalProfile targetProfile) {
        // Built first: the model validates name and profile and trims the name,
        // so the duplicate check below compares normalised names.
        TherapyProtocol protocol = new TherapyProtocol(name, targetProfile);
        if (existsWithName(protocol.getName())) {
            throw new IllegalArgumentException(DUPLICATE_NAME_MESSAGE + protocol.getName());
        }
        protocols.add(protocol);
        return protocol;
    }

    /**
     * @return a read-only view of all protocols in creation order, empty (never null) when there
     *         are none; changes go through this service, so its rules cannot be bypassed
     */
    public List<TherapyProtocol> getAll() {
        return Collections.unmodifiableList(protocols);
    }

    /**
     * Deletes a protocol (US-08). The catalog exercises are not touched: the protocol only
     * references them (D-05). Not undoable (US-28 does not list it), so nothing is returned.
     *
     * @param protocolId id of the protocol to delete, not null
     * @throws IllegalArgumentException if the id is null or no protocol has this id;
     *                                  in both cases nothing changes
     */
    public void delete(UUID protocolId) {
        if (protocolId == null) {
            throw new IllegalArgumentException(PROTOCOL_ID_REQUIRED_MESSAGE);
        }
        boolean removed = protocols.removeIf(p -> p.getId().equals(protocolId));
        if (!removed) {
            throw new IllegalArgumentException(PROTOCOL_NOT_FOUND_MESSAGE + protocolId);
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * Uses {@link TherapyProtocol#getExerciseIds()}, so exercises inside future Therapy Modules
     * (Composite) are found without changing this method.
     */
    @Override
    public List<TherapyProtocol> findProtocolsUsing(UUID exerciseId) {
        if (exerciseId == null) {
            throw new IllegalArgumentException(ExerciseItem.EXERCISE_ID_REQUIRED_MESSAGE);
        }
        return protocols.stream()
                .filter(p -> p.getExerciseIds().contains(exerciseId))
                .toList();
    }

    private boolean existsWithName(String name) {
        // equalsIgnoreCase compares char by char, independent of the default locale.
        return protocols.stream().anyMatch(p -> p.getName().equalsIgnoreCase(name));
    }
}