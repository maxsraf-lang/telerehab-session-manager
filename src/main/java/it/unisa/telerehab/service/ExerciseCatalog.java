package it.unisa.telerehab.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import it.unisa.telerehab.model.Exercise;

/**
 * In-memory catalog of exercises. Keeps insertion order.
 * A single instance is created by MainApp and shared by all controllers.
 */
public class ExerciseCatalog {

    public static final String EXERCISE_REQUIRED_MESSAGE = "Exercise must not be null.";
    public static final String ID_REQUIRED_MESSAGE = "Exercise id must not be null.";
    public static final String EXERCISE_NOT_FOUND_MESSAGE = "No exercise in the catalog with id ";
    public static final String ID_MISMATCH_MESSAGE =
            "The edited exercise must keep the id of the exercise it replaces: ";

    private final Map<UUID, Exercise> exercises = new LinkedHashMap<>();

    public void add(Exercise exercise) {
        if (exercise == null) {
            throw new IllegalArgumentException(EXERCISE_REQUIRED_MESSAGE);
        }
        if (exercises.containsKey(exercise.getId())) {
            throw new IllegalArgumentException(
                    "An exercise with id " + exercise.getId() + " already exists.");
        }
        exercises.put(exercise.getId(), exercise);
    }

    public List<Exercise> getAll() {
        return List.copyOf(exercises.values());
    }

    public Optional<Exercise> findById(UUID id) {
        return Optional.ofNullable(exercises.get(id));
    }

    /**
     * Replaces a catalog exercise with its edited version (US-04).
     * <p>
     * {@link Exercise} is immutable, so an edit is a new object built with
     * {@code existing.toBuilder()...build()}: it keeps the same id, and {@code build()} has
     * already applied the same validation as creation. An invalid edit therefore never reaches
     * this method, and the catalog keeps the old exercise. Protocols store only the id (D-05),
     * so after the update every protocol shows the new values.
     * The exercise keeps its position in the catalog.
     *
     * @param id       id of the exercise to replace, not null
     * @param exercise edited exercise, not null, with the same id
     * @throws IllegalArgumentException if an argument is null, no exercise has this id, or
     *                                  {@code exercise} has a different id; the catalog is unchanged
     */
    public void update(UUID id, Exercise exercise) {
        requireExisting(id);
        if (exercise == null) {
            throw new IllegalArgumentException(EXERCISE_REQUIRED_MESSAGE);
        }
        // A different id would mean "replace exercise A with exercise B", not "edit A".
        if (!id.equals(exercise.getId())) {
            throw new IllegalArgumentException(ID_MISMATCH_MESSAGE + id);
        }
        // put on an existing key keeps the insertion order of LinkedHashMap.
        exercises.put(id, exercise);
    }

    /**
     * Removes an exercise from the catalog (US-05).
     *
     * @param id id of the exercise to remove, not null
     * @return the removed exercise
     * @throws IllegalArgumentException if {@code id} is null or no exercise has this id;
     *                                  the catalog is unchanged
     */
    public Exercise remove(UUID id) {
        requireExisting(id);
        return exercises.remove(id);
    }

    /** Shared check of update and remove: the id must name an exercise of the catalog. */
    private void requireExisting(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException(ID_REQUIRED_MESSAGE);
        }
        if (!exercises.containsKey(id)) {
            throw new IllegalArgumentException(EXERCISE_NOT_FOUND_MESSAGE + id);
        }
    }
}