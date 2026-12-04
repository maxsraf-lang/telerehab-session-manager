package it.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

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
    public static final String ITEM_REQUIRED_MESSAGE = "Protocol item is required.";
    public static final String CATALOG_REQUIRED_MESSAGE = "Catalog lookup is required.";
    public static final String OVERRIDES_REQUIRED_MESSAGE =
            "Overrides are required (use ParameterOverrides.none()).";
    public static final String NOT_A_SINGLE_EXERCISE_MESSAGE =
            "Only a single exercise can have its own values, not the item at position ";
    public static final String FIRST_ITEM_CANNOT_MOVE_UP_MESSAGE =
            "The first exercise cannot be moved up.";
    public static final String LAST_ITEM_CANNOT_MOVE_DOWN_MESSAGE =
            "The last exercise cannot be moved down.";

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
     * Total time of the protocol when it is executed (C-24, "about 18 min" in the Protocols tab):
     * the sum of the simulated durations of its items. Each item computes its own part
     * (Composite), so a future Therapy Module is counted without changing this method.
     *
     * @param catalog finds a catalog exercise by id (for example {@code ExerciseCatalog::findById})
     * @return the total in seconds, 0 for an empty protocol
     * @throws IllegalArgumentException if {@code catalog} is null
     */
    public int getSimulatedDurationSeconds(Function<UUID, Optional<Exercise>> catalog) {
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        int total = 0;
        for (ProtocolItem item : items) {
            total += item.getSimulatedDurationSeconds(catalog);
        }
        return total;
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
     * Returns the item at the given position (query, no side effects).
     * <p>
     * The undoable removal (US-28) reads the item with this method before removing it, so that
     * {@link #removeItem} can stay a pure command (Command Query Separation, C-12).
     *
     * @param position zero-based position, from 0 to {@code getItems().size() - 1}
     * @return the item at that position
     * @throws IndexOutOfBoundsException if the position is out of range
     */
    public ProtocolItem getItem(int position) {
        requireExistingPosition(position);
        return items.get(position);
    }

    /**
     * Removes the item at the given position (US-11). Only that occurrence is removed, even if
     * the same exercise appears elsewhere; the catalog is never touched.
     * <p>
     * It returns nothing (Command Query Separation, C-12): the item is read first with
     * {@link #getItem}.
     *
     * @param position zero-based position, from 0 to {@code getItems().size() - 1}
     * @throws IndexOutOfBoundsException if the position is out of range; the protocol is unchanged
     */
    public void removeItem(int position) {
        requireExistingPosition(position);
        items.remove(position);
    }

    /**
     * Puts an item back at the given position, shifting the following items (C-12). It is used to
     * undo a removal (US-28): the same item object returns where it was.
     *
     * @param position zero-based position, from 0 to {@code getItems().size()} (the size appends)
     * @param item     the item to insert, not null
     * @throws IllegalArgumentException  if {@code item} is null
     * @throws IndexOutOfBoundsException if the position is out of range; the protocol is unchanged
     */
    public void insertItem(int position, ProtocolItem item) {
        if (item == null) {
            throw new IllegalArgumentException(ITEM_REQUIRED_MESSAGE);
        }
        if (position < 0 || position > items.size()) {
            throw new IndexOutOfBoundsException(INVALID_POSITION_MESSAGE + position);
        }
        items.add(position, item);
    }

    /**
     * Says whether the item at {@code position} can move up (US-30): it must exist and must not be
     * the first one. The view uses it to disable the up arrow, so the rule is written once.
     *
     * @param position zero-based position, any value
     * @return {@code true} if {@link #moveUp} would accept the position
     */
    public boolean canMoveUp(int position) {
        return position > 0 && position < items.size();
    }

    /**
     * Says whether the item at {@code position} can move down (US-31): it must exist and must not
     * be the last one.
     *
     * @param position zero-based position, any value
     * @return {@code true} if {@link #moveDown} would accept the position
     */
    public boolean canMoveDown(int position) {
        return position >= 0 && position < items.size() - 1;
    }

    /**
     * Swaps the item at {@code position} with the previous one (US-30, C-15).
     *
     * @param position zero-based position of the item to move, from 1 to {@code size - 1}
     * @throws IndexOutOfBoundsException if there is no item at the position
     * @throws IllegalArgumentException  if the item is the first one; in both cases the protocol
     *                                   is unchanged
     */
    public void moveUp(int position) {
        requireExistingPosition(position);
        if (!canMoveUp(position)) {
            throw new IllegalArgumentException(FIRST_ITEM_CANNOT_MOVE_UP_MESSAGE);
        }
        Collections.swap(items, position, position - 1);
    }

    /**
     * Swaps the item at {@code position} with the next one (US-31, C-16).
     *
     * @param position zero-based position of the item to move, from 0 to {@code size - 2}
     * @throws IndexOutOfBoundsException if there is no item at the position
     * @throws IllegalArgumentException  if the item is the last one; in both cases the protocol
     *                                   is unchanged
     */
    public void moveDown(int position) {
        requireExistingPosition(position);
        if (!canMoveDown(position)) {
            throw new IllegalArgumentException(LAST_ITEM_CANNOT_MOVE_DOWN_MESSAGE);
        }
        Collections.swap(items, position, position + 1);
    }

    /**
     * Returns the values that this protocol changes for the exercise at {@code position}
     * (US-27, C-26). Query: the protocol is not changed.
     *
     * @param position zero-based position of a single exercise
     * @return its overrides, {@link ParameterOverrides#none()} if it follows the catalog
     * @throws IndexOutOfBoundsException if there is no item at the position
     * @throws IllegalArgumentException  if the item is not a single exercise
     */
    public ParameterOverrides getOverrides(int position) {
        return exerciseItemAt(position).getOverrides();
    }

    /**
     * Changes the values of the exercise at {@code position} only in this protocol (US-27, C-26);
     * the catalog exercise and the other protocols are not touched (D-05). The item is replaced
     * by a new one for the same exercise ({@link ExerciseItem} is immutable).
     *
     * @param position  zero-based position of a single exercise
     * @param overrides the values to use, {@link ParameterOverrides#none()} to follow the catalog
     * @throws IllegalArgumentException  if {@code overrides} is null or the item is not a single
     *                                   exercise
     * @throws IndexOutOfBoundsException if there is no item at the position; in every error case
     *                                   the protocol is unchanged
     */
    public void setOverrides(int position, ParameterOverrides overrides) {
        if (overrides == null) {
            throw new IllegalArgumentException(OVERRIDES_REQUIRED_MESSAGE);
        }
        ExerciseItem current = exerciseItemAt(position);
        items.set(position, current.withOverrides(overrides));
    }

    /** The single exercise at {@code position}: only a leaf of the Composite has overrides. */
    private ExerciseItem exerciseItemAt(int position) {
        requireExistingPosition(position);
        ProtocolItem item = items.get(position);
        if (!(item instanceof ExerciseItem)) {
            throw new IllegalArgumentException(NOT_A_SINGLE_EXERCISE_MESSAGE + position);
        }
        return (ExerciseItem) item;
    }

    /** Shared check of the methods that need an existing item at {@code position}. */
    private void requireExistingPosition(int position) {
        if (position < 0 || position >= items.size()) {
            throw new IndexOutOfBoundsException(INVALID_POSITION_MESSAGE + position);
        }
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