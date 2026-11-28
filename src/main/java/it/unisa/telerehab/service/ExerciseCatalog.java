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

    private final Map<UUID, Exercise> exercises = new LinkedHashMap<>();

    public void add(Exercise exercise) {
        if (exercise == null) {
            throw new IllegalArgumentException("Exercise must not be null.");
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

  

}