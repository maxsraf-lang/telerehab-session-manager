package it.unisa.telerehab.service;

import java.util.ArrayList;
import java.util.List;

import it.unisa.telerehab.model.Exercise;

/**
 * The active catalog filters combined in AND (Composite, US-40..US-43).
 * <p>
 * It is itself an {@link ExerciseFilter}: an exercise is shown only if every active filter shows
 * it, so the catalog view sees one filter whatever the number of active ones. With no active
 * filter every exercise is shown; {@link #clear()} is "Clear all" (US-43).
 */
public final class CompositeFilter implements ExerciseFilter {

    public static final String FILTER_REQUIRED_MESSAGE = "The filter to add or remove is required.";

    private final List<ExerciseFilter> filters = new ArrayList<>();

    /**
     * Adds an active filter.
     *
     * @param filter the filter to add, not null
     * @throws IllegalArgumentException if {@code filter} is null
     */
    public void add(ExerciseFilter filter) {
        requireFilter(filter);
        filters.add(filter);
    }

    /**
     * Removes an active filter; does nothing if the filter is not active.
     *
     * @param filter the filter to remove, not null
     * @throws IllegalArgumentException if {@code filter} is null
     */
    public void remove(ExerciseFilter filter) {
        requireFilter(filter);
        filters.remove(filter);
    }

    /** Removes every active filter, so every exercise is shown again (US-43). */
    public void clear() {
        filters.clear();
    }

    /** @return true if no filter is active */
    public boolean isEmpty() {
        return filters.isEmpty();
    }

    /** @return the active filters, in the order they were added; unmodifiable */
    public List<ExerciseFilter> getFilters() {
        return List.copyOf(filters);
    }

    /** @return true if every active filter shows the exercise (true when none is active) */
    @Override
    public boolean isShown(Exercise exercise) {
        for (ExerciseFilter filter : filters) {
            if (!filter.isShown(exercise)) {
                return false;
            }
        }
        return true;
    }

    private static void requireFilter(ExerciseFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException(FILTER_REQUIRED_MESSAGE);
        }
    }
}