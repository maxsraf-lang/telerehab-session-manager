package it.unisa.telerehab.service;

import java.util.List;

import it.unisa.telerehab.model.Exercise;

/**
 * A catalog filter (Strategy, US-40..US-43): decides whether an exercise is shown in the catalog
 * view. Filters act on the view, never on the catalog data (D-16).
 * <p>
 * Each concrete filter ({@link DistrictFilter}, and later the tag and intensity filters) is one
 * strategy; {@link CompositeFilter} combines the active ones, so the catalog view always works
 * with a single {@code ExerciseFilter}. A new filter is a new class: the view does not change.
 */
@FunctionalInterface
public interface ExerciseFilter {

    /**
     * @param exercise an exercise of the catalog, not null
     * @return true if the exercise is shown, false if this filter hides it
     */
    boolean isShown(Exercise exercise);

    /**
     * @param exercises the exercises to filter, for example {@code ExerciseCatalog.getAll()}
     * @return the exercises this filter shows, in the same order; unmodifiable
     */
    default List<Exercise> filter(List<Exercise> exercises) {
        return exercises.stream().filter(this::isShown).toList();
    }
}