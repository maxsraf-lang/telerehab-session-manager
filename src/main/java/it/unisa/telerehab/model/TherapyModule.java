package it.unisa.telerehab.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * A named group of exercises inside a {@link TherapyProtocol}, for example "Warm-up Routine"
 * (US-51). It is the composite of the Composite pattern: the protocol and the session treat it as
 * one {@link ProtocolItem}, and it answers every question by asking its children.
 * <p>
 * A module contains only single exercises ({@link ExerciseItem}), never other modules (decision
 * D-20, one level of nesting). The rule is enforced by the type of the children, so it cannot be
 * broken at run time. A module has at least {@link #MIN_EXERCISES} exercises: grouping a single
 * exercise would add a level without any meaning.
 * <p>
 * Immutable, like {@link ExerciseItem}: grouping, ungrouping and duplicating create or remove
 * whole modules, so undo (US-28) only has to put the same object back in its position.
 */
public final class TherapyModule implements ProtocolItem {

    /** Smallest number of exercises in a module (US-51). */
    public static final int MIN_EXERCISES = 2;

    public static final String NAME_REQUIRED_MESSAGE = "Module name is required.";
    public static final String EXERCISES_REQUIRED_MESSAGE = "Module exercises are required.";
    public static final String TOO_FEW_EXERCISES_MESSAGE =
            "A module needs at least " + MIN_EXERCISES + " exercises.";
    public static final String EXERCISE_REQUIRED_MESSAGE = "Module exercise is required.";

    private final String name;
    private final List<ExerciseItem> exercises;

    /**
     * Creates a module from the given exercises, in the given order.
     *
     * @param name      module name, not blank; leading and trailing spaces are removed
     * @param exercises at least {@link #MIN_EXERCISES} single exercises, none null
     * @throws IllegalArgumentException if the name is null or blank, the list is null, has fewer
     *                                  than {@link #MIN_EXERCISES} items or contains null
     */
    public TherapyModule(String name, List<ExerciseItem> exercises) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(NAME_REQUIRED_MESSAGE);
        }
        if (exercises == null) {
            throw new IllegalArgumentException(EXERCISES_REQUIRED_MESSAGE);
        }
        if (exercises.size() < MIN_EXERCISES) {
            throw new IllegalArgumentException(TOO_FEW_EXERCISES_MESSAGE);
        }
        // A loop and not contains(null): List.of(...) throws NullPointerException on contains(null).
        for (ExerciseItem exercise : exercises) {
            if (exercise == null) {
                throw new IllegalArgumentException(EXERCISE_REQUIRED_MESSAGE);
            }
        }
        // Trimmed like the protocol name, so "Warm-up " and "Warm-up" are the same name.
        this.name = name.trim();
        // Defensive copy: a later change to the caller's list must not change the module.
        this.exercises = Collections.unmodifiableList(new ArrayList<>(exercises));
    }

    public String getName() {
        return name;
    }

    /** @return the exercises of the module in execution order (read-only) */
    public List<ExerciseItem> getExercises() {
        return exercises;
    }

    /** {@inheritDoc} The exercises of the children, one after the other. */
    @Override
    public List<UUID> getExerciseIds() {
        List<UUID> ids = new ArrayList<>();
        for (ExerciseItem exercise : exercises) {
            ids.addAll(exercise.getExerciseIds());
        }
        return Collections.unmodifiableList(ids);
    }

    /** {@inheritDoc} The sum of the children: each one keeps its own overrides (US-27). */
    @Override
    public int getSimulatedDurationSeconds(Function<UUID, Optional<Exercise>> catalog) {
        int total = 0;
        for (ExerciseItem exercise : exercises) {
            total += exercise.getSimulatedDurationSeconds(catalog);
        }
        return total;
    }

    /** {@inheritDoc} The effective exercises of the children, in order. */
    @Override
    public List<Exercise> getEffectiveExercises(Function<UUID, Optional<Exercise>> catalog) {
        List<Exercise> result = new ArrayList<>();
        for (ExerciseItem exercise : exercises) {
            result.addAll(exercise.getEffectiveExercises(catalog));
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Same name; every exercise is copied too.
     */
    @Override
    public TherapyModule copy() {
        return copyNamed(name);
    }

    /**
     * Returns an independent copy with another name (US-53: "Warm-up (copy)"). The module is
     * immutable, so the name is given here instead of being changed after the copy.
     *
     * @param newName name of the copy, not blank
     * @return a new module with copies of the same exercises, in the same order
     * @throws IllegalArgumentException if {@code newName} is null or blank
     */
    public TherapyModule copyNamed(String newName) {
        List<ExerciseItem> copies = new ArrayList<>();
        for (ExerciseItem exercise : exercises) {
            copies.add(exercise.copy());
        }
        return new TherapyModule(newName, copies);
    }

    // equals/hashCode are intentionally NOT overridden, as in ExerciseItem: two modules with the
    // same name and exercises (for example a duplicate, US-53) are still two distinct items.

    @Override
    public String toString() {
        return "TherapyModule[" + name + ", " + exercises.size() + " exercises]";
    }
}