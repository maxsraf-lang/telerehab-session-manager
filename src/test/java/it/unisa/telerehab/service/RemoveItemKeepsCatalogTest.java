package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * US-11 acceptance criterion "the exercise remains in the catalog" (task C-08),
 * checked with the real {@link ExerciseCatalog}.
 */
class RemoveItemKeepsCatalogTest {

    private ExerciseCatalog catalog;
    private Exercise squat;
    private TherapyProtocol protocol;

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
        protocol = new TherapyProtocol("Cardio", ClinicalProfileType.CARDIAC_REHAB);
    }

    @Test
    void removedExerciseStaysInTheCatalog() {
        protocol.addExercise(squat.getId());
        protocol.removeItem(0);
        assertTrue(protocol.getItems().isEmpty());
        assertEquals(squat, catalog.findById(squat.getId()).orElseThrow());
        assertEquals(List.of(squat), catalog.getAll());
    }

    @Test
    void removingOneOfTwoOccurrencesKeepsTheOtherAndTheCatalog() {
        protocol.addExercise(squat.getId());
        protocol.addExercise(squat.getId());
        protocol.removeItem(1);
        assertEquals(List.of(squat.getId()), protocol.getExerciseIds());
        assertEquals(List.of(squat), catalog.getAll());
    }
}