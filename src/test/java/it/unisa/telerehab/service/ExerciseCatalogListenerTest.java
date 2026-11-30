package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for the observers of {@link ExerciseCatalog} (fix of the stale Protocols tab). */
class ExerciseCatalogListenerTest {

    private ProtocolService protocolService;
    private ExerciseCatalog catalog;
    private Exercise squat;
    private int notifications;

    @BeforeEach
    void setUp() {
        protocolService = new ProtocolService();
        catalog = new ExerciseCatalog(protocolService);
        squat = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
        catalog.add(squat);
        notifications = 0;
        catalog.addListener(() -> notifications++);
    }

    @Test
    void addNotifiesTheListener() {
        catalog.add(squat.toBuilder().id(UUID.randomUUID()).name("Plank").build());
        assertEquals(1, notifications);
    }

    @Test
    void updateNotifiesTheListener() {
        catalog.update(squat.getId(), squat.toBuilder().name("Wall Squat").build());
        assertEquals(1, notifications);
    }

    @Test
    void removeNotifiesTheListener() {
        catalog.remove(squat.getId());
        assertEquals(1, notifications);
    }

    @Test
    void rejectedAddDoesNotNotify() {
        assertThrows(IllegalArgumentException.class, () -> catalog.add(squat));
        assertEquals(0, notifications);
    }

    @Test
    void rejectedRemoveOfAUsedExerciseDoesNotNotify() {
        TherapyProtocol protocol =
                protocolService.create("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(squat.getId());
        assertThrows(ExerciseInUseException.class, () -> catalog.remove(squat.getId()));
        assertEquals(0, notifications);
    }

    @Test
    void everyListenerIsNotified() {
        int[] second = {0};
        catalog.addListener(() -> second[0]++);
        catalog.remove(squat.getId());
        assertEquals(1, notifications);
        assertEquals(1, second[0]);
    }

    @Test
    void nullListenerIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> catalog.addListener(null));
        assertEquals(ExerciseCatalog.LISTENER_REQUIRED_MESSAGE, ex.getMessage());
    }
}