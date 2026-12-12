package it.unisa.telerehab.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * One occurrence of a catalog exercise inside a {@link TherapyProtocol} (leaf of the Composite).
 * <p>
 * It stores the id of the exercise: the protocol references the catalog and never copies the
 * exercise, so an edit in the catalog is visible in every protocol (decision D-05). It may also
 * store {@link ParameterOverrides}, the values that only this protocol changes (US-27, C-25).
 * <p>
 * Immutable: {@link #withOverrides} returns a new item for the same exercise.
 */
public final class ExerciseItem implements ProtocolItem {

    public static final String EXERCISE_ID_REQUIRED_MESSAGE = "Exercise id is required.";
    public static final String OVERRIDES_REQUIRED_MESSAGE =
            "Overrides are required (use ParameterOverrides.none()).";
    public static final String CATALOG_EXERCISE_REQUIRED_MESSAGE = "Catalog exercise is required.";
    public static final String WRONG_EXERCISE_MESSAGE =
            "The catalog exercise does not match this protocol item: ";

    private final UUID exerciseId;
    private final ParameterOverrides overrides;

    /**
     * Creates an item that follows the catalog in every value.
     *
     * @param exerciseId id of the catalog exercise, not null
     * @throws IllegalArgumentException if {@code exerciseId} is null
     */
    public ExerciseItem(UUID exerciseId) {
        this(exerciseId, ParameterOverrides.none());
    }

    /**
     * @param exerciseId id of the catalog exercise, not null
     * @param overrides  values changed only in this protocol, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public ExerciseItem(UUID exerciseId, ParameterOverrides overrides) {
        if (exerciseId == null) {
            throw new IllegalArgumentException(EXERCISE_ID_REQUIRED_MESSAGE);
        }
        if (overrides == null) {
            throw new IllegalArgumentException(OVERRIDES_REQUIRED_MESSAGE);
        }
        this.exerciseId = exerciseId;
        this.overrides = overrides;
    }

    public UUID getExerciseId() {
        return exerciseId;
    }

    public ParameterOverrides getOverrides() {
        return overrides;
    }

    /**
     * @param newOverrides the values to use in this protocol, not null
     * @return a new item for the same exercise with the given overrides; this item is unchanged
     * @throws IllegalArgumentException if {@code newOverrides} is null
     */
    public ExerciseItem withOverrides(ParameterOverrides newOverrides) {
        return new ExerciseItem(exerciseId, newOverrides);
    }

    /**
     * Returns the exercise to show and to execute (D-05): the catalog exercise with the values
     * changed by this protocol.
     * <p>
     * It uses the Builder of {@link Exercise} ({@code toBuilder()} then {@code build()}), so the
     * result passes the same validation as a new exercise and keeps the catalog id. An override of
     * a kind that the exercise does not use (a duration on a repetition-based exercise, or the
     * opposite) is ignored. The result is a read-only view: it is never added to the catalog.
     *
     * @param catalogExercise the catalog exercise with the id of this item, not null
     * @return the effective exercise; the catalog exercise itself if there are no overrides
     * @throws IllegalArgumentException if the exercise is null or has another id
     */
    public Exercise resolve(Exercise catalogExercise) {
        if (catalogExercise == null) {
            throw new IllegalArgumentException(CATALOG_EXERCISE_REQUIRED_MESSAGE);
        }
        if (!exerciseId.equals(catalogExercise.getId())) {
            throw new IllegalArgumentException(WRONG_EXERCISE_MESSAGE + catalogExercise.getId());
        }
        if (overrides.isNone()) {
            return catalogExercise;
        }
        Exercise.Builder builder = catalogExercise.toBuilder();
        if (catalogExercise.getDurationSeconds() != null) {
            overrides.getDurationSeconds().ifPresent(builder::durationSeconds);
        } else {
            overrides.getTargetRepetitions().ifPresent(builder::targetRepetitions);
        }
        overrides.getIntensity().ifPresent(builder::intensity);
        return builder.build();
    }

    @Override
    public List<UUID> getExerciseIds() {
        return List.of(exerciseId);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Uses the effective exercise ({@link #resolve}), so a duration or a number of repetitions
     * changed in this protocol (US-27) is counted, and {@link Exercise#getSimulatedDurationSeconds}
     * keeps the rule "repetitions x 3 s" in one place (D-06).
     */
    @Override
    public int getSimulatedDurationSeconds(Function<UUID, Optional<Exercise>> catalog) {
        return getEffectiveExercises(catalog).stream()
                .mapToInt(Exercise::getSimulatedDurationSeconds)
                .sum();
    }

    /** {@inheritDoc} A leaf has at most one exercise: its own, resolved with the overrides. */
    @Override
    public List<Exercise> getEffectiveExercises(Function<UUID, Optional<Exercise>> catalog) {
        return catalog.apply(exerciseId).map(this::resolve).map(List::of).orElse(List.of());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The overrides are shared and not copied: {@link ParameterOverrides} is immutable.
     */
    @Override
    public ExerciseItem copy() {
        return new ExerciseItem(exerciseId, overrides);
    }

    // equals/hashCode are intentionally NOT overridden: the same exercise can appear twice in a
    // protocol (D-04) and each occurrence must stay a distinct item, so that removing the selected
    // one (US-11) never removes the other.

    @Override
    public String toString() {
        return "ExerciseItem[" + Objects.toString(exerciseId) + ", " + overrides + "]";
    }
}