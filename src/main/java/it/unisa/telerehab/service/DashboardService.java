package it.unisa.telerehab.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.SessionOutcome;
import it.unisa.telerehab.model.SessionRecord;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Computes the figures of the home dashboard (US-45, US-46, D-17, D-38) from the catalog, the
 * protocols and the session history. It only reads: nothing is stored, so the dashboard is always
 * up to date.
 */
public final class DashboardService {

    /** How many exercises the "Most prescribed exercises" panel shows (D-17). */
    public static final int TOP_N = 5;
    /** How many sessions the "Recently completed protocols" panel shows (D-17). */
    public static final int RECENT_N = 5;

    public static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    public static final String PROTOCOLS_REQUIRED_MESSAGE = "Protocol service is required.";
    public static final String HISTORY_REQUIRED_MESSAGE = "Session history is required.";

    private final ExerciseCatalog catalog;
    private final ProtocolService protocols;
    private final SessionHistory history;

    /**
     * @param catalog   the shared exercise catalog, not null
     * @param protocols the shared protocol service, not null
     * @param history   the shared session history, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public DashboardService(ExerciseCatalog catalog, ProtocolService protocols,
            SessionHistory history) {
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        if (protocols == null) {
            throw new IllegalArgumentException(PROTOCOLS_REQUIRED_MESSAGE);
        }
        if (history == null) {
            throw new IllegalArgumentException(HISTORY_REQUIRED_MESSAGE);
        }
        this.catalog = catalog;
        this.protocols = protocols;
        this.history = history;
    }

    /**
     * B-26 (US-45): the most prescribed exercises. A prescription is one occurrence of the
     * exercise in a protocol (D-17): an exercise twice in the same protocol counts twice, and
     * the exercises inside a module count too. Exercises in no protocol are not listed.
     *
     * @return at most {@value #TOP_N} exercises with their count, from the most prescribed; on a
     *         tie the exercise that comes first in the catalog comes first. Unmodifiable, empty if
     *         no protocol uses an exercise
     */
    public List<PrescribedExercise> mostPrescribed() {
        Map<UUID, Integer> counts = new HashMap<>();
        for (TherapyProtocol protocol : protocols.getAll()) {
            // getExerciseIds() also returns the exercises inside the modules.
            for (UUID exerciseId : protocol.getExerciseIds()) {
                counts.merge(exerciseId, 1, Integer::sum);
            }
        }
        List<PrescribedExercise> prescribed = new ArrayList<>();
        for (Exercise exercise : catalog.getAll()) {
            int count = counts.getOrDefault(exercise.getId(), 0);
            if (count > 0) {
                prescribed.add(new PrescribedExercise(exercise, count));
            }
        }
        // List.sort is stable: on a tie the catalog order is kept.
        prescribed.sort(Comparator.comparingInt(PrescribedExercise::count).reversed());
        return List.copyOf(prescribed.subList(0, Math.min(TOP_N, prescribed.size())));
    }

    /**
     * B-28 (US-46): the sessions completed most recently. A Stopped session is not counted
     * (D-09): only {@link SessionOutcome#COMPLETED} records are listed, each with its name and
     * end date.
     *
     * @return at most {@value #RECENT_N} records, the most recent first; unmodifiable, empty if no
     *         session has been completed yet
     */
    public List<SessionRecord> recentlyCompleted() {
        List<SessionRecord> records = history.getRecords(); // oldest first
        List<SessionRecord> recent = new ArrayList<>();
        for (int i = records.size() - 1; i >= 0 && recent.size() < RECENT_N; i--) {
            SessionRecord record = records.get(i);
            if (record.outcome() == SessionOutcome.COMPLETED) {
                recent.add(record);
            }
        }
        return List.copyOf(recent);
    }

    /**
     * One row of the "Most prescribed exercises" panel: a catalog exercise and how many times
     * it occurs in all the protocols.
     *
     * @param exercise the catalog exercise
     * @param count    its number of prescriptions, at least 1
     */
    public record PrescribedExercise(Exercise exercise, int count) {
    }
}