package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-15 (US-30) and C-16 (US-31): {@link TherapyProtocol#moveUp},
 * {@link TherapyProtocol#moveDown}, {@link TherapyProtocol#canMoveUp} and
 * {@link TherapyProtocol#canMoveDown}, on a protocol of three items (positions 0, 1, 2).
 */
class TherapyProtocolMoveTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(SQUAT);
        protocol.addExercise(PLANK);
        protocol.addExercise(BIKE);
    }

    private void assertUnchanged() {
        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
    }

    // --- moveUp: valid positions 1..size-1 ---
    @Test
    void moveUpOfTheSecondItemSwapsItWithTheFirst() {
        ProtocolItem plank = protocol.getItem(1);

        protocol.moveUp(1);

        assertEquals(List.of(PLANK, SQUAT, BIKE), protocol.getExerciseIds());
        assertSame(plank, protocol.getItem(0));
    }

    @Test
    void moveUpOfTheLastItem() {
        protocol.moveUp(2);

        assertEquals(List.of(SQUAT, BIKE, PLANK), protocol.getExerciseIds());
    }

    // --- moveUp: rejected, protocol unchanged ---
    @Test
    void moveUpOfTheFirstItemIsRejected() {
        assertEquals(TherapyProtocol.FIRST_ITEM_CANNOT_MOVE_UP_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> protocol.moveUp(0)).getMessage());
        assertUnchanged();
    }

    @Test
    void moveUpOutOfRangeIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.moveUp(3));
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.moveUp(-1));
        assertUnchanged();
    }

    // --- moveDown: valid positions 0..size-2 ---
    @Test
    void moveDownOfTheFirstItemSwapsItWithTheSecond() {
        ProtocolItem squat = protocol.getItem(0);

        protocol.moveDown(0);

        assertEquals(List.of(PLANK, SQUAT, BIKE), protocol.getExerciseIds());
        assertSame(squat, protocol.getItem(1));
    }

    @Test
    void moveDownOfTheLastButOneItem() {
        protocol.moveDown(1);

        assertEquals(List.of(SQUAT, BIKE, PLANK), protocol.getExerciseIds());
    }

    // --- moveDown: rejected, protocol unchanged ---
    @Test
    void moveDownOfTheLastItemIsRejected() {
        assertEquals(TherapyProtocol.LAST_ITEM_CANNOT_MOVE_DOWN_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> protocol.moveDown(2)).getMessage());
        assertUnchanged();
    }

    @Test
    void moveDownOutOfRangeIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.moveDown(3));
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.moveDown(-1));
        assertUnchanged();
    }

    // --- a single item can move neither up nor down ---
    @Test
    void singleItemCannotMove() {
        TherapyProtocol single = new TherapyProtocol("Single", ClinicalProfileType.ATHLETIC);
        single.addExercise(SQUAT);

        assertThrows(IllegalArgumentException.class, () -> single.moveUp(0));
        assertThrows(IllegalArgumentException.class, () -> single.moveDown(0));
        assertFalse(single.canMoveUp(0));
        assertFalse(single.canMoveDown(0));
    }

    // --- the moved occurrence is the selected one (D-04) ---
    @Test
    void onlyTheSelectedOccurrenceMoves() {
        TherapyProtocol circuit = new TherapyProtocol("Circuit", ClinicalProfileType.ATHLETIC);
        circuit.addExercise(SQUAT);
        circuit.addExercise(PLANK);
        circuit.addExercise(SQUAT);
        ProtocolItem secondSquat = circuit.getItem(2);

        circuit.moveUp(2);

        assertEquals(List.of(SQUAT, SQUAT, PLANK), circuit.getExerciseIds());
        assertSame(secondSquat, circuit.getItem(1));
    }

    // --- queries used by the view to disable the arrows ---
    @Test
    void canMoveUpAtTheBoundaries() {
        assertFalse(protocol.canMoveUp(-1));
        assertFalse(protocol.canMoveUp(0));
        assertTrue(protocol.canMoveUp(1));
        assertTrue(protocol.canMoveUp(2));
        assertFalse(protocol.canMoveUp(3));
    }

    @Test
    void canMoveDownAtTheBoundaries() {
        assertFalse(protocol.canMoveDown(-1));
        assertTrue(protocol.canMoveDown(0));
        assertTrue(protocol.canMoveDown(1));
        assertFalse(protocol.canMoveDown(2));
        assertFalse(protocol.canMoveDown(3));
    }

    @Test
    void queriesDoNotChangeTheProtocol() {
        protocol.canMoveUp(1);
        protocol.canMoveDown(1);

        assertUnchanged();
    }
}
