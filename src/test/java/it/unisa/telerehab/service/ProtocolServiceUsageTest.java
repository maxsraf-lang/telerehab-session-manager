package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for {@link ProtocolService#findProtocolsUsing(UUID)} (US-05, task C-09). */
class ProtocolServiceUsageTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID UNUSED = UUID.randomUUID();

    private ProtocolService service;
    private TherapyProtocol cardio;
    private TherapyProtocol strength;

    /** "Cardio" contains SQUAT twice and PLANK; "Strength" contains SQUAT; "Empty" contains nothing. */
    @BeforeEach
    void setUp() {
        service = new ProtocolService();
        cardio = service.create("Cardio", ClinicalProfileType.CARDIAC_REHAB);
        strength = service.create("Strength", ClinicalProfileType.ATHLETIC);
        service.create("Empty", ClinicalProfileType.FRAGILE_ELDERLY);
        cardio.addExercise(SQUAT);
        cardio.addExercise(PLANK);
        cardio.addExercise(SQUAT);
        strength.addExercise(SQUAT);
    }

    @Test
    void exerciseUsedInTwoProtocolsListsBothInCreationOrder() {
        assertEquals(List.of(cardio, strength), service.findProtocolsUsing(SQUAT));
    }

    @Test
    void protocolContainingTheExerciseTwiceIsListedOnce() {
        assertEquals(1L, service.findProtocolsUsing(SQUAT).stream().filter(cardio::equals).count());
    }

    @Test
    void exerciseUsedInOneProtocolListsOnlyThatOne() {
        assertEquals(List.of(cardio), service.findProtocolsUsing(PLANK));
    }

    @Test
    void unusedExerciseGivesEmptyList() {
        assertTrue(service.findProtocolsUsing(UNUSED).isEmpty());
    }

    @Test
    void exerciseRemovedFromProtocolIsNoLongerUsedThere() {
        strength.removeItem(0);
        assertEquals(List.of(cardio), service.findProtocolsUsing(SQUAT));
    }

    @Test
    void nullExerciseIdIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.findProtocolsUsing(null));
        assertEquals(ExerciseItem.EXERCISE_ID_REQUIRED_MESSAGE, ex.getMessage());
    }

    @Test
    void usableThroughTheInterface() {
        ExerciseUsageChecker checker = service;
        assertEquals(List.of(cardio), checker.findProtocolsUsing(PLANK));
    }
}