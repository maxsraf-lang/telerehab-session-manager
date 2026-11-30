package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Deletion rule of US-05 (task D-09, decision D-02): an exercise used in a protocol cannot be
 * removed, and the message lists the protocols. Uses the real {@link ProtocolService} as the
 * {@link ExerciseUsageChecker}, as {@code MainApp} does.
 */
class ExerciseCatalogRemoveUsedTest {

    private ProtocolService protocolService;
    private ExerciseCatalog catalog;
    private Exercise squat;
    private Exercise plank;

    @BeforeEach
    void setUp() {
        protocolService = new ProtocolService();
        catalog = new ExerciseCatalog(protocolService);
        squat = exercise("Squat");
        plank = exercise("Plank");
        catalog.add(squat);
        catalog.add(plank);
    }

    @Test
    void exerciseUsedInOneProtocolCannotBeRemoved() {
        protocol("Knee rehab").addExercise(squat.getId());

        ExerciseInUseException e = assertThrows(ExerciseInUseException.class,
                () -> catalog.remove(squat.getId()));

        assertEquals(ExerciseInUseException.MESSAGE_PREFIX + "Knee rehab", e.getMessage());
        assertEquals(List.of("Knee rehab"), e.getProtocolNames());
    }

    @Test
    void messageListsEveryProtocolOnceInCreationOrder() {
        TherapyProtocol knee = protocol("Knee rehab");
        knee.addExercise(squat.getId());
        knee.addExercise(squat.getId());
        protocol("Unrelated").addExercise(plank.getId());
        protocol("Cardio A").addExercise(squat.getId());

        ExerciseInUseException e = assertThrows(ExerciseInUseException.class,
                () -> catalog.remove(squat.getId()));

        assertEquals(List.of("Knee rehab", "Cardio A"), e.getProtocolNames());
        assertEquals(ExerciseInUseException.MESSAGE_PREFIX + "Knee rehab, Cardio A", e.getMessage());
    }

    @Test
    void blockedRemovalLeavesCatalogAndProtocolUnchanged() {
        TherapyProtocol knee = protocol("Knee rehab");
        knee.addExercise(squat.getId());

        assertThrows(ExerciseInUseException.class, () -> catalog.remove(squat.getId()));

        assertEquals(List.of(squat, plank), catalog.getAll());
        assertEquals(List.of(squat.getId()), knee.getExerciseIds());
    }

    @Test
    void exerciseNotUsedCanBeRemovedEvenIfOthersAreUsed() {
        protocol("Knee rehab").addExercise(squat.getId());

        assertSame(plank, catalog.remove(plank.getId()));
        assertEquals(List.of(squat), catalog.getAll());
    }

    @Test
    void exerciseInAnEmptyProtocolListCanBeRemoved() {
        protocol("Empty protocol");

        catalog.remove(squat.getId());

        assertTrue(catalog.findById(squat.getId()).isEmpty());
    }

    @Test
    void exerciseCanBeRemovedOnceTheProtocolNoLongerUsesIt() {
        TherapyProtocol knee = protocol("Knee rehab");
        knee.addExercise(squat.getId());
        assertThrows(ExerciseInUseException.class, () -> catalog.remove(squat.getId()));

        knee.removeItem(0);

        catalog.remove(squat.getId());
        assertTrue(catalog.findById(squat.getId()).isEmpty());
    }

    @Test
    void unknownIdIsRejectedBeforeAskingTheProtocols() {
        List<UUID> askedIds = new ArrayList<>();
        ExerciseCatalog spiedCatalog = new ExerciseCatalog(id -> {
            askedIds.add(id);
            return List.of();
        });

        assertThrows(IllegalArgumentException.class, () -> spiedCatalog.remove(UUID.randomUUID()));
        assertTrue(askedIds.isEmpty());
    }

    @Test
    void catalogAsksAboutTheExerciseBeingRemoved() {
        List<UUID> askedIds = new ArrayList<>();
        ExerciseCatalog spiedCatalog = new ExerciseCatalog(id -> {
            askedIds.add(id);
            return List.of();
        });
        spiedCatalog.add(squat);

        spiedCatalog.remove(squat.getId());

        assertEquals(List.of(squat.getId()), askedIds);
    }

    @Test
    void nullUsageCheckerIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ExerciseCatalog(null));
    }

    private TherapyProtocol protocol(String name) {
        return protocolService.create(name, ClinicalProfileType.CARDIAC_REHAB);
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
