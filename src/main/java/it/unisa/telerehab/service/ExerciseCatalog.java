package it.unisa.telerehab.service;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * In-memory catalog of exercises. Keeps insertion order.
 * A single instance is created by MainApp and shared by all controllers.
 * <p>
 * To block the deletion of an exercise used in a protocol (D-02) the catalog asks an
 * {@link ExerciseUsageChecker}, implemented by {@code ProtocolService}: the catalog never depends
 * on {@code ProtocolService} directly, so there is no dependency cycle (D-25).
 */
public class ExerciseCatalog {

    public static final String EXERCISE_REQUIRED_MESSAGE = "Exercise must not be null.";
    public static final String DUPLICATE_ID_MESSAGE = "An exercise with this id already exists: ";
    public static final String ID_REQUIRED_MESSAGE = "Exercise id must not be null.";
    public static final String EXERCISE_NOT_FOUND_MESSAGE = "No exercise in the catalog with id ";
    public static final String USAGE_CHECKER_REQUIRED_MESSAGE = "Exercise usage checker is required.";
    public static final String LISTENER_REQUIRED_MESSAGE = "Catalog listener is required.";
    public static final String TAG_ALREADY_PRESENT_MESSAGE = "The exercise already has the tag ";
    public static final String TAG_NOT_PRESENT_MESSAGE = "The exercise does not have the tag ";
    public static final String ID_MISMATCH_MESSAGE =
            "The edited exercise must keep the id of the exercise it replaces: ";

    /** Used by a catalog that is not linked to any protocol, for example in unit tests. */
    private static final ExerciseUsageChecker NO_PROTOCOLS = exerciseId -> List.of();

    private final Map<UUID, Exercise> exercises = new LinkedHashMap<>();
    private final ExerciseUsageChecker usageChecker;
    private final List<CatalogListener> listeners = new ArrayList<>();

    /**
     * Creates a catalog not linked to any protocol: every exercise can be removed.
     * The application uses {@link #ExerciseCatalog(ExerciseUsageChecker)}.
     */
    public ExerciseCatalog() {
        this(NO_PROTOCOLS);
    }

    /**
     * @param usageChecker tells which protocols use an exercise, not null
     * @throws IllegalArgumentException if {@code usageChecker} is null
     */
    public ExerciseCatalog(ExerciseUsageChecker usageChecker) {
        if (usageChecker == null) {
            throw new IllegalArgumentException(USAGE_CHECKER_REQUIRED_MESSAGE);
        }
        this.usageChecker = usageChecker;
    }
    /**
     * Adds a new exercise at the end of the catalog (US-01).
     *
     * @param exercise the exercise to add, not null, with an id not yet in the catalog
     * @throws IllegalArgumentException if {@code exercise} is null or its id is already in the
     *                                  catalog; the catalog is unchanged
     */

    public void add(Exercise exercise) {
        if (exercise == null) {
            throw new IllegalArgumentException(EXERCISE_REQUIRED_MESSAGE);
        }
        if (exercises.containsKey(exercise.getId())) {
            throw new IllegalArgumentException(DUPLICATE_ID_MESSAGE + exercise.getId());
        }
        exercises.put(exercise.getId(), exercise);
        notifyListeners();
    }

    /**
     * @return all the exercises in insertion order, as an unmodifiable copy: changing the catalog
     *         later does not change the returned list
     */

    public List<Exercise> getAll() {
        return List.copyOf(exercises.values());
    }

    /**
     * @param id the id to look for
     * @return the exercise with this id, or an empty Optional if the catalog has none
     */
    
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
        notifyListeners();
    }
    
    /**
     * Adds a clinical tag to an exercise of the catalog (US-37). The exercise keeps its id, its
     * position and its other tags; listeners are notified as for {@link #update}.
     *
     * @param id  id of the exercise, not null
     * @param tag the tag to add, not null
     * @throws IllegalArgumentException if {@code id} or {@code tag} is null, no exercise has this
     *                                  id, or the exercise already has the tag (the message, one
     *                                  of the {@code *_MESSAGE} constants, can be shown as it is);
     *                                  in every error case the catalog is unchanged
     */
        public void addTag(UUID id, ClinicalTag tag) {
        Exercise exercise = requireExistingWithTag(id, tag);
        if (exercise.getTags().contains(tag)) {
            throw new IllegalArgumentException(TAG_ALREADY_PRESENT_MESSAGE + tag + ".");
        }
        Set<ClinicalTag> newTags = copyOfTags(exercise);
        newTags.add(tag);
        update(id, exercise.toBuilder().tags(newTags).build());
    }

    /**
     * Removes a clinical tag from an exercise of the catalog (US-38). The exercise keeps its id,
     * its position and its other tags; listeners are notified as for {@link #update}.
     *
     * @param id  id of the exercise, not null
     * @param tag the tag to remove, not null
     * @throws IllegalArgumentException if {@code id} or {@code tag} is null, no exercise has this
     *                                  id, or the exercise does not have the tag (the message, one
     *                                  of the {@code *_MESSAGE} constants, can be shown as it is);
     *                                  in every error case the catalog is unchanged
     */
    public void removeTag(UUID id, ClinicalTag tag) {
        Exercise exercise = requireExistingWithTag(id, tag);
        if (!exercise.getTags().contains(tag)) {
            throw new IllegalArgumentException(TAG_NOT_PRESENT_MESSAGE + tag + ".");
        }
        Set<ClinicalTag> newTags = copyOfTags(exercise);
        newTags.remove(tag);
        update(id, exercise.toBuilder().tags(newTags).build());
    }

    /**
     * Removes an exercise from the catalog (US-05). The removal is blocked if at least one
     * protocol uses the exercise (D-02), because the protocol would reference a missing exercise.
     *
     * @param id id of the exercise to remove, not null
     * @return the removed exercise
     * @throws IllegalArgumentException if {@code id} is null or no exercise has this id
     * @throws ExerciseInUseException   if some protocols use the exercise; its message lists them
     *                                  (in every error case the catalog is unchanged)
     */
    public Exercise remove(UUID id) {
        requireExisting(id);
        List<TherapyProtocol> usingProtocols = usageChecker.findProtocolsUsing(id);
        if (!usingProtocols.isEmpty()) {
            throw new ExerciseInUseException(usingProtocols);
        }
        Exercise removed = exercises.remove(id);
        notifyListeners();
        return removed;
    }

    /**
     * Registers an observer that is told about every successful change of the catalog
     * (add, update, remove). A rejected operation changes nothing and notifies nobody.
     *
     * @param listener the observer, not null
     * @throws IllegalArgumentException if {@code listener} is null
     */
    public void addListener(CatalogListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException(LISTENER_REQUIRED_MESSAGE);
        }
        listeners.add(listener);
    }

    private void notifyListeners() {
        for (CatalogListener listener : listeners) {
            listener.catalogChanged();
        }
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

    /** Checks the id and the tag of addTag and removeTag; returns the exercise with that id. */
    private Exercise requireExistingWithTag(UUID id, ClinicalTag tag) {
        requireExisting(id);
        if (tag == null) {
            throw new IllegalArgumentException(Exercise.TAG_REQUIRED_MESSAGE);
        }
        return exercises.get(id);
    }

    /** @return a modifiable copy of the exercise's tags (EnumSet.copyOf fails on an empty set) */
    private static Set<ClinicalTag> copyOfTags(Exercise exercise) {
        Set<ClinicalTag> copy = EnumSet.noneOf(ClinicalTag.class);
        copy.addAll(exercise.getTags());
        return copy;
    }
}