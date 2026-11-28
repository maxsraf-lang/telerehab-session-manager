package it.unisa.telerehab.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One occurrence of a catalog exercise inside a {@link TherapyProtocol} (leaf of the Composite).
 * <p>
 * It stores only the id of the exercise: the protocol references the catalog and never copies
 * the exercise, so an edit in the catalog is visible in every protocol (decision D-05).
 */
public final class ExerciseItem implements ProtocolItem {

    public static final String EXERCISE_ID_REQUIRED_MESSAGE = "Exercise id is required.";

    private final UUID exerciseId;

    /**
     * @param exerciseId id of the catalog exercise, not null
     * @throws IllegalArgumentException if {@code exerciseId} is null
     */
    public ExerciseItem(UUID exerciseId) {
        if (exerciseId == null) {
            throw new IllegalArgumentException(EXERCISE_ID_REQUIRED_MESSAGE);
        }
        this.exerciseId = exerciseId;
    }

    public UUID getExerciseId() {
        return exerciseId;
    }

    @Override
    public List<UUID> getExerciseIds() {
        return List.of(exerciseId);
    }

    // equals/hashCode are intentionally NOT overridden: the same exercise can appear twice in a
    // protocol (D-04) and each occurrence must stay a distinct item, so that removing the selected
    // one (US-11) never removes the other.

    @Override
    public String toString() {
        return "ExerciseItem[" + Objects.toString(exerciseId) + "]";
    }
}