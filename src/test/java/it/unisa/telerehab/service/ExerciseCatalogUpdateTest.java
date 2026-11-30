package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/**
 * Tests of {@link ExerciseCatalog#update} (D-05, US-04). Kept apart from
 * {@code ExerciseCatalogTest} so that the two classes can be changed in parallel.
 */
class ExerciseCatalogUpdateTest {

    private ExerciseCatalog catalog;
    private Exercise squat;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        squat = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
        catalog.add(squat);
    }

    @Test
    void updateReplacesEveryField() {
        Exercise edited = squat.toBuilder()
                .name("Wall Squat")
                .district(AnatomicalDistrict.CORE)
                .targetRepetitions(null)
                .durationSeconds(60)
                .intensity(3)
                .maxSafeHeartRate(120)
                .build();

        catalog.update(squat.getId(), edited);

        Exercise stored = catalog.findById(squat.getId()).orElseThrow();
        assertSame(edited, stored);
        assertEquals("Wall Squat", stored.getName());
        assertEquals(AnatomicalDistrict.CORE, stored.getDistrict());
        assertEquals(60, stored.getDurationSeconds());
        assertNull(stored.getTargetRepetitions());
        assertEquals(3, stored.getIntensity());
        assertEquals(120, stored.getMaxSafeHeartRate());
    }

    @Test
    void updateKeepsThePositionInTheCatalog() {
        Exercise first = exercise("First");
        Exercise last = exercise("Last");
        catalog = new ExerciseCatalog();
        catalog.add(first);
        catalog.add(squat);
        catalog.add(last);

        Exercise edited = squat.toBuilder().name("Edited").build();
        catalog.update(squat.getId(), edited);

        assertEquals(List.of(first, edited, last), catalog.getAll());
    }

    @Test
    void updateDoesNotChangeTheNumberOfExercises() {
        catalog.update(squat.getId(), squat.toBuilder().intensity(6).build());
        assertEquals(1, catalog.getAll().size());
    }

    @Test
    void invalidEditIsRejectedAndTheExerciseStaysUnchanged() {
        // Validation is in Exercise.build(): an invalid edit fails before reaching the catalog.
        assertThrows(IllegalArgumentException.class,
                () -> catalog.update(squat.getId(), squat.toBuilder().intensity(11).build()));
        assertSame(squat, catalog.findById(squat.getId()).orElseThrow());
    }

    @Test
    void unknownIdIsRejectedAndTheCatalogIsUnchanged() {
        UUID unknownId = UUID.randomUUID();
        Exercise other = exercise("Other").toBuilder().id(unknownId).build();

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.update(unknownId, other));

        assertEquals(ExerciseCatalog.EXERCISE_NOT_FOUND_MESSAGE + unknownId, e.getMessage());
        assertEquals(List.of(squat), catalog.getAll());
    }

    @Test
    void exerciseWithADifferentIdIsRejectedAndTheCatalogIsUnchanged() {
        Exercise differentExercise = exercise("Lunge");

        assertThrows(IllegalArgumentException.class,
                () -> catalog.update(squat.getId(), differentExercise));

        assertEquals(List.of(squat), catalog.getAll());
    }

    @Test
    void nullIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> catalog.update(null, squat));
    }

    @Test
    void nullExerciseIsRejectedAndTheCatalogIsUnchanged() {
        assertThrows(IllegalArgumentException.class, () -> catalog.update(squat.getId(), null));
        assertSame(squat, catalog.findById(squat.getId()).orElseThrow());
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
