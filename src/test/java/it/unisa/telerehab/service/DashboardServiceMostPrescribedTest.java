package it.unisa.telerehab.service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Tests of {@link DashboardService#mostPrescribed()} (B-26, US-45, D-17): occurrences in all the
 * protocols, modules included, top {@value DashboardService#TOP_N} in descending order, ties in
 * catalog order.
 */
class DashboardServiceMostPrescribedTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;

    private ProtocolService protocols;
    private ExerciseCatalog catalog;
    private SessionHistory history;
    private DashboardService dashboard;

    private Exercise exercise(String name) {
        Exercise exercise = Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.CORE)
                .targetRepetitions(10)
                .intensity(3)
                .maxSafeHeartRate(130)
                .build();
        catalog.add(exercise);
        return exercise;
    }

    /** A protocol with the given exercises, one item each, in this order. */
    private TherapyProtocol protocol(String name, Exercise... exercises) {
        TherapyProtocol protocol = protocols.create(name, PROFILE);
        for (Exercise exercise : exercises) {
            protocol.addExercise(exercise.getId());
        }
        return protocol;
    }

    private static List<String> names(List<DashboardService.PrescribedExercise> rows) {
        return rows.stream().map(row -> row.exercise().getName()).toList();
    }

    private static List<Integer> counts(List<DashboardService.PrescribedExercise> rows) {
        return rows.stream().map(DashboardService.PrescribedExercise::count).toList();
    }

    @BeforeEach
    void setUp() {
        protocols = new ProtocolService();
        catalog = new ExerciseCatalog(protocols);
        history = new SessionHistory(() -> "Session", Clock.systemDefaultZone());
        dashboard = new DashboardService(catalog, protocols, history);
    }

    @Test
    void emptyCatalogGivesAnEmptyList() {
        assertTrue(dashboard.mostPrescribed().isEmpty());
    }

    @Test
    void exercisesInNoProtocolAreNotListed() {
        exercise("Squat");
        protocols.create("Empty", PROFILE);
        assertTrue(dashboard.mostPrescribed().isEmpty());
    }

    @Test
    void countsTheOccurrencesInAllTheProtocols() {
        Exercise squat = exercise("Squat");
        Exercise plank = exercise("Plank");
        protocol("Morning", squat, plank, squat);
        protocol("Evening", squat);
        List<DashboardService.PrescribedExercise> rows = dashboard.mostPrescribed();
        assertEquals(List.of("Squat", "Plank"), names(rows));
        assertEquals(List.of(3, 1), counts(rows));
    }

    @Test
    void countsTheExercisesInsideModules() {
        Exercise squat = exercise("Squat");
        Exercise plank = exercise("Plank");
        TherapyProtocol protocol = protocol("With module", plank);
        protocol.insertItem(1, new TherapyModule("Warm-up",
                List.of(new ExerciseItem(squat.getId()), new ExerciseItem(plank.getId()))));
        List<DashboardService.PrescribedExercise> rows = dashboard.mostPrescribed();
        assertEquals(List.of("Plank", "Squat"), names(rows));
        assertEquals(List.of(2, 1), counts(rows));
    }

    @Test
    void isInDescendingOrder() {
        Exercise once = exercise("Once");
        Exercise twice = exercise("Twice");
        Exercise thrice = exercise("Thrice");
        protocol("A", once, twice, thrice);
        protocol("B", twice, thrice);
        protocol("C", thrice);
        assertEquals(List.of("Thrice", "Twice", "Once"), names(dashboard.mostPrescribed()));
        assertEquals(List.of(3, 2, 1), counts(dashboard.mostPrescribed()));
    }

    @Test
    void tiesKeepTheCatalogOrder() {
        Exercise first = exercise("First");
        Exercise second = exercise("Second");
        Exercise third = exercise("Third");
        protocol("A", third, second, first);
        assertEquals(List.of("First", "Second", "Third"), names(dashboard.mostPrescribed()));
    }

    @Test
    void showsAtMostTopN() {
        List<Exercise> exercises = new ArrayList<>();
        for (int i = 1; i <= DashboardService.TOP_N + 2; i++) {
            exercises.add(exercise("Exercise " + i));
        }
        protocol("All", exercises.toArray(new Exercise[0]));
        assertEquals(DashboardService.TOP_N, dashboard.mostPrescribed().size());
    }

    @Test
    void aTieAtTheCutKeepsTheFirstInTheCatalog() {
        List<Exercise> exercises = new ArrayList<>();
        for (int i = 1; i <= DashboardService.TOP_N + 1; i++) {
            exercises.add(exercise("Exercise " + i));
        }
        protocol("All", exercises.toArray(new Exercise[0]));
        List<String> shown = names(dashboard.mostPrescribed());
        assertEquals(List.of("Exercise 1", "Exercise 2", "Exercise 3", "Exercise 4", "Exercise 5"),
                shown);
    }

    @Test
    void aDeletedProtocolNoLongerCounts() {
        Exercise squat = exercise("Squat");
        Exercise plank = exercise("Plank");
        protocol("Keep", plank);
        TherapyProtocol deleted = protocol("Delete", squat, squat);
        protocols.delete(deleted.getId());
        List<DashboardService.PrescribedExercise> rows = dashboard.mostPrescribed();
        assertEquals(List.of("Plank"), names(rows));
        assertEquals(List.of(1), counts(rows));
    }

    @Test
    void theResultCannotBeModified() {
        Exercise squat = exercise("Squat");
        protocol("A", squat);
        List<DashboardService.PrescribedExercise> rows = dashboard.mostPrescribed();
        assertThrows(UnsupportedOperationException.class, () -> rows.remove(0));
    }

    @Test
    void nullCatalogIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new DashboardService(null, protocols, history));
        assertEquals(DashboardService.CATALOG_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullProtocolServiceIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new DashboardService(catalog, null, history));
        assertEquals(DashboardService.PROTOCOLS_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullSessionHistoryIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new DashboardService(catalog, protocols, null));
        assertEquals(DashboardService.HISTORY_REQUIRED_MESSAGE, e.getMessage());
    }
}