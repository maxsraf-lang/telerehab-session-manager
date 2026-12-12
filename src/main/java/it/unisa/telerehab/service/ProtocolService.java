package it.unisa.telerehab.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.command.CommandHistory;
import it.unisa.telerehab.command.EditPermission;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.TherapyProtocol;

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
    public static final String EXERCISES_REQUIRED_MESSAGE =
            "At least one exercise is required to generate a protocol.";
    public static final String LISTENER_REQUIRED_MESSAGE = "Protocol listener is required.";
    public static final String EDIT_PERMISSION_REQUIRED_MESSAGE = "Edit permission is required.";

    private final List<TherapyProtocol> protocols = new ArrayList<>();
    /** One undo/redo history per protocol, keyed by the protocol id (D-13, D-27, C-13). */
    private final Map<UUID, CommandHistory> histories = new HashMap<>();
    /**
     * Observers told when a protocol is created or deleted (B-23): a protocol generated in the
     * Catalog tab must appear at once in the Protocols tab, like the catalog does with
     * {@link CatalogListener}.
     */
    private final List<Runnable> listeners = new ArrayList<>();
    /** Given to every history: no protocol changes while a session is in progress (D-43). */
    private final EditPermission editPermission;

    /** Creates a service whose protocols can always be changed ({@link EditPermission#ALWAYS}). */
    public ProtocolService() {
        this(EditPermission.ALWAYS);
    }

    /**
     * @param editPermission says whether the protocols can be changed now (D-43, C-38), not null
     * @throws IllegalArgumentException if {@code editPermission} is null
     */
    public ProtocolService(EditPermission editPermission) {
        if (editPermission == null) {
            throw new IllegalArgumentException(EDIT_PERMISSION_REQUIRED_MESSAGE);
        }
        this.editPermission = editPermission;
    }

    /**
     * Creates and stores a new empty protocol.
     *
     * @param name          protocol name, not blank and not already used (case-insensitive)
     * @param targetProfile target patient profile, not null
     * @return the created protocol
     * @throws IllegalArgumentException if the name is blank or already used, or the profile is null
     */
    public TherapyProtocol create(String name, ClinicalProfile targetProfile) {
        TherapyProtocol protocol = newValidProtocol(name, targetProfile);
        protocols.add(protocol);
        notifyListeners();
        return protocol;
    }

    /**
     * Creates and stores a protocol that already contains the given exercises (US-44, C-19),
     * used by "Generate protocol" in the catalog.
     * <p>
     * Name and profile follow exactly the rules of {@link #create} (same private method, D-03).
     * The exercises are added in the given order: the caller passes the visible exercises in
     * catalog order (D-16). The same id may appear more than once (D-04). The result is a normal
     * protocol, so it can be edited and its changes undone like any other.
     * <p>
     * Everything is checked before the protocol is stored: if an argument is invalid, no
     * protocol is created.
     *
     * @param name          protocol name, not blank and not already used (case-insensitive)
     * @param targetProfile target patient profile, not null
     * @param exerciseIds   ids of catalog exercises, in order; not null, not empty, no null id
     * @return the created protocol
     * @throws IllegalArgumentException if an argument is invalid; no protocol is stored
     */
    public TherapyProtocol createFromExercises(String name, ClinicalProfile targetProfile,
                                               List<UUID> exerciseIds) {
        if (exerciseIds == null || exerciseIds.isEmpty()) {
            throw new IllegalArgumentException(EXERCISES_REQUIRED_MESSAGE);
        }
        // A loop and not contains(null): immutable lists (List.of) throw on contains(null).
        for (UUID exerciseId : exerciseIds) {
            if (exerciseId == null) {
                throw new IllegalArgumentException(ExerciseItem.EXERCISE_ID_REQUIRED_MESSAGE);
            }
        }
        TherapyProtocol protocol = newValidProtocol(name, targetProfile);
        for (UUID exerciseId : exerciseIds) {
            protocol.addExercise(exerciseId);
        }
        protocols.add(protocol);
        notifyListeners();
        return protocol;
    }

    /**
     * Shared rules of {@link #create} and {@link #createFromExercises}: builds a protocol and
     * checks that its name is not used yet. The protocol is not stored.
     */
    private TherapyProtocol newValidProtocol(String name, ClinicalProfile targetProfile) {
        // Built first: the model validates name and profile and trims the name,
        // so the duplicate check below compares normalised names.
        TherapyProtocol protocol = new TherapyProtocol(name, targetProfile);
        if (existsWithName(protocol.getName())) {
            throw new IllegalArgumentException(DUPLICATE_NAME_MESSAGE + protocol.getName());
        }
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
        // The history of a deleted protocol has nothing left to undo.
        histories.remove(protocolId);
        notifyListeners();
    }

    /**
     * Registers an observer called after every successful create, generate or delete (B-23,
     * Observer pattern, pull model: the listener reads {@link #getAll()} again). Nothing is
     * notified when the operation is refused.
     *
     * @param listener the observer, not null
     * @throws IllegalArgumentException if {@code listener} is null
     */
    public void addListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException(LISTENER_REQUIRED_MESSAGE);
        }
        listeners.add(listener);
    }

    private void notifyListeners() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    /**
     * Returns the undo/redo history of a protocol (US-28, C-13): one history per protocol, so
     * undoing in one protocol never changes another one (D-13).
     * <p>
     * The history is created at the first request and kept here, in the application layer, and
     * not in the view: it is application logic (MVC), it survives a reload of the Protocols tab,
     * and it is removed when the protocol is deleted.
     *
     * @param protocolId id of an existing protocol, not null
     * @return the history of that protocol, always the same object for the same protocol
     * @throws IllegalArgumentException if the id is null or no protocol has this id
     */
    public CommandHistory historyOf(UUID protocolId) {
        if (protocolId == null) {
            throw new IllegalArgumentException(PROTOCOL_ID_REQUIRED_MESSAGE);
        }
        if (protocols.stream().noneMatch(p -> p.getId().equals(protocolId))) {
            throw new IllegalArgumentException(PROTOCOL_NOT_FOUND_MESSAGE + protocolId);
        }
        return histories.computeIfAbsent(protocolId, id -> new CommandHistory(editPermission));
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