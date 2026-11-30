package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Acceptance criterion of US-04 (task D-07): protocols reference catalog exercises by id
 * (decision D-05), so after an edit in the catalog a protocol shows the updated values.
 * Uses the real {@link ExerciseCatalog} and {@link ProtocolService}, as the views do.
 */
class ProtocolShowsEditedExerciseTest {

    private ExerciseCatalog catalog;
    private TherapyProtocol protocol;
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
        protocol = new ProtocolService().create("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(squat.getId());
    }

    @Test
    void protocolShowsTheEditedValues() {
        catalog.update(squat.getId(), squat.toBuilder().name("Wall Squat").intensity(3).build());

        Exercise shown = exercisesOf(protocol).get(0);
        assertEquals("Wall Squat", shown.getName());
        assertEquals(3, shown.getIntensity());
    }

    @Test
    void everyOccurrenceInTheProtocolShowsTheEditedValues() {
        protocol.addExercise(squat.getId());

        catalog.update(squat.getId(), squat.toBuilder().name("Wall Squat").build());

        List<Exercise> shown = exercisesOf(protocol);
        assertEquals(2, shown.size());
        shown.forEach(exercise -> assertEquals("Wall Squat", exercise.getName()));
    }

    @Test
    void editDoesNotChangeTheProtocolStructure() {
        List<UUID> idsBefore = protocol.getExerciseIds();

        catalog.update(squat.getId(), squat.toBuilder().intensity(7).build());

        assertEquals(idsBefore, protocol.getExerciseIds());
    }

    /** Resolves the protocol's ids through the catalog, as the protocol detail view does. */
    private List<Exercise> exercisesOf(TherapyProtocol therapyProtocol) {
        return therapyProtocol.getExerciseIds().stream()
                .map(id -> catalog.findById(id).orElseThrow())
                .toList();
    }
}
