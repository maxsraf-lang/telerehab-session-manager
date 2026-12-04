package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for C-19 (US-44): {@link ProtocolService#createFromExercises}. */
class ProtocolServiceCreateFromExercisesTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;
    private static final String EXISTING_NAME = "Cardio";
    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private ProtocolService service;

    /** Each test starts from a service that already contains the protocol "Cardio". */
    @BeforeEach
    void setUp() {
        service = new ProtocolService();
        service.create(EXISTING_NAME, PROFILE);
    }

    private void assertRejectedAndNothingStored(String expectedMessage, String name,
                                                ClinicalProfile profile, List<UUID> ids) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.createFromExercises(name, profile, ids));
        assertEquals(expectedMessage, e.getMessage());
        assertEquals(1, service.getAll().size());
    }

    // --- valid generation ---
    @Test
    void protocolHasNameProfileAndExercisesInTheGivenOrder() {
        TherapyProtocol p = service.createFromExercises("Lower limb", PROFILE,
                List.of(BIKE, SQUAT, PLANK));

        assertEquals("Lower limb", p.getName());
        assertSame(PROFILE, p.getTargetProfile());
        assertEquals(List.of(BIKE, SQUAT, PLANK), p.getExerciseIds());
    }

    @Test
    void oneExerciseIsEnough() {
        TherapyProtocol p = service.createFromExercises("Single", PROFILE, List.of(SQUAT));

        assertEquals(List.of(SQUAT), p.getExerciseIds());
    }

    @Test
    void sameExerciseCanAppearTwice() {
        TherapyProtocol p = service.createFromExercises("Circuit", PROFILE,
                List.of(SQUAT, PLANK, SQUAT));

        assertEquals(List.of(SQUAT, PLANK, SQUAT), p.getExerciseIds());
    }

    @Test
    void generatedProtocolIsStoredLikeAnyOther() {
        TherapyProtocol p = service.createFromExercises("Lower limb", PROFILE, List.of(SQUAT));

        assertEquals(List.of(service.getAll().get(0), p), service.getAll());
        assertEquals(List.of(p), service.findProtocolsUsing(SQUAT));
    }

    @Test
    void generatedProtocolIsANormalEditableProtocol() {
        TherapyProtocol p = service.createFromExercises("Lower limb", PROFILE,
                List.of(SQUAT, PLANK));

        p.addExercise(BIKE);
        p.removeItem(0);

        assertEquals(List.of(PLANK, BIKE), p.getExerciseIds());
    }

    @Test
    void laterChangesToTheInputListDoNotChangeTheProtocol() {
        List<UUID> ids = new ArrayList<>(List.of(SQUAT, PLANK));
        TherapyProtocol p = service.createFromExercises("Lower limb", PROFILE, ids);

        ids.add(BIKE);

        assertEquals(List.of(SQUAT, PLANK), p.getExerciseIds());
    }

    @Test
    void nameIsTrimmedAsInCreate() {
        TherapyProtocol p = service.createFromExercises("  Lower limb  ", PROFILE,
                List.of(SQUAT));

        assertEquals("Lower limb", p.getName());
    }

    // --- same validation as create (US-06, D-03) ---
    @Test
    void duplicateNameIsRejectedIgnoringCaseAndSpaces() {
        assertRejectedAndNothingStored(ProtocolService.DUPLICATE_NAME_MESSAGE + "cardio",
                " cardio ", PROFILE, List.of(SQUAT));
    }

    @Test
    void blankNameIsRejected() {
        assertRejectedAndNothingStored(TherapyProtocol.NAME_REQUIRED_MESSAGE,
                "   ", PROFILE, List.of(SQUAT));
    }

    @Test
    void nullNameIsRejected() {
        assertRejectedAndNothingStored(TherapyProtocol.NAME_REQUIRED_MESSAGE,
                null, PROFILE, List.of(SQUAT));
    }

    @Test
    void nullProfileIsRejected() {
        assertRejectedAndNothingStored(TherapyProtocol.PROFILE_REQUIRED_MESSAGE,
                "Lower limb", null, List.of(SQUAT));
    }

    // --- exercise list ---
    @Test
    void emptyListIsRejected() {
        assertRejectedAndNothingStored(ProtocolService.EXERCISES_REQUIRED_MESSAGE,
                "Lower limb", PROFILE, List.of());
    }

    @Test
    void nullListIsRejected() {
        assertRejectedAndNothingStored(ProtocolService.EXERCISES_REQUIRED_MESSAGE,
                "Lower limb", PROFILE, null);
    }

    @Test
    void nullIdIsRejectedAndNoProtocolIsCreatedHalfway() {
        assertRejectedAndNothingStored(ExerciseItem.EXERCISE_ID_REQUIRED_MESSAGE,
                "Lower limb", PROFILE, Arrays.asList(SQUAT, null, PLANK));
    }

    @Test
    void rejectedGenerationLeavesTheNameFree() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createFromExercises("Lower limb", PROFILE, List.of()));

        TherapyProtocol p = service.createFromExercises("Lower limb", PROFILE, List.of(SQUAT));

        assertEquals("Lower limb", p.getName());
        assertEquals(2, service.getAll().size());
    }
}