package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for the items of a protocol: C-06 (US-09), C-07 (US-10), C-08 (US-11). */
class TherapyProtocolItemTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Cardio", ClinicalProfileType.CARDIAC_REHAB);
    }

    private void addAll(UUID... exerciseIds) {
        for (UUID id : exerciseIds) {
            protocol.addExercise(id);
        }
    }

    // --- C-06: exercises in prescribed order ---
    @Test
    void emptyProtocolHasNoExercises() {
        assertTrue(protocol.getExerciseIds().isEmpty());
    }

    @Test
    void exercisesAreReturnedInPrescribedOrder() {
        addAll(SQUAT, PLANK, BIKE);
        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
    }

    @Test
    void exerciseIdsCannotBeModifiedFromOutside() {
        addAll(SQUAT);
        assertThrows(UnsupportedOperationException.class,
                () -> protocol.getExerciseIds().add(PLANK));
    }

    // --- C-07: add at the end, duplicates allowed ---
    @Test
    void addedExerciseGoesToTheEnd() {
        addAll(SQUAT, PLANK);
        protocol.addExercise(BIKE);
        assertEquals(3, protocol.getItems().size());
        assertEquals(BIKE, protocol.getExerciseIds().get(2));
    }

    @Test
    void sameExerciseCanBeAddedTwice() {
        addAll(SQUAT, SQUAT);
        assertEquals(List.of(SQUAT, SQUAT), protocol.getExerciseIds());
    }

    @Test
    void addingNullExerciseIsRejectedAndChangesNothing() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> protocol.addExercise(null));
        assertEquals(ExerciseItem.EXERCISE_ID_REQUIRED_MESSAGE, ex.getMessage());
        assertTrue(protocol.getItems().isEmpty());
    }

    // --- C-08: remove by position ---
    @Test
    void removeFirstItem() {
        addAll(SQUAT, PLANK, BIKE);
        protocol.removeItem(0);
        assertEquals(List.of(PLANK, BIKE), protocol.getExerciseIds());
    }

    @Test
    void removeLastItem() {
        addAll(SQUAT, PLANK, BIKE);
        protocol.removeItem(2);
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void removeRemovesExactlyTheItemReadAtThatPosition() {
        addAll(SQUAT, PLANK);
        ProtocolItem second = protocol.getItem(1);
        protocol.removeItem(1);
        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
        assertTrue(protocol.getItems().stream().noneMatch(item -> item == second));
    }

    @Test
    void onlyTheSelectedOccurrenceIsRemoved() {
        addAll(SQUAT, PLANK, SQUAT);
        ProtocolItem lastSquat = protocol.getItems().get(2);
        protocol.removeItem(0);
        assertEquals(List.of(PLANK, SQUAT), protocol.getExerciseIds());
        assertSame(lastSquat, protocol.getItems().get(1));
    }

    @Test
    void negativePositionIsRejectedAndChangesNothing() {
        addAll(SQUAT, PLANK);
        IndexOutOfBoundsException ex = assertThrows(IndexOutOfBoundsException.class,
                () -> protocol.removeItem(-1));
        assertEquals(TherapyProtocol.INVALID_POSITION_MESSAGE + -1, ex.getMessage());
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void positionEqualToSizeIsRejectedAndChangesNothing() {
        addAll(SQUAT, PLANK);
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.removeItem(2));
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void removeFromEmptyProtocolIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.removeItem(0));
    }
}