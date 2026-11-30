package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/**
 * Tests of {@link ExerciseCatalog#remove} for exercises not used by any protocol (D-08, US-05).
 */
class ExerciseCatalogRemoveTest {

    private ExerciseCatalog catalog;
    private Exercise first;
    private Exercise middle;
    private Exercise last;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        first = exercise("First");
        middle = exercise("Middle");
        last = exercise("Last");
        catalog.add(first);
        catalog.add(middle);
        catalog.add(last);
    }

    @Test
    void removedExerciseDisappearsFromTheCatalog() {
        catalog.remove(middle.getId());

        assertTrue(catalog.findById(middle.getId()).isEmpty());
        assertEquals(2, catalog.getAll().size());
    }

    @Test
    void otherExercisesKeepTheirOrder() {
        catalog.remove(middle.getId());

        assertEquals(List.of(first, last), catalog.getAll());
    }

    @Test
    void removeReturnsTheRemovedExercise() {
        assertSame(middle, catalog.remove(middle.getId()));
    }

    @Test
    void firstAndLastExercisesCanBeRemoved() {
        catalog.remove(first.getId());
        catalog.remove(last.getId());

        assertEquals(List.of(middle), catalog.getAll());
    }

    @Test
    void removingTheOnlyExerciseLeavesAnEmptyCatalog() {
        catalog = new ExerciseCatalog();
        catalog.add(first);

        catalog.remove(first.getId());

        assertTrue(catalog.getAll().isEmpty());
    }

    @Test
    void unknownIdIsRejectedAndTheCatalogIsUnchanged() {
        UUID unknownId = UUID.randomUUID();

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.remove(unknownId));

        assertEquals(ExerciseCatalog.EXERCISE_NOT_FOUND_MESSAGE + unknownId, e.getMessage());
        assertEquals(List.of(first, middle, last), catalog.getAll());
    }

    @Test
    void removingTwiceIsRejected() {
        catalog.remove(middle.getId());

        assertThrows(IllegalArgumentException.class, () -> catalog.remove(middle.getId()));
    }

    @Test
    void nullIdIsRejectedAndTheCatalogIsUnchanged() {
        assertThrows(IllegalArgumentException.class, () -> catalog.remove(null));
        assertEquals(List.of(first, middle, last), catalog.getAll());
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.UPPER_LIMB)
                .durationSeconds(30)
                .intensity(4)
                .maxSafeHeartRate(140)
                .build();
    }
}
