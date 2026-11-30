package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for {@link ProtocolService#delete(UUID)} (US-08, task C-05). */
class ProtocolServiceDeleteTest {

    private ProtocolService service;
    private ExerciseCatalog catalog;
    private Exercise squat;
    private TherapyProtocol cardio;
    private TherapyProtocol strength;

    /** Catalog with "Squat"; protocols "Cardio" (contains Squat) and "Strength" (empty). */
    @BeforeEach
    void setUp() {
        service = new ProtocolService();
        catalog = new ExerciseCatalog(service);
        squat = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
        catalog.add(squat);
        cardio = service.create("Cardio", ClinicalProfileType.CARDIAC_REHAB);
        strength = service.create("Strength", ClinicalProfileType.ATHLETIC);
        cardio.addExercise(squat.getId());
    }

    @Test
    void deletedProtocolDisappearsAndTheOthersStay() {
        service.delete(cardio.getId());
        assertEquals(List.of(strength), service.getAll());
    }

    @Test
    void catalogExercisesAreNotAffected() {
        service.delete(cardio.getId());
        assertEquals(List.of(squat), catalog.getAll());
    }

    @Test
    void exerciseUsedOnlyByTheDeletedProtocolCanNowBeRemovedFromTheCatalog() {
        service.delete(cardio.getId());
        assertTrue(service.findProtocolsUsing(squat.getId()).isEmpty());
        catalog.remove(squat.getId());
        assertTrue(catalog.getAll().isEmpty());
    }

    @Test
    void nameOfADeletedProtocolCanBeUsedAgain() {
        service.delete(cardio.getId());
        assertEquals("Cardio", service.create("Cardio", ClinicalProfileType.CARDIAC_REHAB).getName());
    }

    @Test
    void unknownIdIsRejectedAndNothingChanges() {
        UUID unknown = UUID.randomUUID();
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.delete(unknown));
        assertEquals(ProtocolService.PROTOCOL_NOT_FOUND_MESSAGE + unknown, ex.getMessage());
        assertEquals(List.of(cardio, strength), service.getAll());
    }

    @Test
    void deletingTwiceIsRejected() {
        service.delete(cardio.getId());
        assertThrows(IllegalArgumentException.class, () -> service.delete(cardio.getId()));
        assertEquals(List.of(strength), service.getAll());
    }

    @Test
    void nullIdIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.delete(null));
        assertEquals(ProtocolService.PROTOCOL_ID_REQUIRED_MESSAGE, ex.getMessage());
    }
}