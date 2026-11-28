package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TherapyProtocolTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;

    private void assertInvalid(String name, ClinicalProfile profile, String expectedMessage) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new TherapyProtocol(name, profile));
        assertEquals(expectedMessage, ex.getMessage());
    }

    // --- valid data ---
    @Test
    void validDataCreatesProtocol() {
        TherapyProtocol p = new TherapyProtocol("Cardio week 1", PROFILE);
        assertEquals("Cardio week 1", p.getName());
        assertSame(PROFILE, p.getTargetProfile());
    }

    @Test
    void singleCharacterNameIsAccepted() {
        assertEquals("A", new TherapyProtocol("A", PROFILE).getName());
    }

    @Test
    void nameIsTrimmed() {
        assertEquals("Cardio", new TherapyProtocol("  Cardio  ", PROFILE).getName());
    }

    @Test
    void newProtocolIsEmpty() {
        assertTrue(new TherapyProtocol("Cardio", PROFILE).getItems().isEmpty());
    }

    // --- name ---
    @Test
    void nullNameIsRejected() {
        assertInvalid(null, PROFILE, TherapyProtocol.NAME_REQUIRED_MESSAGE);
    }

    @Test
    void emptyNameIsRejected() {
        assertInvalid("", PROFILE, TherapyProtocol.NAME_REQUIRED_MESSAGE);
    }

    @Test
    void blankNameIsRejected() {
        assertInvalid("   ", PROFILE, TherapyProtocol.NAME_REQUIRED_MESSAGE);
    }

    // --- profile ---
    @Test
    void missingProfileIsRejected() {
        assertInvalid("Cardio", null, TherapyProtocol.PROFILE_REQUIRED_MESSAGE);
    }

    // --- encapsulation and identity ---
    @Test
    void itemsCannotBeModifiedFromOutside() {
        List<ProtocolItem> items = new TherapyProtocol("Cardio", PROFILE).getItems();
        assertThrows(UnsupportedOperationException.class,
                () -> items.add(new ExerciseItem(UUID.randomUUID())));
    }

    @Test
    void protocolsWithSameDataHaveDifferentIds() {
        TherapyProtocol a = new TherapyProtocol("Cardio", PROFILE);
        TherapyProtocol b = new TherapyProtocol("Cardio", PROFILE);
        assertNotEquals(a.getId(), b.getId());
        assertNotEquals(a, b);
    }

    // --- ExerciseItem ---
    @Test
    void exerciseItemReferencesTheExerciseId() {
        UUID exerciseId = UUID.randomUUID();
        ExerciseItem item = new ExerciseItem(exerciseId);
        assertEquals(exerciseId, item.getExerciseId());
        assertEquals(List.of(exerciseId), item.getExerciseIds());
    }

    @Test
    void exerciseItemWithoutIdIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ExerciseItem(null));
        assertEquals(ExerciseItem.EXERCISE_ID_REQUIRED_MESSAGE, ex.getMessage());
    }

    @Test
    void twoOccurrencesOfTheSameExerciseAreDistinctItems() {
        UUID exerciseId = UUID.randomUUID();
        assertNotEquals(new ExerciseItem(exerciseId), new ExerciseItem(exerciseId));
    }
}
