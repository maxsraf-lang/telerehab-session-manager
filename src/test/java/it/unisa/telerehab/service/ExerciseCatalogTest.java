package it.unisa.telerehab.service;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

class ExerciseCatalogTest {

    private ExerciseCatalog catalog;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
    }

    private Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.UPPER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }

    @Test
    void newCatalogIsEmpty() {
        assertTrue(catalog.getAll().isEmpty());
    }

    @Test
    void addThenGetAllReturnsExercisesInInsertionOrder() {
        Exercise a = exercise("A");
        Exercise b = exercise("B");
        Exercise c = exercise("C");
        catalog.add(a);
        catalog.add(b);
        catalog.add(c);
        assertEquals(List.of(a, b, c), catalog.getAll());
    }

    @Test
    void findByIdReturnsPresentExercise() {
        Exercise a = exercise("A");
        catalog.add(a);
        assertEquals(a, catalog.findById(a.getId()).orElseThrow());
    }

    @Test
    void findByIdReturnsEmptyForMissingId() {
        catalog.add(exercise("A"));
        assertTrue(catalog.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void addingNullIsRejected() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> catalog.add(null));
        assertEquals(ExerciseCatalog.EXERCISE_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void addingSameExerciseTwiceIsRejected() {
        Exercise a = exercise("A");
        catalog.add(a);
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> catalog.add(a));
        assertEquals(ExerciseCatalog.DUPLICATE_ID_MESSAGE + a.getId(), e.getMessage());
    }

    @Test
    void addingDifferentObjectWithSameIdIsRejected() {
        Exercise a = exercise("A");
        catalog.add(a);
        Exercise sameId = a.toBuilder().name("A modified").build();
        assertThrows(IllegalArgumentException.class, () -> catalog.add(sameId));
    }

    @Test
    void rejectedDuplicateDoesNotChangeCatalog() {
        Exercise a = exercise("A");
        catalog.add(a);
        Exercise sameId = a.toBuilder().name("A modified").build();
        assertThrows(IllegalArgumentException.class, () -> catalog.add(sameId));
        assertEquals(1, catalog.getAll().size());
        assertEquals("A", catalog.findById(a.getId()).orElseThrow().getName());
    }

    @Test
    void getAllReturnsUnmodifiableList() {
        catalog.add(exercise("A"));
        List<Exercise> all = catalog.getAll();
        Exercise other = exercise("B");
        assertThrows(UnsupportedOperationException.class, () -> all.add(other));
    }
}