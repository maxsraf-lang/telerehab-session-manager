package it.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * A therapy protocol: a named, ordered sequence of {@link ProtocolItem}s prescribed for a target
 * patient profile.
 * <p>
 * Unlike {@link Exercise}, a protocol is mutable: it is a container edited many times, and the
 * undo/redo commands of Sprint 2 (US-28) act on the same object. Its identity is the {@code id}.
 * <p>
 * The uniqueness of the name is not checked here, because it requires knowing every protocol:
 * that rule belongs to {@code ProtocolService} (decision D-03).
 */
public final class TherapyProtocol {

    public static final String NAME_REQUIRED_MESSAGE = "Protocol name is required.";
    public static final String PROFILE_REQUIRED_MESSAGE = "Target patient profile is required.";
    public static final String INVALID_POSITION_MESSAGE = "No protocol item at position ";

    private final UUID id;
    private final String name;
    private final ClinicalProfile targetProfile;
    private final List<ProtocolItem> items = new ArrayList<>();

    /**
     * Creates an empty protocol.
     *
     * @param name          protocol name, not blank; leading and trailing spaces are removed
     * @param targetProfile target patient profile, not null
     * @throws IllegalArgumentException if the name is null or blank, or the profile is null
     */
    public TherapyProtocol(String name, ClinicalProfile targetProfile) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(NAME_REQUIRED_MESSAGE);
        }
        if (targetProfile == null) {
            throw new IllegalArgumentException(PROFILE_REQUIRED_MESSAGE);
        }
        this.id = UUID.randomUUID();
        // Trimmed so that "Cardio " and "Cardio" are recognised as the same name (D-03).
        this.name = name.trim();
        this.targetProfile = targetProfile;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ClinicalProfile getTargetProfile() {
        return targetProfile;
    }

    /**
     * @return a read-only view of the items in prescribed order; changes go through the
     *         protocol's own methods, so its rules cannot be bypassed
     */
    public List<ProtocolItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    /**
     * Returns the ids of the catalog exercises in prescribed order (US-09). An exercise added
     * twice appears twice. The ids are resolved to {@link Exercise} objects through the catalog,
     * because the protocol only references exercises (D-05).
     *
     * @return an unmodifiable, ordered list of exercise ids, empty for an empty protocol
     */
    public List<UUID> getExerciseIds() {
        List<UUID> ids = new ArrayList<>();
        for (ProtocolItem item : items) {
            ids.addAll(item.getExerciseIds());
        }
        return Collections.unmodifiableList(ids);
    }

    /**
     * Appends an occurrence of a catalog exercise at the end of the protocol (US-10).
     * The same exercise can be added more than once (D-04).
     *
     * @param exerciseId id of the catalog exercise, not null
     * @throws IllegalArgumentException if {@code exerciseId} is null
     */
    public void addExercise(UUID exerciseId) {
        items.add(new ExerciseItem(exerciseId));
    }

    /**
     * Removes the item at the given position (US-11). Only that occurrence is removed, even if
     * the same exercise appears elsewhere; the catalog is never touched.
     *
     * @param position zero-based position, from 0 to {@code getItems().size() - 1}
     * @return the removed item (kept so that the removal can be undone, US-28)
     * @throws IndexOutOfBoundsException if the position is out of range; the protocol is unchanged
     */
    public ProtocolItem removeItem(int position) {
        if (position < 0 || position >= items.size()) {
            throw new IndexOutOfBoundsException(INVALID_POSITION_MESSAGE + position);
        }
        return items.remove(position);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TherapyProtocol)) {
            return false;
        }
        return id.equals(((TherapyProtocol) o).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return name + " (" + targetProfile.name() + ")";
    }
}